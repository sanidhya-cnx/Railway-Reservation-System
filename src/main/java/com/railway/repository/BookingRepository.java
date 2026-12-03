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
            SELECT b.id AS booking_id, b.pnr, b.status, b.seat_number, b.booked_at,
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
                INSERT INTO bookings (pnr, train_id, passenger_id, seat_number, status)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, booking.getPnr());
            stmt.setLong(2, booking.getTrainId());
            stmt.setLong(3, booking.getPassengerId());
            if (booking.getSeatNumber() != null) {
                stmt.setInt(4, booking.getSeatNumber());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setString(5, booking.getStatus().name());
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

        String sql = DETAILS_SELECT + " WHERE UPPER(TRIM(b.pnr)) = UPPER(?)";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pnr.trim());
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

    public TrainRepository.ConnectionSupplier getConnectionSupplier() {
        return connectionSupplier;
    }

    private static List<BookingDetails> readBookingDetails(PreparedStatement stmt) throws SQLException {
        List<BookingDetails> list = new ArrayList<>();
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int seatVal = rs.getInt("seat_number");
                Integer seatNumber = rs.wasNull() ? null : seatVal;
                Timestamp bookedAt = rs.getTimestamp("booked_at");
                LocalDateTime bookedTime = bookedAt != null ? bookedAt.toLocalDateTime() : null;
                list.add(new BookingDetails(
                        rs.getLong("booking_id"),
                        rs.getString("pnr"),
                        BookingStatus.valueOf(rs.getString("status")),
                        seatNumber,
                        bookedTime,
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

    protected static Booking mapRow(ResultSet rs) throws SQLException {
        int seatValue = rs.getInt("seat_number");
        Integer seatNumber = rs.wasNull() ? null : seatValue;
        Timestamp bookedAt = rs.getTimestamp("booked_at");
        LocalDateTime bookedTime = bookedAt != null ? bookedAt.toLocalDateTime() : null;
        return new Booking(
                rs.getLong("id"),
                rs.getString("pnr"),
                rs.getLong("train_id"),
                rs.getLong("passenger_id"),
                seatNumber,
                BookingStatus.valueOf(rs.getString("status")),
                bookedTime
        );
    }
}
