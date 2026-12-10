package com.booking.rooms.api.mapper;

import com.booking.rooms.api.dto.CreateRoomRequest;
import com.booking.rooms.api.dto.RoomResponse;
import com.booking.rooms.domain.Room;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class RoomMapper {

    public Room toEntity(CreateRoomRequest request) {
        Set<String> normalizedEquipments = normalizeEquipments(request.equipments());
        return new Room(
            request.name().trim(),
            request.capacity(),
            normalizedEquipments
        );
    }

    public RoomResponse toResponse(Room room) {
        return new RoomResponse(
            room.getId(),
            room.getName(),
            room.getCapacity(),
            Set.copyOf(room.getEquipments())
        );
    }

    public Set<String> normalizeEquipments(Set<String> equipments) {
        if (equipments == null || equipments.isEmpty()) {
            return Collections.emptySet();
        }
        return equipments.stream()
            .filter(eq -> eq != null && !eq.isBlank())
            .map(eq -> eq.trim().toUpperCase(Locale.ROOT))
            .collect(Collectors.toSet());
    }
}