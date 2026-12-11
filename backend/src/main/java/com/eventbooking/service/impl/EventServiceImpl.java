package com.eventbooking.service.impl;

import com.eventbooking.dto.request.AddSeatsRequest;
import com.eventbooking.dto.request.EventSearchCriteria;
import com.eventbooking.dto.request.EventUpsertRequest;
import com.eventbooking.dto.response.EventResponse;
import com.eventbooking.exception.NotImplementedException;
import com.eventbooking.service.EventService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventServiceImpl implements EventService {

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse create(EventUpsertRequest request) {
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    public List<EventResponse> listUpcoming() {
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    public List<EventResponse> search(EventSearchCriteria criteria) {
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse update(Long id, EventUpsertRequest request) {
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        throw new NotImplementedException();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse addSeats(Long id, AddSeatsRequest request) {
        throw new NotImplementedException();
    }
}
