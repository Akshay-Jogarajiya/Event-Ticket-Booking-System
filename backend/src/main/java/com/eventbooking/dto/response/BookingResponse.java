package com.eventbooking.dto.response;

import com.eventbooking.domain.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        Integer tickets,
        BigDecimal totalPrice,
        LocalDateTime bookedAt,
        BookingStatus status,
        LocalDateTime cancelledAt
) {
}
