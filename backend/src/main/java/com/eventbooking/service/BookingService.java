package com.eventbooking.service;

import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.response.BookingResponse;
import com.eventbooking.security.UserPrincipal;

import java.util.List;

public interface BookingService {

    /**
     * Books a whole number of tickets, at least 1 and not more than the seats
     * still available. An event that has already started cannot be booked.
     * The total price is the ticket price at booking time multiplied by the
     * ticket count. Seats and the booking row change in one transaction.
     */
    BookingResponse book(Long eventId, BookTicketsRequest request, UserPrincipal principal);

    /** Bookings of the authenticated user, newest first. */
    List<BookingResponse> myBookings(UserPrincipal principal);

    /**
     * Cancels a booking. Only the user who created it may cancel, and only
     * before the event starts. A cancelled booking cannot be cancelled again.
     * Its tickets are returned to the seats available.
     */
    BookingResponse cancel(Long bookingId, UserPrincipal principal);
}
