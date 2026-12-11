package com.eventbooking.mapper;

import com.eventbooking.domain.entity.Booking;
import com.eventbooking.domain.entity.Event;
import com.eventbooking.dto.response.BookingResponse;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking booking) {
        Event event = booking.getEvent();
        return new BookingResponse(
                booking.getId(),
                event.getId(),
                event.getEventCode(),
                event.getName(),
                booking.getNumberOfTickets(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus(),
                booking.getCancelledAt()
        );
    }
}
