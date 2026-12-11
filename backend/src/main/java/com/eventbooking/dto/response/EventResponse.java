package com.eventbooking.dto.response;

import com.eventbooking.domain.enums.EventCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String eventCode,
        String name,
        String venue,
        EventCategory category,
        LocalDateTime eventDateTime,
        BigDecimal ticketPrice,
        Integer seatsAvailable
) {
}
