package com.eventbooking.dto.request;

import com.eventbooking.domain.enums.EventCategory;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class EventSearchCriteria {

    private String name;
    private String venue;
    private EventCategory category;
    private LocalDateTime from;
    private LocalDateTime to;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
}
