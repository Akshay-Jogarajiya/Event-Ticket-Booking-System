package com.eventbooking.service;

import com.eventbooking.dto.request.AddSeatsRequest;
import com.eventbooking.dto.request.EventSearchCriteria;
import com.eventbooking.dto.request.EventUpsertRequest;
import com.eventbooking.dto.response.EventResponse;

import java.util.List;

public interface EventService {

    /**
     * Creates an event. The event code must be unique; a duplicate is rejected
     * and nothing is stored.
     */
    EventResponse create(EventUpsertRequest request);

    /** Upcoming events, soonest first. Events that have already started are omitted. */
    List<EventResponse> listUpcoming();

    /**
     * Filters upcoming and other events by any combination of name, venue,
     * category, date range, and price range. A reversed range is rejected.
     */
    List<EventResponse> search(EventSearchCriteria criteria);

    /**
     * Replaces editable event details. A code that belongs to a different event
     * is rejected.
     */
    EventResponse update(Long id, EventUpsertRequest request);

    /** Deletes an event that has no bookings. */
    void delete(Long id);

    /** Increases the seats available by the given whole number of at least 1. */
    EventResponse addSeats(Long id, AddSeatsRequest request);
}
