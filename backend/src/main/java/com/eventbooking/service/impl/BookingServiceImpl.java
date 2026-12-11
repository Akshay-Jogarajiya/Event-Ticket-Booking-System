package com.eventbooking.service.impl;

import com.eventbooking.domain.entity.Booking;
import com.eventbooking.domain.entity.Event;
import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.BookingStatus;
import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.response.BookingResponse;
import com.eventbooking.exception.BadRequestException;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.ForbiddenException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.mapper.BookingMapper;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import com.eventbooking.security.UserPrincipal;
import com.eventbooking.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final String OWN_BOOKINGS_ONLY = "You can only access your own bookings";
    private static final String EVENT_NOT_FOUND = "Event not found";
    private static final String BOOKING_NOT_FOUND = "Booking not found";
    private static final String USER_NOT_FOUND = "User not found";
    private static final String TICKETS_AT_LEAST_ONE = "The number of tickets must be at least 1";
    private static final String EVENT_STARTED = "This event has already started";
    private static final String NOT_ENOUGH_SEATS = "Not enough seats available";
    private static final String ALREADY_CANCELLED = "This booking is already cancelled";
    private static final String SEAT_OVERFLOW = "The number of seats would exceed the maximum";

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final BookingMapper bookingMapper;
    private final Clock clock;

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public BookingResponse book(Long eventId, BookTicketsRequest request, UserPrincipal principal) {
        UserPrincipal current = requireSelf(principal);
        int tickets = request == null || request.tickets() == null ? 0 : request.tickets();
        if (tickets < 1) {
            throw new BadRequestException(TICKETS_AT_LEAST_ONE);
        }
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(EVENT_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!event.getEventDateTime().isAfter(now)) {
            throw new BadRequestException(EVENT_STARTED);
        }
        if (tickets > event.getSeatsAvailable()) {
            throw new BadRequestException(NOT_ENOUGH_SEATS);
        }
        User user = userRepository.findById(current.id())
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND));
        event.setSeatsAvailable(event.getSeatsAvailable() - tickets);
        BigDecimal totalPrice = event.getTicketPrice()
                .multiply(BigDecimal.valueOf(tickets))
                .setScale(2, RoundingMode.HALF_UP);
        Booking booking = Booking.builder()
                .user(user)
                .event(event)
                .numberOfTickets(tickets)
                .totalPrice(totalPrice)
                .bookedAt(now)
                .status(BookingStatus.CONFIRMED)
                .build();
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(UserPrincipal principal) {
        UserPrincipal current = requireSelf(principal);
        return bookingRepository.findByUserIdOrderByBookedAtDescIdDesc(current.id()).stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public BookingResponse cancel(Long bookingId, UserPrincipal principal) {
        UserPrincipal current = requireSelf(principal);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(BOOKING_NOT_FOUND));
        if (!current.id().equals(booking.getUser().getId())) {
            throw new ForbiddenException(OWN_BOOKINGS_ONLY);
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException(ALREADY_CANCELLED);
        }
        Event event = eventRepository.findByIdForUpdate(booking.getEvent().getId())
                .orElseThrow(() -> new ResourceNotFoundException(EVENT_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!event.getEventDateTime().isAfter(now)) {
            throw new BadRequestException(EVENT_STARTED);
        }
        int seats;
        try {
            seats = Math.addExact(event.getSeatsAvailable(), booking.getNumberOfTickets());
        } catch (ArithmeticException exception) {
            throw new BadRequestException(SEAT_OVERFLOW);
        }
        event.setSeatsAvailable(seats);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(now);
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    /**
     * The caller may act only as the authenticated user. A client-supplied id is never accepted.
     */
    private UserPrincipal requireSelf(UserPrincipal requested) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal current) || current.id() == null) {
            throw new ForbiddenException(OWN_BOOKINGS_ONLY);
        }
        if (requested == null || !current.id().equals(requested.id())) {
            throw new ForbiddenException(OWN_BOOKINGS_ONLY);
        }
        return current;
    }
}
