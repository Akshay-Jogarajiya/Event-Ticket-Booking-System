package com.eventbooking.security;

import com.eventbooking.domain.entity.Event;
import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.BookingStatus;
import com.eventbooking.domain.enums.EventCategory;
import com.eventbooking.domain.enums.Role;
import com.eventbooking.repository.BookingRepository;
import com.eventbooking.repository.EventRepository;
import com.eventbooking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private String customerToken;
    private String otherToken;
    private User customer;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        customer = userRepository.findByEmail("bookings-user@eventbooking.test")
                .orElseGet(() -> saveUser("bookings-user@eventbooking.test", Role.USER));
        User other = userRepository.findByEmail("bookings-other@eventbooking.test")
                .orElseGet(() -> saveUser("bookings-other@eventbooking.test", Role.USER));
        customerToken = jwtService.generateToken(UserPrincipal.from(customer));
        otherToken = jwtService.generateToken(UserPrincipal.from(other));
    }

    @Test
    void bookingSnapshotsPriceAndCancellationReturnsTheSeats() throws Exception {
        Event event = saveEvent("LIVE", LocalDateTime.now(ZoneOffset.UTC).plusDays(2), "25.00", 10);

        MvcResult booked = mockMvc.perform(post("/api/events/{id}/book", event.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tickets").value(2))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.eventCode").value("LIVE"))
                .andReturn();
        Number bookingId = com.jayway.jsonpath.JsonPath.read(booked.getResponse().getContentAsString(), "$.id");

        Event priced = eventRepository.findById(event.getId()).orElseThrow();
        priced.setTicketPrice(new BigDecimal("99.00"));
        eventRepository.save(priced);

        mockMvc.perform(get("/api/bookings/me").header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(bookingId.intValue()))
                .andExpect(jsonPath("$[0].totalPrice").value(50.0))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(8);

        mockMvc.perform(post("/api/bookings/{id}/cancel", bookingId.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);

        mockMvc.perform(post("/api/bookings/{id}/cancel", bookingId.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This booking is already cancelled"));
        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);

        mockMvc.perform(post("/api/bookings/{id}/cancel", bookingId.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidBookingRequestsDoNotChangeTheSeats() throws Exception {
        Event future = saveEvent("FUTURE", LocalDateTime.now(ZoneOffset.UTC).plusDays(2), "25.00", 2);
        Event started = saveEvent("STARTED", LocalDateTime.now(ZoneOffset.UTC).minusDays(1), "25.00", 10);

        mockMvc.perform(post("/api/events/{id}/book", future.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Not enough seats available"));

        mockMvc.perform(post("/api/events/{id}/book", future.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/events/{id}/book", started.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This event has already started"));

        mockMvc.perform(post("/api/events/{id}/book", 9_999_999)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event not found"));

        assertThat(eventRepository.findById(future.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(2);
        assertThat(eventRepository.findById(started.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void aStartedEventCannotBeCancelled() throws Exception {
        Event event = saveEvent("SOON", LocalDateTime.now(ZoneOffset.UTC).plusDays(2), "25.00", 5);
        MvcResult booked = mockMvc.perform(post("/api/events/{id}/book", event.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number bookingId = com.jayway.jsonpath.JsonPath.read(booked.getResponse().getContentAsString(), "$.id");

        Event stored = eventRepository.findById(event.getId()).orElseThrow();
        stored.setEventDateTime(LocalDateTime.now(ZoneOffset.UTC).minusHours(1));
        eventRepository.save(stored);

        mockMvc.perform(post("/api/bookings/{id}/cancel", bookingId.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This event has already started"));

        assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(4);
        assertThat(bookingRepository.findById(bookingId.longValue()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.CONFIRMED);
    }

    private User saveUser(String email, Role role) {
        return userRepository.save(User.builder()
                .fullName(role.name())
                .email(email)
                .password(passwordEncoder.encode("password12"))
                .role(role)
                .build());
    }

    private Event saveEvent(String code, LocalDateTime when, String price, int seats) {
        return eventRepository.save(Event.builder()
                .eventCode(code)
                .name(code)
                .venue("Hall")
                .category(EventCategory.CONCERT)
                .eventDateTime(when)
                .ticketPrice(new BigDecimal(price))
                .seatsAvailable(seats)
                .build());
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
