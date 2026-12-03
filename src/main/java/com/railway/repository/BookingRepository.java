package com.railway.repository;

import com.railway.db.DatabaseConnection;
import com.railway.model.Booking;
import com.railway.model.BookingStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class BookingRepository {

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
