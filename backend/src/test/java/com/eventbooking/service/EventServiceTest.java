package com.eventbooking.service;

import com.eventbooking.domain.entity.Event;
import com.eventbooking.domain.enums.EventCategory;
import com.eventbooking.dto.request.AddSeatsRequest;
import com.eventbooking.dto.request.EventSearchCriteria;
import com.eventbooking.dto.request.EventUpsertRequest;
import com.eventbooking.dto.response.EventResponse;
import com.eventbooking.exception.BadRequestException;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.mapper.EventMapper;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.service.impl.EventServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 6, 1, 12, 0);
    private static final String DUPLICATE_CODE = "An event with this code already exists";

    @Mock
    private EventRepository eventRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Spy
    private EventMapper eventMapper = new EventMapper();

    @Spy
    private Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @InjectMocks
    private EventServiceImpl eventService;

    @Test
    void createStoresTheTrimmedEvent() {
        when(eventRepository.existsByEventCodeIgnoreCase("Rock_01")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event event = invocation.getArgument(0);
            event.setId(4L);
            return event;
        });

        EventResponse response = eventService.create(request(
                "  Rock_01  ",
                "  Rock Night  ",
                "  Hall A  ",
                EventCategory.CONCERT,
                LocalDateTime.of(2030, 7, 1, 20, 0),
                "49.50",
                100
        ));

        ArgumentCaptor<Event> saved = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(saved.capture());
        assertThat(saved.getValue().getEventCode()).isEqualTo("Rock_01");
        assertThat(saved.getValue().getName()).isEqualTo("Rock Night");
        assertThat(saved.getValue().getVenue()).isEqualTo("Hall A");
        assertThat(saved.getValue().getCategory()).isEqualTo(EventCategory.CONCERT);
        assertThat(saved.getValue().getEventDateTime()).isEqualTo(LocalDateTime.of(2030, 7, 1, 20, 0));
        assertThat(saved.getValue().getTicketPrice()).isEqualByComparingTo("49.50");
        assertThat(saved.getValue().getSeatsAvailable()).isEqualTo(100);
        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.eventCode()).isEqualTo("Rock_01");
        assertThat(response.seatsAvailable()).isEqualTo(100);
    }

    @Test
    void createRejectsADuplicateCodeIgnoringCase() {
        when(eventRepository.existsByEventCodeIgnoreCase("rock_01")).thenReturn(true);

        assertThatThrownBy(() -> eventService.create(request(
                " rock_01 ",
                "Other",
                "Hall",
                EventCategory.SPORTS,
                LocalDateTime.of(2030, 7, 1, 20, 0),
                "10.00",
                5
        )))
                .isInstanceOf(ConflictException.class)
                .hasMessage(DUPLICATE_CODE);

        verify(eventRepository, never()).save(any());
    }

    @Test
    void createTranslatesAUniqueConstraintRaceIntoAConflict() {
        when(eventRepository.existsByEventCodeIgnoreCase("Rock_01")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenThrow(new DataIntegrityViolationException("uk_events_event_code"));

        assertThatThrownBy(() -> eventService.create(request(
                "Rock_01",
                "Rock Night",
                "Hall A",
                EventCategory.CONCERT,
                LocalDateTime.of(2030, 7, 1, 20, 0),
                "49.50",
                100
        )))
                .isInstanceOf(ConflictException.class)
                .hasMessage(DUPLICATE_CODE);
    }

    @Test
    void updateReplacesDetailsAndAllowsTheSameCode() {
        Event existing = event(7L, "Rock_01", 40);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("Jazz_02", 7L)).thenReturn(false);
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.update(7L, request(
                "Jazz_02",
                "Jazz Noon",
                "Hall B",
                EventCategory.THEATRE,
                LocalDateTime.of(2030, 8, 2, 18, 0),
                "30.00",
                12
        ));

        assertThat(response.eventCode()).isEqualTo("Jazz_02");
        assertThat(response.name()).isEqualTo("Jazz Noon");
        assertThat(response.venue()).isEqualTo("Hall B");
        assertThat(response.category()).isEqualTo(EventCategory.THEATRE);
        assertThat(response.ticketPrice()).isEqualByComparingTo("30.00");
        assertThat(response.seatsAvailable()).isEqualTo(12);
    }

    @Test
    void updateRejectsACodeOwnedByAnotherEvent() {
        when(eventRepository.findById(7L)).thenReturn(Optional.of(event(7L, "Rock_01", 40)));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("taken", 7L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.update(7L, request(
                "taken",
                "Name",
                "Hall",
                EventCategory.CONCERT,
                LocalDateTime.of(2030, 8, 2, 18, 0),
                "30.00",
                12
        )))
                .isInstanceOf(ConflictException.class)
                .hasMessage(DUPLICATE_CODE);

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateOfAMissingEventIsNotFound() {
        when(eventRepository.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.update(8L, request(
                "Rock_01",
                "Name",
                "Hall",
                EventCategory.CONCERT,
                LocalDateTime.of(2030, 8, 2, 18, 0),
                "30.00",
                12
        )))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Event not found");
    }

    @Test
    void deleteRemovesAnEventWithNoBookings() {
        Event existing = event(7L, "Rock_01", 40);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEvent_Id(7L)).thenReturn(false);

        eventService.delete(7L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void deleteRejectsAnEventThatHasBookings() {
        when(eventRepository.findById(7L)).thenReturn(Optional.of(event(7L, "Rock_01", 40)));
        when(bookingRepository.existsByEvent_Id(7L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.delete(7L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The event cannot be deleted because bookings exist");

        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    void deleteOfAMissingEventIsNotFound() {
        when(eventRepository.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.delete(8L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Event not found");
    }

    @Test
    void addSeatsIncreasesTheSeatsAvailable() {
        Event existing = event(7L, "Rock_01", 10);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.addSeats(7L, new AddSeatsRequest(50));

        assertThat(response.seatsAvailable()).isEqualTo(60);
    }

    @Test
    void addSeatsRejectsAnOverflow() {
        Event existing = event(7L, "Rock_01", Integer.MAX_VALUE);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> eventService.addSeats(7L, new AddSeatsRequest(1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("The number of seats would exceed the maximum");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void listUpcomingKeepsOnlyEventsAfterNowInRepositoryOrder() {
        Event sooner = event(1L, "SOON", 10);
        sooner.setEventDateTime(NOW.plusMinutes(30));
        Event later = event(2L, "LATER", 10);
        later.setEventDateTime(NOW.plusHours(6));
        when(eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(NOW)).thenReturn(List.of(sooner, later));

        List<EventResponse> responses = eventService.listUpcoming();

        assertThat(responses).extracting(EventResponse::eventCode).containsExactly("SOON", "LATER");
    }

    @Test
    void searchRejectsAReversedDateOrPriceRange() {
        EventSearchCriteria dates = new EventSearchCriteria();
        dates.setFrom(LocalDateTime.of(2030, 8, 1, 0, 0));
        dates.setTo(LocalDateTime.of(2030, 7, 1, 0, 0));
        assertThatThrownBy(() -> eventService.search(dates))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("from must be on or before to");

        EventSearchCriteria prices = new EventSearchCriteria();
        prices.setMinPrice(new BigDecimal("80.00"));
        prices.setMaxPrice(new BigDecimal("10.00"));
        assertThatThrownBy(() -> eventService.search(prices))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("minPrice must be less than or equal to maxPrice");

        verify(eventRepository, never()).findAll(any(Specification.class));
    }

    @Test
    void searchAllowsEqualRangeBounds() {
        EventSearchCriteria criteria = new EventSearchCriteria();
        LocalDateTime boundary = LocalDateTime.of(2030, 7, 1, 0, 0);
        criteria.setFrom(boundary);
        criteria.setTo(boundary);
        criteria.setMinPrice(new BigDecimal("25.00"));
        criteria.setMaxPrice(new BigDecimal("25.00"));
        when(eventRepository.findAll(any(Specification.class))).thenReturn(List.of());

        assertThat(eventService.search(criteria)).isEmpty();
    }

    private static EventUpsertRequest request(
            String code,
            String name,
            String venue,
            EventCategory category,
            LocalDateTime when,
            String price,
            int seats
    ) {
        return new EventUpsertRequest(code, name, venue, category, when, new BigDecimal(price), seats);
    }

    private static Event event(Long id, String code, int seats) {
        Event event = Event.builder()
                .eventCode(code)
                .name(code)
                .venue("Hall")
                .category(EventCategory.CONCERT)
                .eventDateTime(LocalDateTime.of(2030, 7, 1, 20, 0))
                .ticketPrice(new BigDecimal("25.00"))
                .seatsAvailable(seats)
                .build();
        event.setId(id);
        return event;
    }
}
