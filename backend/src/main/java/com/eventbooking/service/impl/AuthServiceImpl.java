package com.eventbooking.service.impl;

import com.eventbooking.dto.request.LoginRequest;
import com.eventbooking.dto.request.RegisterRequest;
import com.eventbooking.dto.response.AuthResponse;
import com.eventbooking.exception.NotImplementedException;
import com.eventbooking.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Override
    public AuthResponse register(RegisterRequest request) {
        throw new NotImplementedException();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        throw new NotImplementedException();
    }
}
