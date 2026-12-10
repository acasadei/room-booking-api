package com.booking.rooms.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateRoomRequest(
    @NotBlank(message = "Le nom de la salle est obligatoire")
    @Size(max = 100, message = "Le nom de la salle ne doit pas dépasser 100 caractères")
    String name,

    @Positive(message = "La capacité doit être strictement positive")
    int capacity,

    Set<@NotBlank(message = "Un équipement ne peut pas être vide") String> equipments
) {}
