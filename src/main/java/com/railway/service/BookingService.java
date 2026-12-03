package com.railway.service;

import com.railway.db.DatabaseConnection;
import com.railway.model.Booking;
import com.railway.model.BookingStatus;
import com.railway.model.Train;
import com.railway.repository.BookingRepository;
import com.railway.repository.TrainRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransactionRollbackException;
import java.util.Optional;

public class BookingService {

    private static final int MAX_PNR_ATTEMPTS = 10;
    private static final int MAX_TX_RETRIES = 3;

    private final TrainRepository.ConnectionSupplier connectionSupplier;
    private final BookingRepository bookingRepository;

    public BookingService() {
        this(DatabaseConnection::getConnection, new BookingRepository());
    }

    public BookingService(TrainRepository.ConnectionSupplier connectionSupplier, BookingRepository bookingRepository) {
        if (connectionSupplier == null || bookingRepository == null) {
            throw new IllegalArgumentException("Dependencies must not be null");
        }
        this.connectionSupplier = connectionSupplier;
        this.bookingRepository = bookingRepository;
    }

    public Booking bookTicket(long passengerId, String trainNumber) throws SQLException {
        if (passengerId <= 0) {
            throw new IllegalArgumentException("Passenger ID must be positive");
        }
        if (trainNumber == null || trainNumber.isBlank()) {
            throw new IllegalArgumentException("Train number must not be blank");
        }

        String normalizedTrainNumber = trainNumber.trim();
        return executeInTransaction(conn -> {
            if (!passengerExists(conn, passengerId)) {
                throw new IllegalArgumentException("Passenger not found with ID: " + passengerId);
            }

            Train train = lockTrainByNumber(conn, normalizedTrainNumber);
            if (train == null) {
                throw new IllegalArgumentException("Train not found with number: " + normalizedTrainNumber);
            }

            String pnr = generateUniquePnr(conn);

            if (train.getAvailableSeats() > 0) {
                Integer seatNumber = bookingRepository.findNextAvailableSeatNumber(
                        conn, train.getId(), train.getTotalSeats());
                if (seatNumber != null && decrementAvailableSeat(conn, train.getId())) {
                    Booking confirmed = new Booking(
                            pnr,
                            train.getId(),
                            passengerId,
                            seatNumber,
                            null,
                            BookingStatus.CONFIRMED
                    );
                    return bookingRepository.insertBooking(conn, confirmed);
                }
            }

            int waitlistPosition = bookingRepository.findNextWaitlistPosition(conn, train.getId());
            Booking waiting = new Booking(
                    pnr,
                    train.getId(),
                    passengerId,
                    null,
                    waitlistPosition,
                    BookingStatus.WAITING
            );
            return bookingRepository.insertBooking(conn, waiting);
        });
    }

    public CancellationResult cancelBooking(String pnr) throws SQLException {
        if (pnr == null || pnr.isBlank()) {
            throw new IllegalArgumentException("PNR must not be blank");
        }

        String normalizedPnr = pnr.trim().toUpperCase();
        return executeInTransaction(conn -> {
            Long trainId = findTrainIdForBooking(conn, normalizedPnr);
            if (trainId == null) {
                throw new IllegalArgumentException("Booking not found for PNR: " + normalizedPnr);
            }

            lockTrainById(conn, trainId);

            Booking booking = lockBookingByPnr(conn, normalizedPnr);
            if (booking == null) {
                throw new IllegalArgumentException("Booking not found for PNR: " + normalizedPnr);
            }
            if (booking.getStatus() == BookingStatus.CANCELLED) {
                throw new IllegalStateException("Booking " + booking.getPnr() + " is already cancelled");
            }

            if (booking.getStatus() == BookingStatus.WAITING) {
                Integer removedPos = booking.getWaitlistPosition();
                markBookingCancelled(conn, booking.getId());
                if (removedPos != null) {
                    shiftWaitlistUp(conn, booking.getTrainId(), removedPos);
                }
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setWaitlistPosition(null);
                return new CancellationResult(booking, Optional.empty());
            }

            Integer freedSeat = booking.getSeatNumber();
            markBookingCancelled(conn, booking.getId());
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setSeatNumber(null);

            Booking nextWaiting = lockFirstWaitingBooking(conn, booking.getTrainId());
            if (nextWaiting != null && freedSeat != null) {
                Integer promotedOldPos = nextWaiting.getWaitlistPosition();
                promoteBookingToSeat(conn, nextWaiting.getId(), freedSeat);
                if (promotedOldPos != null) {
                    shiftWaitlistUp(conn, booking.getTrainId(), promotedOldPos);
                }
                nextWaiting.setStatus(BookingStatus.CONFIRMED);
                nextWaiting.setSeatNumber(freedSeat);
                nextWaiting.setWaitlistPosition(null);
                return new CancellationResult(booking, Optional.of(nextWaiting));
            }

            incrementAvailableSeat(conn, booking.getTrainId());
            return new CancellationResult(booking, Optional.empty());
        });
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T apply(Connection conn) throws SQLException;
    }

    private <T> T executeInTransaction(SqlWork<T> work) throws SQLException {
        for (int attempt = 1; attempt <= MAX_TX_RETRIES; attempt++) {
            try (Connection conn = connectionSupplier.get()) {
                boolean previousAutoCommit = conn.getAutoCommit();
                int previousIsolation = conn.getTransactionIsolation();
                conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                conn.setAutoCommit(false);
                try {
                    T result = work.apply(conn);
                    conn.commit();
                    return result;
                } catch (Exception e) {
                    conn.rollback();
                    if (e instanceof SQLTransactionRollbackException && attempt < MAX_TX_RETRIES) {
                        continue;
                    }
                    if (e instanceof SQLException sqlEx) {
                        throw sqlEx;
                    }
                    if (e instanceof RuntimeException runtimeEx) {
                        throw runtimeEx;
                    }
                    throw new SQLException("Transaction failed", e);
                } finally {
                    conn.setAutoCommit(previousAutoCommit);
                    conn.setTransactionIsolation(previousIsolation);
                }
            }
        }
        throw new SQLException("Transaction failed after retries due to concurrent contention");
    }

    private String generateUniquePnr(Connection conn) throws SQLException {
        for (int attempt = 0; attempt < MAX_PNR_ATTEMPTS; attempt++) {
            String pnr = PnrGenerator.generate();
            if (!bookingRepository.existsByPnr(conn, pnr)) {
                return pnr;
            }
        }
        throw new SQLException("Could not generate a unique PNR");
    }

    private boolean passengerExists(Connection conn, long passengerId) throws SQLException {
        String sql = "SELECT 1 FROM passengers WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, passengerId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Train lockTrainByNumber(Connection conn, String trainNumber) throws SQLException {
        String sql = """
                SELECT id, train_number, train_name, source_station, destination_station,
                       total_seats, available_seats, fare
                FROM trains
                WHERE train_number = ?
                FOR UPDATE
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, trainNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Train train = new Train(
                        rs.getString("train_number"),
                        rs.getString("train_name"),
                        rs.getString("source_station"),
                        rs.getString("destination_station"),
                        rs.getInt("total_seats"),
                        rs.getInt("available_seats"),
                        rs.getBigDecimal("fare")
                );
                train.setId(rs.getLong("id"));
                return train;
            }
        }
    }

    private void lockTrainById(Connection conn, long trainId) throws SQLException {
        String sql = "SELECT id FROM trains WHERE id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Train not found for ID: " + trainId);
                }
            }
        }
    }

    private Long findTrainIdForBooking(Connection conn, String pnr) throws SQLException {
        String sql = "SELECT train_id FROM bookings WHERE pnr = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pnr);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong("train_id") : null;
            }
        }
    }

    private Booking lockBookingByPnr(Connection conn, String pnr) throws SQLException {
        String sql = """
                SELECT id, pnr, train_id, passenger_id, seat_number, waitlist_position,
                       status, booked_at, cancelled_at
                FROM bookings
                WHERE pnr = ?
                FOR UPDATE
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pnr);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? BookingRepository.mapRow(rs) : null;
            }
        }
    }

    private Booking lockFirstWaitingBooking(Connection conn, long trainId) throws SQLException {
        String sql = """
                SELECT id, pnr, train_id, passenger_id, seat_number, waitlist_position,
                       status, booked_at, cancelled_at
                FROM bookings
                WHERE train_id = ? AND status = 'WAITING'
                ORDER BY id ASC
                LIMIT 1
                FOR UPDATE
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? BookingRepository.mapRow(rs) : null;
            }
        }
    }

    private void markBookingCancelled(Connection conn, long bookingId) throws SQLException {
        String sql = """
                UPDATE bookings
                SET status = 'CANCELLED',
                    seat_number = NULL,
                    waitlist_position = NULL,
                    cancelled_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, bookingId);
            stmt.executeUpdate();
        }
    }

    private void promoteBookingToSeat(Connection conn, long bookingId, int seatNumber) throws SQLException {
        String sql = """
                UPDATE bookings
                SET status = 'CONFIRMED',
                    seat_number = ?,
                    waitlist_position = NULL
                WHERE id = ?
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, seatNumber);
            stmt.setLong(2, bookingId);
            stmt.executeUpdate();
        }
    }

    private void shiftWaitlistUp(Connection conn, long trainId, int removedPosition) throws SQLException {
        String sql = """
                UPDATE bookings
                SET waitlist_position = waitlist_position - 1
                WHERE train_id = ? AND status = 'WAITING' AND waitlist_position > ?
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            stmt.setInt(2, removedPosition);
            stmt.executeUpdate();
        }
    }

    private boolean decrementAvailableSeat(Connection conn, long trainId) throws SQLException {
        String sql = "UPDATE trains SET available_seats = available_seats - 1 WHERE id = ? AND available_seats > 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            return stmt.executeUpdate() > 0;
        }
    }

    private void incrementAvailableSeat(Connection conn, long trainId) throws SQLException {
        String sql = "UPDATE trains SET available_seats = available_seats + 1 WHERE id = ? AND available_seats < total_seats";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            stmt.executeUpdate();
        }
    }
}
