package com.eventbooking.service;

import com.eventbooking.domain.entity.Booking;
import com.eventbooking.domain.entity.Event;
import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.BookingStatus;
import com.eventbooking.domain.enums.EventCategory;
import com.eventbooking.domain.enums.Role;
import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.response.BookingResponse;
import com.eventbooking.exception.BadRequestException;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.mapper.BookingMapper;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import com.eventbooking.security.UserPrincipal;
import com.eventbooking.service.impl.BookingServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 6, 1, 12, 0);

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private BookingMapper bookingMapper = new BookingMapper();

    @Spy
    private Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @InjectMocks
    private BookingServiceImpl bookingService;

    private User user;
    private UserPrincipal principal;

    @BeforeEach
    void authenticate() {
        user = User.builder()
                .fullName("Ada")
                .email("ada@eventbooking.test")
                .password("hash")
                .role(Role.USER)
                .build();
        user.setId(5L);
        principal = UserPrincipal.from(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bookDecreasesSeatsAndSnapshotsTheTicketPrice() {
        Event event = event(3L, NOW.plusHours(2), new BigDecimal("49.50"), 10);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(9L);
            return booking;
        });

        BookingResponse response = bookingService.book(3L, new BookTicketsRequest(2), principal);

        assertThat(event.getSeatsAvailable()).isEqualTo(8);
        assertThat(response.id()).isEqualTo(9L);
        assertThat(response.tickets()).isEqualTo(2);
        assertThat(response.totalPrice()).isEqualByComparingTo("99.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.bookedAt()).isEqualTo(NOW);
        assertThat(response.eventId()).isEqualTo(3L);

        ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(user);
        assertThat(saved.getValue().getTotalPrice()).isEqualByComparingTo("99.00");
        assertThat(saved.getValue().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        event.setTicketPrice(new BigDecimal("1.00"));
        assertThat(saved.getValue().getTotalPrice()).isEqualByComparingTo("99.00");
    }

    @Test
    void bookRejectsTooManyTicketsWithoutChangingSeats() {
        Event event = event(3L, NOW.plusHours(2), new BigDecimal("25.00"), 2);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.book(3L, new BookTicketsRequest(3), principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Not enough seats available");

        assertThat(event.getSeatsAvailable()).isEqualTo(2);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookRejectsAnEventThatHasAlreadyStarted() {
        Event event = event(3L, NOW, new BigDecimal("25.00"), 10);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.book(3L, new BookTicketsRequest(1), principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This event has already started");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookRejectsATicketCountBelowOne() {
        assertThatThrownBy(() -> bookingService.book(3L, new BookTicketsRequest(0), principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("The number of tickets must be at least 1");

        verify(eventRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void bookOfAMissingEventIsNotFound() {
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.book(3L, new BookTicketsRequest(1), principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Event not found");
    }

    @Test
    void cancelReturnsSeatsAndMarksTheBookingCancelled() {
        Event event = event(3L, NOW.plusHours(2), new BigDecimal("25.00"), 8);
        Booking booking = booking(9L, event, 2, BookingStatus.CONFIRMED);
        when(bookingRepository.findById(9L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingResponse response = bookingService.cancel(9L, principal);

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.cancelledAt()).isEqualTo(NOW);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cancelRejectsASecondAttemptWithoutReturningSeatsAgain() {
        Event event = event(3L, NOW.plusHours(2), new BigDecimal("25.00"), 10);
        Booking booking = booking(9L, event, 2, BookingStatus.CANCELLED);
        when(bookingRepository.findById(9L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancel(9L, principal))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This booking is already cancelled");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        verify(eventRepository, never()).findByIdForUpdate(any());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelRejectsABookingAfterTheEventHasStarted() {
        Event event = event(3L, NOW.minusHours(1), new BigDecimal("25.00"), 8);
        Booking booking = booking(9L, event, 2, BookingStatus.CONFIRMED);
        when(bookingRepository.findById(9L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.cancel(9L, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This event has already started");

        assertThat(event.getSeatsAvailable()).isEqualTo(8);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(bookingRepository, never()).save(any());
    }

    private static Event event(Long id, LocalDateTime when, BigDecimal price, int seats) {
        Event event = Event.builder()
                .eventCode("SHOW")
                .name("Show")
                .venue("Hall")
                .category(EventCategory.CONCERT)
                .eventDateTime(when)
                .ticketPrice(price)
                .seatsAvailable(seats)
                .build();
        event.setId(id);
        return event;
    }

    private Booking booking(Long id, Event event, int tickets, BookingStatus status) {
        Booking booking = Booking.builder()
                .user(user)
                .event(event)
                .numberOfTickets(tickets)
                .totalPrice(event.getTicketPrice().multiply(BigDecimal.valueOf(tickets)))
                .bookedAt(NOW.minusHours(1))
                .status(status)
                .build();
        booking.setId(id);
        return booking;
    }
}
