package com.booking.rooms.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;

public record CreateBookingRequest(
    @NotNull(message = "L'identifiant de la salle est obligatoire")
    Long roomId,

    @Positive(message = "Le nombre de participants doit être strictement positif")
    int attendeeCount,

    @NotNull(message = "La date de début est obligatoire")
    Instant startTime,

    @NotNull(message = "La date de fin est obligatoire")
    Instant endTime
) {}