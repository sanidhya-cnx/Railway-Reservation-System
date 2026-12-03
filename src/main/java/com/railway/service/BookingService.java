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

public class BookingService {

    private static final int MAX_PNR_ATTEMPTS = 10;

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

        try (Connection conn = connectionSupplier.get()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (!passengerExists(conn, passengerId)) {
                    throw new IllegalArgumentException("Passenger not found with ID: " + passengerId);
                }

                Train train = findTrainByNumber(conn, trainNumber.trim());
                if (train == null) {
                    throw new IllegalArgumentException("Train not found with number: " + trainNumber.trim());
                }

                if (train.getAvailableSeats() <= 0) {
                    throw new IllegalStateException("No seats available on train " + train.getTrainNumber());
                }

                Integer seatNumber = bookingRepository.findNextAvailableSeatNumber(
                        conn, train.getId(), train.getTotalSeats());
                if (seatNumber == null || !decrementAvailableSeat(conn, train.getId())) {
                    throw new IllegalStateException("No seats available on train " + train.getTrainNumber());
                }

                String pnr = generateUniquePnr(conn);
                Booking booking = new Booking(
                        pnr,
                        train.getId(),
                        passengerId,
                        seatNumber,
                        BookingStatus.CONFIRMED
                );
                bookingRepository.insertBooking(conn, booking);
                conn.commit();
                return booking;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (e instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new SQLException("Booking failed", e);
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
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

    private Train findTrainByNumber(Connection conn, String trainNumber) throws SQLException {
        String sql = """
                SELECT id, train_number, train_name, source_station, destination_station,
                       total_seats, available_seats, fare
                FROM trains
                WHERE train_number = ?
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

    private boolean decrementAvailableSeat(Connection conn, long trainId) throws SQLException {
        String sql = "UPDATE trains SET available_seats = available_seats - 1 WHERE id = ? AND available_seats > 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, trainId);
            return stmt.executeUpdate() > 0;
        }
    }
}
