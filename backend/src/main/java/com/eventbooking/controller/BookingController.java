package com.eventbooking.controller;

import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.response.BookingResponse;
import com.eventbooking.security.UserPrincipal;
import com.eventbooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping(value = "/api/events/{id}/book", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BookingResponse> book(
            @PathVariable("id") Long eventId,
            @Valid @RequestBody BookTicketsRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.book(eventId, request, principal));
    }

    @GetMapping(value = "/api/bookings/me", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<BookingResponse> myBookings(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.myBookings(principal);
    }

    @PostMapping(value = "/api/bookings/{id}/cancel", produces = MediaType.APPLICATION_JSON_VALUE)
    public BookingResponse cancel(
            @PathVariable("id") Long bookingId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return bookingService.cancel(bookingId, principal);
    }
}
