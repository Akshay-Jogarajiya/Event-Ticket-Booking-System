package com.eventbooking.security;

import com.eventbooking.config.JwtProperties;
import com.eventbooking.domain.entity.Booking;
import com.eventbooking.domain.entity.Event;
import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.BookingStatus;
import com.eventbooking.domain.enums.EventCategory;
import com.eventbooking.domain.enums.Role;
import com.eventbooking.dto.request.AddSeatsRequest;
import com.eventbooking.dto.request.BookTicketsRequest;
import com.eventbooking.dto.request.EventUpsertRequest;
import com.eventbooking.exception.ForbiddenException;
import com.eventbooking.exception.ResourceNotFoundException;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import com.eventbooking.service.BookingService;
import com.eventbooking.service.EventService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationIntegrationTest {

    private static final String EVENT_JSON = """
            {
              "eventCode": "ROCK_01",
              "name": "Rock Night",
              "venue": "Hall A",
              "category": "CONCERT",
              "eventDateTime": "2030-06-01T18:00:00",
              "ticketPrice": 49.50,
              "seatsAvailable": 100
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private BookingService bookingService;

    private User admin;
    private User customer;
    private User other;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
        admin = saveUser("admin@eventbooking.test", Role.ADMIN);
        customer = saveUser("user@eventbooking.test", Role.USER);
        other = saveUser("other@eventbooking.test", Role.USER);
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @EnumSource(AdminAction.class)
    void unauthenticatedCallerReceives401ForAdminEventActions(AdminAction action) throws Exception {
        mockMvc.perform(adminRequest(action, null))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @ParameterizedTest
    @EnumSource(AdminAction.class)
    void userReceives403ForAdminEventActions(AdminAction action) throws Exception {
        mockMvc.perform(adminRequest(action, tokenFor(customer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("You do not have permission to perform this action"));
    }

    @ParameterizedTest
    @EnumSource(AdminAction.class)
    void adminPassesTheFilterChainForEventManagement(AdminAction action) throws Exception {
        int expected = switch (action) {
            case CREATE -> 201;
            case UPDATE, DELETE, ADD_SEATS -> 404;
        };
        mockMvc.perform(adminRequest(action, tokenFor(admin)))
                .andExpect(status().is(expected));
    }

    @Test
    void unauthenticatedCallerReceives401ForProtectedReadsAndBookings() throws Exception {
        mockMvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/events/search")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/events/1/book").contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":1}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/bookings/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/bookings/1/cancel")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanReadEventsAndBookForThemselves() throws Exception {
        String token = tokenFor(customer);
        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/events/search").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/events/1/book")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event not found"));
        mockMvc.perform(post("/api/events/1/book")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(admin)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":2}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void jwtRoleClaimCannotEscalateAUserToAdmin() throws Exception {
        String forged = Jwts.builder()
                .subject(customer.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, bearer(forged))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENT_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTokenReceives401() throws Exception {
        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired token"));
    }

    @Test
    void unknownRoutesAreDeniedByDefault() throws Exception {
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(admin))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationStaysPublic() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void myBookingsReturnsOnlyTheAuthenticatedUsersBookings() throws Exception {
        Event event = saveEvent();
        saveBooking(other, event, 5, LocalDateTime.now().minusHours(2));
        Booking own = saveBooking(customer, event, 2, LocalDateTime.now().minusHours(1));

        mockMvc.perform(get("/api/bookings/me").header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(own.getId().intValue()))
                .andExpect(jsonPath("$[0].tickets").value(2));

        mockMvc.perform(get("/api/bookings/me").header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(other))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tickets").value(5));
    }

    @Test
    void onlyTheBookingOwnerCanReachCancellation() throws Exception {
        Event event = saveEvent();
        Booking own = saveBooking(customer, event, 2, LocalDateTime.now());

        mockMvc.perform(post("/api/bookings/{id}/cancel", own.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(other))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only access your own bookings"));

        mockMvc.perform(post("/api/bookings/{id}/cancel", own.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(admin))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/bookings/{id}/cancel", own.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(post("/api/bookings/{id}/cancel", 999_999L)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenFor(customer))))
                .andExpect(status().isNotFound());
    }

    @Test
    void userIsDeniedAdminUseCasesAtTheServiceBoundary() {
        authenticate(customer);
        EventUpsertRequest request = eventRequest();
        assertThatThrownBy(() -> eventService.create(request)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> eventService.update(1L, request)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> eventService.delete(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> eventService.addSeats(1L, new AddSeatsRequest(5))).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminPassesTheServiceRoleCheck() {
        authenticate(admin);
        EventUpsertRequest request = eventRequest();
        assertThat(eventService.create(request).eventCode()).isEqualTo("ROCK_01");
        assertThatThrownBy(() -> eventService.delete(9_999_999L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> eventService.addSeats(9_999_999L, new AddSeatsRequest(5)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void serviceRejectsAPrincipalThatIsNotTheAuthenticatedUser() {
        authenticate(customer);
        UserPrincipal impersonation = UserPrincipal.from(other);
        assertThatThrownBy(() -> bookingService.book(1L, new BookTicketsRequest(1), impersonation))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> bookingService.myBookings(impersonation))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> bookingService.cancel(1L, impersonation))
                .isInstanceOf(ForbiddenException.class);
    }

    private MockHttpServletRequestBuilder adminRequest(AdminAction action, String token) {
        MockHttpServletRequestBuilder request = switch (action) {
            case CREATE -> post("/api/events").contentType(MediaType.APPLICATION_JSON).content(EVENT_JSON);
            case UPDATE -> put("/api/events/9").contentType(MediaType.APPLICATION_JSON).content(EVENT_JSON);
            case DELETE -> delete("/api/events/9");
            case ADD_SEATS -> post("/api/events/9/add-seats").contentType(MediaType.APPLICATION_JSON).content("{\"seats\":5}");
        };
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, bearer(token));
        }
        return request;
    }

    private String tokenFor(User user) {
        return jwtService.generateToken(UserPrincipal.from(user));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private void authenticate(User user) {
        UserPrincipal principal = UserPrincipal.from(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    private User saveUser(String email, Role role) {
        return userRepository.save(User.builder()
                .fullName(role.name())
                .email(email)
                .password("placeholder-hash")
                .role(role)
                .build());
    }

    private Event saveEvent() {
        return eventRepository.save(Event.builder()
                .eventCode("SHOW_" + System.nanoTime())
                .name("Concert")
                .venue("Hall")
                .category(EventCategory.CONCERT)
                .eventDateTime(LocalDateTime.now().plusDays(3))
                .ticketPrice(new BigDecimal("20.00"))
                .seatsAvailable(40)
                .build());
    }

    private Booking saveBooking(User owner, Event event, int tickets, LocalDateTime bookedAt) {
        return bookingRepository.save(Booking.builder()
                .user(owner)
                .event(event)
                .numberOfTickets(tickets)
                .totalPrice(new BigDecimal("20.00").multiply(BigDecimal.valueOf(tickets)))
                .bookedAt(bookedAt)
                .status(BookingStatus.CONFIRMED)
                .build());
    }

    private static EventUpsertRequest eventRequest() {
        return new EventUpsertRequest(
                "ROCK_01",
                "Rock Night",
                "Hall A",
                EventCategory.CONCERT,
                LocalDateTime.of(2030, 6, 1, 18, 0),
                new BigDecimal("49.50"),
                100
        );
    }

    private enum AdminAction {
        CREATE, UPDATE, DELETE, ADD_SEATS
    }
}
