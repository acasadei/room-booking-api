package com.booking.rooms.service;

import com.booking.rooms.api.dto.CreateRoomRequest;
import com.booking.rooms.api.dto.RoomResponse;
import com.booking.rooms.api.mapper.RoomMapper;
import com.booking.rooms.domain.Room;
import com.booking.rooms.domain.RoomRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomMapper roomMapper;

    public RoomService(RoomRepository roomRepository, RoomMapper roomMapper) {
        this.roomRepository = roomRepository;
        this.roomMapper = roomMapper;
    }

    @Transactional
    public RoomResponse createRoom(CreateRoomRequest request) {
        Room room = roomMapper.toEntity(request);
        Room saved = roomRepository.save(room);
        return roomMapper.toResponse(saved);
    }

    public List<RoomResponse> findRooms(Integer minCapacity, String equipment) {
        String normalizedEquipment = normalizeFilter(equipment);
        return roomRepository.findByFilters(minCapacity, normalizedEquipment)
            .stream()
            .map(roomMapper::toResponse)
            .toList();
    }

    private String normalizeFilter(String equipment) {
        if (equipment == null || equipment.isBlank()) {
            return null;
        }
        return equipment.trim().toUpperCase(Locale.ROOT);
    }
}