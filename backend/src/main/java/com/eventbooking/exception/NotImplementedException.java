package com.eventbooking.exception;

import org.springframework.http.HttpStatus;

public class NotImplementedException extends ApiException {

    public NotImplementedException() {
        super(HttpStatus.NOT_IMPLEMENTED, "This operation is not implemented yet.");
    }
}
