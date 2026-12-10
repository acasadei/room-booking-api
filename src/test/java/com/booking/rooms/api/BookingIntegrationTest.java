package com.booking.rooms.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.booking.rooms.api.dto.CreateBookingRequest;
import com.booking.rooms.api.dto.CreateRoomRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class BookingIntegrationTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-10T10:00:00Z");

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

    @Test
    void shouldExecuteFullBookingLifecycleAndHandle400And409() throws Exception {
        // 1. Créer une salle (201 Created)
        CreateRoomRequest roomRequest = new CreateRoomRequest(
            "Salle Orion",
            8,
            Set.of("PROJECTOR", "SCREEN")
        );

        MvcResult roomResult = mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(roomRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name", is("Salle Orion")))
            .andExpect(jsonPath("$.capacity", is(8)))
            .andReturn();

        JsonNode roomJson = objectMapper.readTree(roomResult.getResponse().getContentAsString());
        long roomId = roomJson.get("id").asLong();

        // 2. Dépassement de capacité -> 400 Bad Request (ProblemDetail)
        CreateBookingRequest overCapacityRequest = new CreateBookingRequest(
            roomId,
            10,
            Instant.parse("2026-12-10T11:00:00Z"),
            Instant.parse("2026-12-10T12:00:00Z")
        );

        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(overCapacityRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status", is(400)));

        // 3. Créer une réservation valide -> 201 Created
        Instant start1 = Instant.parse("2026-12-10T11:00:00Z");
        Instant end1 = Instant.parse("2026-12-10T12:00:00Z");
        CreateBookingRequest validBooking = new CreateBookingRequest(roomId, 6, start1, end1);

        MvcResult bookingResult = mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validBooking)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.roomId", is((int) roomId)))
            .andExpect(jsonPath("$.attendeeCount", is(6)))
            .andReturn();

        long bookingId = objectMapper.readTree(bookingResult.getResponse().getContentAsString())
            .get("id")
            .asLong();

        // 4. Chevauchement de créneau -> 409 Conflict
        CreateBookingRequest overlappingBooking = new CreateBookingRequest(
            roomId,
            4,
            Instant.parse("2026-12-10T11:30:00Z"),
            Instant.parse("2026-12-10T12:30:00Z")
        );

        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(overlappingBooking)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status", is(409)));

        // 5. Lister les réservations à venir -> 200 OK
        mockMvc.perform(get("/api/rooms/{roomId}/bookings", roomId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id", is((int) bookingId)));

        // 6. Annuler la réservation -> 204 No Content
        mockMvc.perform(delete("/api/bookings/{bookingId}", bookingId))
            .andExpect(status().isNoContent());

        // 7. Le créneau est de nouveau libre -> 201 Created
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validBooking)))
            .andExpect(status().isCreated());
    }
}
