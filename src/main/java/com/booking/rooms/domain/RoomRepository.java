package com.booking.rooms.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT DISTINCT r FROM Room r
        LEFT JOIN r.equipments eq
        WHERE (:minCapacity IS NULL OR r.capacity >= :minCapacity)
          AND (:equipment IS NULL OR LOWER(eq) = LOWER(:equipment))
        ORDER BY r.id ASC
        """)
    List<Room> findByFilters(
        @Param("minCapacity") Integer minCapacity,
        @Param("equipment") String equipment
    );
}