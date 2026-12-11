package com.eventbooking.security;

import com.eventbooking.domain.entity.Booking;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EventIntegrationTest {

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

    private String adminToken;
    private String userToken;
    private User customer;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        User admin = userRepository.findByEmail("events-admin@eventbooking.test").orElseGet(() -> saveUser(
                "events-admin@eventbooking.test",
                Role.ADMIN
        ));
        customer = userRepository.findByEmail("events-user@eventbooking.test").orElseGet(() -> saveUser(
                "events-user@eventbooking.test",
                Role.USER
        ));
        adminToken = jwtService.generateToken(UserPrincipal.from(admin));
        userToken = jwtService.generateToken(UserPrincipal.from(customer));
    }

    @Test
    void adminCanCreateUpdateAddSeatsAndDeleteAnEvent() throws Exception {
        String createdId = mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("Rock_01", "Rock Night", "Hall A", "CONCERT", "2030-07-01T20:00:00", "49.50", 100)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("Rock_01"))
                .andExpect(jsonPath("$.name").value("Rock Night"))
                .andExpect(jsonPath("$.venue").value("Hall A"))
                .andExpect(jsonPath("$.category").value("CONCERT"))
                .andExpect(jsonPath("$.seatsAvailable").value(100))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(createdId, "$.id");

        mockMvc.perform(put("/api/events/{id}", id.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("Rock_01", "Rock Night Late", "Hall B", "CONCERT", "2030-07-02T21:00:00", "55.00", 80)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rock Night Late"))
                .andExpect(jsonPath("$.venue").value("Hall B"))
                .andExpect(jsonPath("$.seatsAvailable").value(80));

        mockMvc.perform(post("/api/events/{id}/add-seats", id.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(130));

        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").value("Rock_01"))
                .andExpect(jsonPath("$[0].seatsAvailable").value(130));

        mockMvc.perform(delete("/api/events/{id}", id.longValue())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void duplicateEventCodesAreRejectedIgnoringCase() throws Exception {
        String body = eventJson("Rock_01", "Rock Night", "Hall A", "CONCERT", "2030-07-01T20:00:00", "49.50", 100);
        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("rock_01", "Other", "Hall B", "SPORTS", "2030-08-01T20:00:00", "20.00", 10)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An event with this code already exists"));
    }

    @Test
    void upcomingListOmitsStartedEventsAndSearchFiltersTheCatalogue() throws Exception {
        saveEvent("PAST", "Old Rock", "Hall A", EventCategory.CONCERT, LocalDateTime.of(2020, 1, 1, 20, 0), "50.00", 10);
        saveEvent("JUNE_A", "Rock Night", "Hall A", EventCategory.CONCERT, LocalDateTime.of(2030, 6, 1, 20, 0), "50.00", 10);
        saveEvent("JUNE_B", "Jazz Noon", "Hall B", EventCategory.THEATRE, LocalDateTime.of(2030, 6, 2, 12, 0), "20.00", 10);
        saveEvent("AUG", "100% Sold Out", "Arena", EventCategory.SPORTS, LocalDateTime.of(2030, 8, 1, 18, 0), "80.00", 10);

        mockMvc.perform(get("/api/events").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].eventCode").value("JUNE_A"))
                .andExpect(jsonPath("$[1].eventCode").value("JUNE_B"))
                .andExpect(jsonPath("$[2].eventCode").value("AUG"));

        mockMvc.perform(get("/api/events/search")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .param("name", "rock")
                        .param("category", "CONCERT")
                        .param("minPrice", "40")
                        .param("maxPrice", "60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].eventCode").value("PAST"))
                .andExpect(jsonPath("$[1].eventCode").value("JUNE_A"));

        mockMvc.perform(get("/api/events/search")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .param("name", "100%")
                        .param("venue", "Arena")
                        .param("from", "2030-08-01T00:00:00")
                        .param("to", "2030-08-31T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventCode").value("AUG"));

        mockMvc.perform(get("/api/events/search")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .param("from", "2030-09-01T00:00:00")
                        .param("to", "2030-08-01T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("from must be on or before to"));

        mockMvc.perform(get("/api/events/search")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .param("minPrice", "90")
                        .param("maxPrice", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("minPrice must be less than or equal to maxPrice"));
    }

    @Test
    void eventWithBookingsCannotBeDeletedAndMissingEventsAreNotFound() throws Exception {
        Event event = saveEvent("BOOKED", "Booked Show", "Hall A", EventCategory.CONCERT, LocalDateTime.of(2030, 7, 1, 20, 0), "25.00", 20);
        bookingRepository.save(Booking.builder()
                .user(customer)
                .event(event)
                .numberOfTickets(2)
                .totalPrice(new BigDecimal("50.00"))
                .bookedAt(LocalDateTime.of(2026, 12, 1, 10, 0))
                .status(BookingStatus.CONFIRMED)
                .build());

        mockMvc.perform(delete("/api/events/{id}", event.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The event cannot be deleted because bookings exist"));

        mockMvc.perform(put("/api/events/{id}", 9_999_999)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("MISSING", "Missing", "Hall", "CONCERT", "2030-07-01T20:00:00", "10.00", 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event not found"));

        mockMvc.perform(post("/api/events/{id}/add-seats", 9_999_999)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\":5}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidEventBodyIsRejected() throws Exception {
        mockMvc.perform(post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("bad code", "", "Hall", "CONCERT", "2030-07-01T20:00:00", "0", 100)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.eventCode").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.ticketPrice").exists());
    }

    private User saveUser(String email, Role role) {
        return userRepository.save(User.builder()
                .fullName(role.name())
                .email(email)
                .password(passwordEncoder.encode("password12"))
                .role(role)
                .build());
    }

    private Event saveEvent(
            String code,
            String name,
            String venue,
            EventCategory category,
            LocalDateTime when,
            String price,
            int seats
    ) {
        return eventRepository.save(Event.builder()
                .eventCode(code)
                .name(name)
                .venue(venue)
                .category(category)
                .eventDateTime(when)
                .ticketPrice(new BigDecimal(price))
                .seatsAvailable(seats)
                .build());
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String eventJson(
            String code,
            String name,
            String venue,
            String category,
            String when,
            String price,
            int seats
    ) {
        return """
                {"eventCode":"%s","name":"%s","venue":"%s","category":"%s","eventDateTime":"%s","ticketPrice":%s,"seatsAvailable":%d}
                """.formatted(code, name, venue, category, when, price, seats);
    }
}
