package com.booking.rooms.api.controller;

import com.booking.rooms.api.dto.BookingResponse;
import com.booking.rooms.api.dto.CreateBookingRequest;
import com.booking.rooms.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Création et annulation des réservations")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @Operation(summary = "Créer une réservation")
    @ApiResponse(responseCode = "201", description = "Réservation créée")
    @ApiResponse(responseCode = "400", description = "Règle métier ou validation invalide")
    @ApiResponse(responseCode = "404", description = "Salle introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit de créneau")
    public ResponseEntity<BookingResponse> createBooking(
    	    @Valid @RequestBody CreateBookingRequest request, Authentication authentication) {
    	    BookingResponse created = bookingService.createBooking(request, authentication.getName());
    	    return ResponseEntity.status(HttpStatus.CREATED).body(created);
    	}

    @DeleteMapping("/{bookingId}")
    @Operation(summary = "Annuler une réservation")
    @ApiResponse(responseCode = "204", description = "Réservation annulée")
    @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    public ResponseEntity<Void> cancelBooking(
        @PathVariable Long bookingId,
        Authentication authentication
    ) {
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
        bookingService.cancelBooking(bookingId, authentication.getName(), isAdmin);
        return ResponseEntity.noContent().build();
    }
}