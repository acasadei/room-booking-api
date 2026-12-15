package com.booking.rooms.api.mapper;

import com.booking.rooms.api.dto.BookingResponse;
import com.booking.rooms.domain.Booking;
import com.booking.rooms.domain.Room;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public Booking toEntity(
        Room room,
        int attendeeCount,
        Instant startTime,
        Instant endTime,
        Instant createdAt,
        String createdBy
    ) {
        return new Booking(room, attendeeCount, startTime, endTime, createdAt, createdBy);
    }

    public BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getRoom().getId(),
            booking.getRoom().getName(),
            booking.getAttendeeCount(),
            booking.getStartTime(),
            booking.getEndTime(),
            booking.getCreatedAt(),
            booking.getCreatedBy()
        );
    }
}