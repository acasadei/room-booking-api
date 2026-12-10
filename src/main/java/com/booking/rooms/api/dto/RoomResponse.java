package com.booking.rooms.api.dto;

import java.util.Set;

public record RoomResponse(
    Long id,
    String name,
    int capacity,
    Set<String> equipments
) {}