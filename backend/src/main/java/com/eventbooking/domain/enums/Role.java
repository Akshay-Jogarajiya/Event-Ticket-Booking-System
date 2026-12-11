package com.eventbooking.domain.enums;

public enum Role {
    USER,
    ADMIN;

    public static final String AUTHORITY_PREFIX = "ROLE_";

    /**
     * Authority stored on the authenticated user. {@code hasRole("ADMIN")} checks this value.
     */
    public String authority() {
        return AUTHORITY_PREFIX + name();
    }
}
