package com.booking.rooms.domain;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
        FROM Booking b
        WHERE b.room.id = :roomId
          AND b.startTime < :endTime
          AND b.endTime > :startTime
        """)
    boolean existsOverlappingBooking(
        @Param("roomId") Long roomId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );

    @Query("""
        SELECT b FROM Booking b
        WHERE b.room.id = :roomId
          AND b.endTime > :now
        ORDER BY b.startTime ASC
        """)
    List<Booking> findUpcomingBookings(
        @Param("roomId") Long roomId,
        @Param("now") Instant now
    );
}
