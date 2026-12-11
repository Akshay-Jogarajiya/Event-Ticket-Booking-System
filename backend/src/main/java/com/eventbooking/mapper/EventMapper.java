package com.eventbooking.mapper;

import com.eventbooking.domain.entity.Event;
import com.eventbooking.dto.response.EventResponse;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    public EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDateTime(),
                event.getTicketPrice(),
                event.getSeatsAvailable()
        );
    }
}
