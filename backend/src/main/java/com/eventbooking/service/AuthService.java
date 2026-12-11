package com.eventbooking.service;

import com.eventbooking.dto.request.LoginRequest;
import com.eventbooking.dto.request.RegisterRequest;
import com.eventbooking.dto.response.AuthResponse;

public interface AuthService {

    /**
     * Registers a customer account. Email must be unique. The password is stored
     * only as a hash, and the account role is USER.
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticates an existing user and returns a JWT. Unknown email and a wrong
     * password produce the same error.
     */
    AuthResponse login(LoginRequest request);
}
