package com.booking.rooms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-10T10:00:00Z");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomRepository roomRepository;

    private BookingMapper bookingMapper;
    private Clock fixedClock;
    private BookingService bookingService;
    private Room room;

    @BeforeEach
    void setUp() throws Exception {
        fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        bookingMapper = new BookingMapper();
        bookingService = new BookingService(bookingRepository, roomRepository, bookingMapper, fixedClock);

        room = new Room("Salle Atlas", 10, Set.of("PROJECTOR", "WHITEBOARD"));
        setId(room, 1L);
    }

    @Test
    void shouldCreateBookingWhenValidAndNoOverlap() {
        Instant start = Instant.parse("2026-12-10T11:00:00Z");
        Instant end = Instant.parse("2026-12-10T12:00:00Z");
        CreateBookingRequest request = new CreateBookingRequest(1L, 8, start, end);

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            setId(b, 100L);
            return b;
        });

        BookingResponse response = bookingService.createBooking(request, "alice");

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(1L, response.roomId());
        assertEquals("Salle Atlas", response.roomName());
        assertEquals(8, response.attendeeCount());
        assertEquals(start, response.startTime());
        assertEquals(end, response.endTime());
        assertEquals(FIXED_NOW, response.createdAt());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void shouldAllowConsecutiveBookingsWithoutOverlap() {
        Instant firstStart = Instant.parse("2026-12-10T11:00:00Z");
        Instant firstEnd = Instant.parse("2026-12-10T12:00:00Z");
        Instant secondStart = Instant.parse("2026-12-10T12:00:00Z");
        Instant secondEnd = Instant.parse("2026-12-10T13:00:00Z");

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsOverlappingBooking(1L, firstStart, firstEnd)).thenReturn(false);
        when(bookingRepository.existsOverlappingBooking(1L, secondStart, secondEnd)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse first = bookingService.createBooking(
            new CreateBookingRequest(1L, 4, firstStart, firstEnd), "alice"
        );
        BookingResponse second = bookingService.createBooking(
            new CreateBookingRequest(1L, 4, secondStart, secondEnd), "alice"
        );

        assertEquals(firstEnd, second.startTime());
        assertEquals(firstStart, first.startTime());
    }

    @Test
    void shouldThrowConflictOnPartialOverlapAtStart() {
        // Existant : 12h00 - 14h00 ; Nouvelle : 11h00 - 13h00 (chevauche le début)
        Instant start = Instant.parse("2026-12-10T11:00:00Z");
        Instant end = Instant.parse("2026-12-10T13:00:00Z");

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(true);

        assertThrows(
            BookingConflictException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 5, start, end), "alice")
        );
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictOnPartialOverlapAtEnd() {
        // Existant : 11h00 - 12h00 ; Nouvelle : 11h30 - 13h00 (chevauche la fin)
        Instant start = Instant.parse("2026-12-10T11:30:00Z");
        Instant end = Instant.parse("2026-12-10T13:00:00Z");

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(true);

        assertThrows(
            BookingConflictException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 5, start, end), "alice")
        );
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictOnFullInclusion() {
        // Nouvelle : 11h00 - 14h00 englobe totalement une réservation 12h00 - 13h00
        Instant start = Instant.parse("2026-12-10T11:00:00Z");
        Instant end = Instant.parse("2026-12-10T14:00:00Z");

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(true);

        assertThrows(
            BookingConflictException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 5, start, end), "alice")
        );
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldThrowInvalidBookingWhenAttendeeCountExceedsCapacity() {
        Instant start = Instant.parse("2026-12-10T11:00:00Z");
        Instant end = Instant.parse("2026-12-10T12:00:00Z");

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));

        assertThrows(
            InvalidBookingException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 11, start, end), "alice")
        );
        verify(bookingRepository, never()).existsOverlappingBooking(any(), any(), any());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldThrowInvalidBookingWhenStartTimeInPastRelativeToClock() {
        Instant start = Instant.parse("2026-12-10T09:59:59Z");
        Instant end = Instant.parse("2026-12-10T11:00:00Z");

        assertThrows(
            InvalidBookingException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 4, start, end), "alice")
        );
        verify(roomRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void shouldThrowInvalidBookingWhenEndTimeBeforeOrEqualToStartTime() {
        Instant sameTime = Instant.parse("2026-12-10T12:00:00Z");

        assertThrows(
            InvalidBookingException.class,
            () -> bookingService.createBooking(new CreateBookingRequest(1L, 4, sameTime, sameTime), "alice")
        );
    }

    @Test
    void shouldReturnUpcomingBookingsUsingFixedClock() throws Exception {
        Booking upcoming = new Booking(
            room,
            6,
            Instant.parse("2026-12-10T14:00:00Z"),
            Instant.parse("2026-12-10T15:00:00Z"),
            FIXED_NOW,
            "alice"
        );
        setId(upcoming, 1L);

        when(roomRepository.existsById(1L)).thenReturn(true);
        when(bookingRepository.findUpcomingBookings(1L, FIXED_NOW)).thenReturn(List.of(upcoming));

        List<BookingResponse> result = bookingService.getUpcomingBookings(1L);

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).id());
        verify(bookingRepository).findUpcomingBookings(1L, FIXED_NOW);
    }

    @Test
    void shouldThrowNotFoundWhenCancellingUnknownBooking() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookingService.cancelBooking(99L, "alice", true));
    }
    
    @Test
    void shouldAllowOwnerToCancelOwnBooking() throws Exception {
        Booking booking = new Booking(
            room,
            4,
            Instant.parse("2026-12-10T14:00:00Z"),
            Instant.parse("2026-12-10T15:00:00Z"),
            FIXED_NOW,
            "alice"
        );
        setId(booking, 20L);

        when(bookingRepository.findById(20L)).thenReturn(Optional.of(booking));

        bookingService.cancelBooking(20L, "alice", false);

        verify(bookingRepository).delete(booking);
    }

    @Test
    void shouldThrowForbiddenWhenNonOwnerUserTriesToCancelBooking() throws Exception {
        Booking booking = new Booking(
            room,
            4,
            Instant.parse("2026-12-10T14:00:00Z"),
            Instant.parse("2026-12-10T15:00:00Z"),
            FIXED_NOW,
            "alice"
        );
        setId(booking, 20L);

        when(bookingRepository.findById(20L)).thenReturn(Optional.of(booking));

        assertThrows(
            ForbiddenException.class,
            () -> bookingService.cancelBooking(20L, "bob", false)
        );
        verify(bookingRepository, never()).delete(any());
    }

    @Test
    void shouldAllowAdminToCancelAnotherUserBooking() throws Exception {
        Booking booking = new Booking(
            room,
            4,
            Instant.parse("2026-12-10T14:00:00Z"),
            Instant.parse("2026-12-10T15:00:00Z"),
            FIXED_NOW,
            "alice"
        );
        setId(booking, 20L);

        when(bookingRepository.findById(20L)).thenReturn(Optional.of(booking));

        bookingService.cancelBooking(20L, "admin", true);

        verify(bookingRepository).delete(booking);
    }    
    
    

    private static void setId(Object entity, Long id) throws Exception {
        Field idField = entity.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}