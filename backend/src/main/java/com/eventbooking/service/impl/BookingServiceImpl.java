package com.eventbooking.service.impl;

import com.eventbooking.domain.entity.Booking;
import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.response.BookingResponse;
import com.eventbooking.exception.ForbiddenException;
import com.eventbooking.exception.NotImplementedException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.mapper.BookingMapper;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.security.UserPrincipal;
import com.eventbooking.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final String OWN_BOOKINGS_ONLY = "You can only access your own bookings";

    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;

    @Override
    @PreAuthorize("isAuthenticated()")
    public BookingResponse book(Long eventId, BookTicketsRequest request, UserPrincipal principal) {
        requireSelf(principal);
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(UserPrincipal principal) {
        UserPrincipal current = requireSelf(principal);
        return bookingRepository.findByUserIdOrderByBookedAtDesc(current.id()).stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public BookingResponse cancel(Long bookingId, UserPrincipal principal) {
        UserPrincipal current = requireSelf(principal);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!current.id().equals(booking.getUser().getId())) {
            throw new ForbiddenException(OWN_BOOKINGS_ONLY);
        }
        throw new NotImplementedException();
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
