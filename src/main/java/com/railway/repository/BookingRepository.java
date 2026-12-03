package com.railway.repository;

import com.railway.db.DatabaseConnection;
import com.railway.model.Booking;
import com.railway.model.BookingDetails;
import com.railway.model.BookingStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class BookingRepository {

    private static final String DETAILS_SELECT = """
            SELECT b.id AS booking_id, b.pnr, b.status, b.seat_number, b.waitlist_position,
                   b.booked_at, b.cancelled_at,
                   t.train_number, t.train_name, t.source_station, t.destination_station, t.fare,
                   p.id AS passenger_id, p.full_name AS passenger_name, p.email AS passenger_email
            FROM bookings b
            JOIN trains t ON b.train_id = t.id
            JOIN passengers p ON b.passenger_id = p.id
            """;

    private final TrainRepository.ConnectionSupplier connectionSupplier;

    public BookingRepository() {
        this(DatabaseConnection::getConnection);
    }

    public BookingRepository(TrainRepository.ConnectionSupplier connectionSupplier) {
        if (connectionSupplier == null) {
            throw new IllegalArgumentException("connectionSupplier must not be null");
        }
        this.connectionSupplier = connectionSupplier;
    }

    public Booking insertBooking(Connection conn, Booking booking) throws SQLException {
        String sql = """
                INSERT INTO bookings (pnr, train_id, passenger_id, seat_number, waitlist_position, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, booking.getPnr());
            stmt.setLong(2, booking.getTrainId());
            stmt.setLong(3, booking.getPassengerId());
            setNullableInt(stmt, 4, booking.getSeatNumber());
            setNullableInt(stmt, 5, booking.getWaitlistPosition());
            stmt.setString(6, booking.getStatus().name());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    booking.setId(keys.getLong(1));
                }
            }
            return booking;
        }
    }

    public boolean existsByPnr(Connection conn, String pnr) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE pnr = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pnr);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<BookingDetails> findDetailsByPnr(String pnr) throws SQLException {
        if (pnr == null || pnr.isBlank()) {
            throw new IllegalArgumentException("PNR must not be blank");
        }

        String sql = DETAILS_SELECT + " WHERE b.pnr = ?";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pnr.trim().toUpperCase());
            List<BookingDetails> results = readBookingDetails(stmt);
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        }
    }

    public List<BookingDetails> findHistoryByPassengerId(long passengerId) throws SQLException {
        if (passengerId <= 0) {
            throw new IllegalArgumentException("Passenger ID must be positive");
        }

        String sql = DETAILS_SELECT + " WHERE b.passenger_id = ? ORDER BY b.booked_at DESC, b.id DESC";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, passengerId);
            return readBookingDetails(stmt);
        }
    }

    public List<BookingDetails> findHistoryByPassengerEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email must not be blank");
        }

        String sql = DETAILS_SELECT + " WHERE LOWER(TRIM(p.email)) = LOWER(?) ORDER BY b.booked_at DESC, b.id DESC";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            return readBookingDetails(stmt);
        }
    }

    public Integer findNextAvailableSeatNumber(Connection conn, long trainId, int totalSeats) throws SQLException {
        String sql = """
                SELECT seat_number
                FROM bookings
                WHERE train_id = ? AND status = 'CONFIRMED' AND seat_number IS NOT NULL
                FOR UPDATE
                """;
        Set<Integer> occupied = new HashSet<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    occupied.add(rs.getInt("seat_number"));
                }
            }
        }
        for (int seat = 1; seat <= totalSeats; seat++) {
            if (!occupied.contains(seat)) {
                return seat;
            }
        }
        return null;
    }

    public int findNextWaitlistPosition(Connection conn, long trainId) throws SQLException {
        String sql = """
                SELECT COALESCE(MAX(waitlist_position), 0) + 1 AS next_pos
                FROM bookings
                WHERE train_id = ? AND status = 'WAITING'
                FOR UPDATE
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("next_pos") : 1;
            }
        }
    }

    public TrainRepository.ConnectionSupplier getConnectionSupplier() {
        return connectionSupplier;
    }

    private static void setNullableInt(PreparedStatement stmt, int index, Integer value) throws SQLException {
        if (value != null) {
            stmt.setInt(index, value);
        } else {
            stmt.setNull(index, Types.INTEGER);
        }
    }

    private static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    private static List<BookingDetails> readBookingDetails(PreparedStatement stmt) throws SQLException {
        List<BookingDetails> list = new ArrayList<>();
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new BookingDetails(
                        rs.getLong("booking_id"),
                        rs.getString("pnr"),
                        BookingStatus.valueOf(rs.getString("status")),
                        getNullableInt(rs, "seat_number"),
                        getNullableInt(rs, "waitlist_position"),
                        getNullableDateTime(rs, "booked_at"),
                        getNullableDateTime(rs, "cancelled_at"),
                        rs.getString("train_number"),
                        rs.getString("train_name"),
                        rs.getString("source_station"),
                        rs.getString("destination_station"),
                        rs.getBigDecimal("fare"),
                        rs.getLong("passenger_id"),
                        rs.getString("passenger_name"),
                        rs.getString("passenger_email")
                ));
            }
        }
        return list;
    }

    public static Booking mapRow(ResultSet rs) throws SQLException {
        return new Booking(
                rs.getLong("id"),
                rs.getString("pnr"),
                rs.getLong("train_id"),
                rs.getLong("passenger_id"),
                getNullableInt(rs, "seat_number"),
                getNullableInt(rs, "waitlist_position"),
                BookingStatus.valueOf(rs.getString("status")),
                getNullableDateTime(rs, "booked_at"),
                getNullableDateTime(rs, "cancelled_at")
        );
    }
}
