package com.railway.repository;

import com.railway.db.DatabaseConnection;
import com.railway.model.Passenger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class PassengerRepository {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9\\-\\s]{7,20}$");

    private static final String SELECT_COLUMNS = """
            SELECT id, full_name, age, gender, email, phone, created_at
            FROM passengers
            """;

    private final TrainRepository.ConnectionSupplier connectionSupplier;

    public PassengerRepository() {
        this(DatabaseConnection::getConnection);
    }

    public PassengerRepository(TrainRepository.ConnectionSupplier connectionSupplier) {
        if (connectionSupplier == null) {
            throw new IllegalArgumentException("connectionSupplier must not be null");
        }
        this.connectionSupplier = connectionSupplier;
    }

    public Passenger registerPassenger(Passenger passenger) throws SQLException {
        validatePassenger(passenger);

        String sql = """
                INSERT INTO passengers (full_name, age, gender, email, phone)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, passenger.getFullName().trim());
            stmt.setInt(2, passenger.getAge());
            stmt.setString(3, passenger.getGender().trim());
            stmt.setString(4, passenger.getEmail().trim().toLowerCase());
            stmt.setString(5, passenger.getPhone().trim());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    passenger.setId(keys.getLong(1));
                }
            }
            passenger.setEmail(passenger.getEmail().trim().toLowerCase());
            return passenger;
        }
    }

    public Optional<Passenger> findById(long id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("Passenger ID must be positive");
        }

        String sql = SELECT_COLUMNS + " WHERE id = ?";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            List<Passenger> results = readPassengers(stmt);
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        }
    }

    public Optional<Passenger> findByEmail(String email) throws SQLException {
        requireNonBlank(email, "Email");

        String sql = SELECT_COLUMNS + " WHERE LOWER(TRIM(email)) = LOWER(?)";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            List<Passenger> results = readPassengers(stmt);
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        }
    }

    public List<Passenger> listAllPassengers() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY id";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            return readPassengers(stmt);
        }
    }

    public static void validatePassenger(Passenger passenger) {
        if (passenger == null) {
            throw new IllegalArgumentException("Passenger must not be null");
        }
        requireText(passenger.getFullName(), "Full name", 100);
        if (passenger.getAge() <= 0 || passenger.getAge() > 150) {
            throw new IllegalArgumentException("Age must be between 1 and 150");
        }
        requireText(passenger.getGender(), "Gender", 20);
        requireText(passenger.getEmail(), "Email", 150);
        if (!EMAIL_PATTERN.matcher(passenger.getEmail().trim()).matches()) {
            throw new IllegalArgumentException("Invalid email format");
        }
        requireText(passenger.getPhone(), "Phone", 20);
        if (!PHONE_PATTERN.matcher(passenger.getPhone().trim()).matches()) {
            throw new IllegalArgumentException("Invalid phone number (expected 7-20 digits/characters)");
        }
    }

    private static void requireText(String value, String fieldName, int maxLength) {
        requireNonBlank(value, fieldName);
        if (value.trim().length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " must not exceed " + maxLength + " characters");
        }
    }

    private static List<Passenger> readPassengers(PreparedStatement stmt) throws SQLException {
        List<Passenger> passengers = new ArrayList<>();
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                passengers.add(mapRow(rs));
            }
        }
        return passengers;
    }

    private static Passenger mapRow(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        LocalDateTime createdTime = createdAt != null ? createdAt.toLocalDateTime() : null;
        return new Passenger(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getInt("age"),
                rs.getString("gender"),
                rs.getString("email"),
                rs.getString("phone"),
                createdTime
        );
    }

    private static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }
}
