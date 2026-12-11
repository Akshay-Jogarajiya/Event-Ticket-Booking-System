package com.eventbooking.service.impl;

import com.eventbooking.domain.entity.Event;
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
import com.eventbooking.repository.EventSpecifications;
import com.eventbooking.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private static final String DUPLICATE_CODE = "An event with this code already exists";
    private static final String EVENT_NOT_FOUND = "Event not found";
    private static final String DELETE_BLOCKED = "The event cannot be deleted because bookings exist";

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final EventMapper eventMapper;
    private final Clock clock;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public EventResponse create(EventUpsertRequest request) {
        String eventCode = request.eventCode().trim();
        if (eventRepository.existsByEventCodeIgnoreCase(eventCode)) {
            throw new ConflictException(DUPLICATE_CODE);
        }
        Event event = Event.builder()
                .eventCode(eventCode)
                .name(request.name().trim())
                .venue(request.venue().trim())
                .category(request.category())
                .eventDateTime(request.eventDateTime())
                .ticketPrice(request.ticketPrice())
                .seatsAvailable(request.seatsAvailable())
                .build();
        try {
            return eventMapper.toResponse(eventRepository.save(event));
        } catch (DataIntegrityViolationException exception) {
            log.warn("Event code conflict for {}", eventCode);
            throw new ConflictException(DUPLICATE_CODE);
        }
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<EventResponse> listUpcoming() {
        LocalDateTime now = LocalDateTime.now(clock);
        return eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(now).stream()
                .map(eventMapper::toResponse)
                .toList();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<EventResponse> search(EventSearchCriteria criteria) {
        EventSearchCriteria safe = criteria == null ? new EventSearchCriteria() : criteria;
        if (safe.getFrom() != null && safe.getTo() != null && safe.getFrom().isAfter(safe.getTo())) {
            throw new BadRequestException("from must be on or before to");
        }
        if (safe.getMinPrice() != null && safe.getMaxPrice() != null
                && safe.getMinPrice().compareTo(safe.getMaxPrice()) > 0) {
            throw new BadRequestException("minPrice must be less than or equal to maxPrice");
        }
        return eventRepository.findAll(EventSpecifications.matching(safe)).stream()
                .sorted(Comparator.comparing(Event::getEventDateTime).thenComparing(Event::getId))
                .map(eventMapper::toResponse)
                .toList();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public EventResponse update(Long id, EventUpsertRequest request) {
        Event event = findEvent(id);
        String eventCode = request.eventCode().trim();
        if (eventRepository.existsByEventCodeIgnoreCaseAndIdNot(eventCode, id)) {
            throw new ConflictException(DUPLICATE_CODE);
        }
        event.setEventCode(eventCode);
        event.setName(request.name().trim());
        event.setVenue(request.venue().trim());
        event.setCategory(request.category());
        event.setEventDateTime(request.eventDateTime());
        event.setTicketPrice(request.ticketPrice());
        event.setSeatsAvailable(request.seatsAvailable());
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        Event event = findEvent(id);
        if (bookingRepository.existsByEvent_Id(id)) {
            throw new ConflictException(DELETE_BLOCKED);
        }
        eventRepository.delete(event);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public EventResponse addSeats(Long id, AddSeatsRequest request) {
        Event event = findEvent(id);
        try {
            event.setSeatsAvailable(Math.addExact(event.getSeatsAvailable(), request.seats()));
        } catch (ArithmeticException exception) {
            throw new BadRequestException("The number of seats would exceed the maximum");
        }
        return eventMapper.toResponse(eventRepository.save(event));
    }

    private Event findEvent(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(EVENT_NOT_FOUND));
    }
}
