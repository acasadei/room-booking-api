package com.booking.rooms.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.booking.rooms.api.controller.AuthController.LoginRequest;
import com.booking.rooms.api.dto.BookingResponse;
import com.booking.rooms.api.dto.CreateBookingRequest;
import com.booking.rooms.api.dto.CreateRoomRequest;
import com.booking.rooms.api.dto.RoomResponse;
import com.booking.rooms.domain.AppUser;
import com.booking.rooms.domain.AppUserRepository;
import com.booking.rooms.domain.Role;
import com.booking.rooms.security.TestJwtKeys;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class OwnershipIntegrationTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-10T10:00:00Z");
    
    // Clé générée en mémoire pour la durée de la JVM de test
    private static final String TEST_JWT_SECRET = TestJwtKeys.randomHs256Base64();

    @DynamicPropertySource
    static void registerJwtSecret(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.secret", () -> TEST_JWT_SECRET);
    } 

    @TestConfiguration
    static class TestClockConfig {

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createSecondUser() {
        if (userRepository.findByUsername("bob").isEmpty()) {
            userRepository.save(new AppUser("bob", passwordEncoder.encode("Bob1234!"), Role.ROLE_USER));
        }
    }

    @Test
    void shouldEnforceOwnershipOnBookingCancellation() throws Exception {
        String adminToken = obtainToken("admin", "Admin1234!");
        String userToken = obtainToken("user", "User1234!");
        String bobToken = obtainToken("bob", "Bob1234!");

        MvcResult roomRes = mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateRoomRequest("Salle Vega", 8, Set.of("PROJECTOR"))
                )))
            .andExpect(status().isCreated())
            .andReturn();

        long roomId = objectMapper.readValue(
            roomRes.getResponse().getContentAsString(),
            RoomResponse.class
        ).id();

        MvcResult bookingRes = mockMvc.perform(post("/api/bookings")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new CreateBookingRequest(
                        roomId,
                        4,
                        Instant.parse("2026-12-10T11:00:00Z"),
                        Instant.parse("2026-12-10T12:00:00Z")
                    )
                )))
            .andExpect(status().isCreated())
            .andReturn();

        long bookingId = objectMapper.readValue(
            bookingRes.getResponse().getContentAsString(),
            BookingResponse.class
        ).id();

        // bob (autre USER) ne peut pas annuler la réservation de user -> 403
        mockMvc.perform(delete("/api/bookings/{bookingId}", bookingId)
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        // admin peut annuler la réservation de user -> 204
        mockMvc.perform(delete("/api/bookings/{bookingId}", bookingId)
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());
    }

    private String obtainToken(String username, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}