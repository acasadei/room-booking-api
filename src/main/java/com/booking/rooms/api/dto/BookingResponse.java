package com.booking.rooms.api.dto;

import java.time.Instant;

public record BookingResponse(
    Long id,
    Long roomId,
    String roomName,
    int attendeeCount,
    Instant startTime,
    Instant endTime,
    Instant createdAt,
    String createdBy
) {}