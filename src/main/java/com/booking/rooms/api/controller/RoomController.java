package com.booking.rooms.api.controller;

import com.booking.rooms.api.dto.BookingResponse;
import com.booking.rooms.api.dto.CreateRoomRequest;
import com.booking.rooms.api.dto.RoomResponse;
import com.booking.rooms.service.BookingService;
import com.booking.rooms.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
@Tag(name = "Rooms", description = "Gestion des salles et consultation de leurs réservations")
public class RoomController {

    private final RoomService roomService;
    private final BookingService bookingService;

    public RoomController(RoomService roomService, BookingService bookingService) {
        this.roomService = roomService;
        this.bookingService = bookingService;
    }

    @PostMapping
    @Operation(summary = "Créer une salle")
    @ApiResponse(responseCode = "201", description = "Salle créée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody CreateRoomRequest request) {
        RoomResponse created = roomService.createRoom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les salles avec filtres optionnels")
    @ApiResponse(responseCode = "200", description = "Liste des salles")
    public ResponseEntity<List<RoomResponse>> getRooms(
        @RequestParam(required = false) Integer minCapacity,
        @RequestParam(required = false) String equipment
    ) {
        return ResponseEntity.ok(roomService.findRooms(minCapacity, equipment));
    }

    @GetMapping("/{roomId}/bookings")
    @Operation(summary = "Lister les réservations à venir d'une salle, triées par date de début")
    @ApiResponse(responseCode = "200", description = "Réservations à venir")
    @ApiResponse(responseCode = "404", description = "Salle introuvable")
    public ResponseEntity<List<BookingResponse>> getUpcomingBookings(@PathVariable Long roomId) {
        return ResponseEntity.ok(bookingService.getUpcomingBookings(roomId));
    }
}