package com.eventbooking.dto.response;

import com.eventbooking.domain.enums.Role;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role
) {
}
