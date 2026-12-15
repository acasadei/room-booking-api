package com.booking.rooms.service;

import com.booking.rooms.api.dto.BookingResponse;
import com.booking.rooms.api.dto.CreateBookingRequest;
import com.booking.rooms.api.exception.BookingConflictException;
import com.booking.rooms.api.exception.ForbiddenException;
import com.booking.rooms.api.exception.InvalidBookingException;
import com.booking.rooms.api.exception.ResourceNotFoundException;
import com.booking.rooms.api.mapper.BookingMapper;
import com.booking.rooms.domain.Booking;
import com.booking.rooms.domain.BookingRepository;
import com.booking.rooms.domain.Room;
import com.booking.rooms.domain.RoomRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final BookingMapper bookingMapper;
    private final Clock clock;

    public BookingService(
        BookingRepository bookingRepository,
        RoomRepository roomRepository,
        BookingMapper bookingMapper,
        Clock clock
    ) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.bookingMapper = bookingMapper;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request, String currentUsername) {
        Instant now = Instant.now(clock);
        validateTimeRange(request.startTime(), request.endTime(), now);

        Room room = roomRepository.findByIdForUpdate(request.roomId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Salle introuvable avec l'identifiant " + request.roomId()
            ));

        if (request.attendeeCount() > room.getCapacity()) {
            throw new InvalidBookingException(
                "Le nombre de participants (" + request.attendeeCount()
                    + ") dépasse la capacité de la salle (" + room.getCapacity() + ")"
            );
        }

        boolean overlaps = bookingRepository.existsOverlappingBooking(
            room.getId(),
            request.startTime(),
            request.endTime()
        );
        if (overlaps) {
            throw new BookingConflictException(
                "La salle " + room.getId() + " est déjà réservée sur ce créneau"
            );
        }

        Booking booking = bookingMapper.toEntity(
            room,
            request.attendeeCount(),
            request.startTime(),
            request.endTime(),
            now,
            currentUsername
        );
        Booking saved = bookingRepository.save(booking);
        return bookingMapper.toResponse(saved);
    }

    public List<BookingResponse> getUpcomingBookings(Long roomId) {
        if (!roomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("Salle introuvable avec l'identifiant " + roomId);
        }
        Instant now = Instant.now(clock);
        return bookingRepository.findUpcomingBookings(roomId, now)
            .stream()
            .map(bookingMapper::toResponse)
            .toList();
    }

    @Transactional
    public void cancelBooking(Long bookingId, String currentUsername, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Réservation introuvable avec l'identifiant " + bookingId
            ));

        boolean isOwner = booking.getCreatedBy().equals(currentUsername);
        if (!isOwner && !isAdmin) {
            throw new ForbiddenException(
                "Vous ne pouvez pas annuler une réservation créée par un autre utilisateur"
            );
        }

        bookingRepository.delete(booking);
    }

    private void validateTimeRange(Instant startTime, Instant endTime, Instant now) {
        if (!endTime.isAfter(startTime)) {
            throw new InvalidBookingException(
                "La date de fin doit être strictement postérieure à la date de début"
            );
        }
        if (startTime.isBefore(now)) {
            throw new InvalidBookingException(
                "Impossible de créer une réservation dans le passé"
            );
        }
    }
}