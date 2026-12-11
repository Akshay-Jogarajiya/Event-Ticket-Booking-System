package com.eventbooking.security;

import com.eventbooking.config.JwtProperties;
import com.eventbooking.domain.enums.Role;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void generatedTokenCarriesTheUserEmailAsSubject() {
        JwtProperties properties = new JwtProperties("0123456789abcdef0123456789abcdef", 60_000);
        JwtService jwtService = new JwtService(properties);
        UserPrincipal principal = new UserPrincipal(1L, "Ada Lovelace", "ada@example.com", "hashed", Role.USER);

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.parseClaims(token).getSubject()).isEqualTo("ada@example.com");
        assertThat(jwtService.parseClaims(token).get("role", String.class)).isEqualTo("USER");
    }
}
