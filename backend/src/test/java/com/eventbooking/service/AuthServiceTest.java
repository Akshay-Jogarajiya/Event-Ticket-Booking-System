package com.eventbooking.service;

import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.Role;
import com.eventbooking.dto.request.LoginRequest;
import com.eventbooking.dto.request.RegisterRequest;
import com.eventbooking.dto.response.AuthResponse;
import com.eventbooking.dto.response.UserResponse;
import com.eventbooking.exception.ConflictException;
import com.eventbooking.exception.UnauthorizedException;
import com.eventbooking.mapper.UserMapper;
import com.eventbooking.repository.UserRepository;
import com.eventbooking.security.JwtService;
import com.eventbooking.security.UserPrincipal;
import com.eventbooking.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";
    private static final String DUPLICATE_EMAIL = "An account with this email already exists";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerStoresAHashedPasswordAndUserRole() {
        when(userRepository.existsByEmail("ada@eventbooking.test")).thenReturn(false);
        when(passwordEncoder.encode("password12")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            return user;
        });
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("token");
        when(jwtService.expirationMs()).thenReturn(3_600_000L);
        when(userMapper.toResponse(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
        });

        AuthResponse response = authService.register(new RegisterRequest(
                "  Ada Lovelace  ",
                "  Ada@eventbooking.test  ",
                "password12"
        ));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getFullName()).isEqualTo("Ada Lovelace");
        assertThat(saved.getValue().getEmail()).isEqualTo("ada@eventbooking.test");
        assertThat(saved.getValue().getPassword()).isEqualTo("$2a$hash");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.expiresInMs()).isEqualTo(3_600_000L);
        assertThat(response.user().id()).isEqualTo(10L);
        assertThat(response.user().email()).isEqualTo("ada@eventbooking.test");
        assertThat(response.user().role()).isEqualTo(Role.USER);

        ArgumentCaptor<UserPrincipal> principal = ArgumentCaptor.forClass(UserPrincipal.class);
        verify(jwtService).generateToken(principal.capture());
        assertThat(principal.getValue().email()).isEqualTo("ada@eventbooking.test");
        assertThat(principal.getValue().role()).isEqualTo(Role.USER);
    }

    @Test
    void registerRejectsAnEmailThatAlreadyExists() {
        when(userRepository.existsByEmail("ada@eventbooking.test")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Ada", "Ada@eventbooking.test", "password12")))
                .isInstanceOf(ConflictException.class)
                .hasMessage(DUPLICATE_EMAIL);

        verify(userRepository, never()).save(any());
    }

    @Test
    void registerTranslatesAUniqueConstraintRaceIntoAConflict() {
        when(userRepository.existsByEmail("ada@eventbooking.test")).thenReturn(false);
        when(passwordEncoder.encode("password12")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("uk_users_email"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Ada", "ada@eventbooking.test", "password12")))
                .isInstanceOf(ConflictException.class)
                .hasMessage(DUPLICATE_EMAIL);
    }

    @Test
    void loginReturnsATokenForMatchingCredentials() {
        User existing = user(5L, "ada@eventbooking.test", "$2a$hash", Role.USER);
        when(userRepository.findByEmail("ada@eventbooking.test")).thenReturn(Optional.of(existing));
        when(passwordEncoder.matches("password12", "$2a$hash")).thenReturn(true);
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("login-token");
        when(jwtService.expirationMs()).thenReturn(3_600_000L);
        when(userMapper.toResponse(existing)).thenReturn(new UserResponse(5L, "Ada", "ada@eventbooking.test", Role.USER));

        AuthResponse response = authService.login(new LoginRequest("  ADA@eventbooking.test ", "password12"));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.accessToken()).isEqualTo("login-token");
        assertThat(response.user().role()).isEqualTo(Role.USER);
        verify(jwtService).generateToken(any(UserPrincipal.class));
    }

    @Test
    void loginAllowsAnExistingAdmin() {
        User admin = user(2L, "admin@eventbooking.test", "$2a$admin", Role.ADMIN);
        when(userRepository.findByEmail("admin@eventbooking.test")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("ChangeMe@12345", "$2a$admin")).thenReturn(true);
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("admin-token");
        when(jwtService.expirationMs()).thenReturn(3_600_000L);
        when(userMapper.toResponse(admin)).thenReturn(new UserResponse(2L, "Admin", "admin@eventbooking.test", Role.ADMIN));

        AuthResponse response = authService.login(new LoginRequest("admin@eventbooking.test", "ChangeMe@12345"));

        assertThat(response.user().role()).isEqualTo(Role.ADMIN);
        ArgumentCaptor<UserPrincipal> principal = ArgumentCaptor.forClass(UserPrincipal.class);
        verify(jwtService).generateToken(principal.capture());
        assertThat(principal.getValue().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void loginUsesTheSameErrorForAnUnknownEmailAndAWrongPassword() {
        when(userRepository.findByEmail("missing@eventbooking.test")).thenReturn(Optional.empty());
        User existing = user(5L, "ada@eventbooking.test", "$2a$hash", Role.USER);
        when(userRepository.findByEmail("ada@eventbooking.test")).thenReturn(Optional.of(existing));
        when(passwordEncoder.matches("wrong-password", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing@eventbooking.test", "password12")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_CREDENTIALS);
        assertThatThrownBy(() -> authService.login(new LoginRequest("ada@eventbooking.test", "wrong-password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_CREDENTIALS);

        verify(jwtService, never()).generateToken(any());
    }

    private static User user(Long id, String email, String passwordHash, Role role) {
        User user = User.builder()
                .fullName("Ada")
                .email(email)
                .password(passwordHash)
                .role(role)
                .build();
        user.setId(id);
        return user;
    }
}
