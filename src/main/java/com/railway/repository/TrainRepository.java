package com.railway.repository;

import com.railway.db.DatabaseConnection;
import com.railway.model.Train;

import java.math.BigDecimal;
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

/**
 * JDBC repository for managing {@link Train} records in MySQL.
 */
public class TrainRepository {

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public TrainRepository() {
        this(DatabaseConnection::getConnection);
    }

    public TrainRepository(ConnectionSupplier connectionSupplier) {
        if (connectionSupplier == null) {
            throw new IllegalArgumentException("connectionSupplier must not be null");
        }
        this.connectionSupplier = connectionSupplier;
    }

    /**
     * Inserts a new train record and populates its generated database ID.
     */
    public Train addTrain(Train train) throws SQLException {
        validateTrain(train, false);

        String sql = """
                INSERT INTO trains (
                    train_number, train_name, source_station, destination_station,
                    total_seats, available_seats, fare
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindTrainColumns(stmt, train);
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    train.setId(keys.getLong(1));
                }
            }
            return train;
        }
    }

    private static final String SELECT_COLUMNS = """
            SELECT id, train_number, train_name, source_station, destination_station,
                   total_seats, available_seats, fare, created_at, updated_at
            FROM trains
            """;

    /**
     * Returns all trains ordered by train number.
     */
    public List<Train> listAllTrains() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY train_number";

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            return readTrains(stmt);
        }
    }

    /**
     * Searches trains matching the given source and destination stations (case-insensitive).
     */
    public List<Train> searchByRoute(String sourceStation, String destinationStation) throws SQLException {
        requireNonBlank(sourceStation, "Source station");
        requireNonBlank(destinationStation, "Destination station");

        String trimmedSource = sourceStation.trim();
        String trimmedDestination = destinationStation.trim();
        if (trimmedSource.equalsIgnoreCase(trimmedDestination)) {
            throw new IllegalArgumentException("Source and destination stations must be different");
        }

        String sql = SELECT_COLUMNS + """
                 WHERE LOWER(TRIM(source_station)) = LOWER(?)
                   AND LOWER(TRIM(destination_station)) = LOWER(?)
                 ORDER BY train_number
                """;

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, trimmedSource);
            stmt.setString(2, trimmedDestination);
            return readTrains(stmt);
        }
    }

    /**
     * Finds a train by its unique train number.
     */
    public Optional<Train> findByTrainNumber(String trainNumber) throws SQLException {
        requireNonBlank(trainNumber, "Train number");

        String sql = SELECT_COLUMNS + " WHERE train_number = ?";

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, trainNumber.trim());
            List<Train> results = readTrains(stmt);
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        }
    }

    /**
     * Updates an existing train identified by {@code train.getId()}.
     *
     * @return {@code true} if a matching train row was updated
     */
    public boolean updateTrain(Train train) throws SQLException {
        validateTrain(train, true);

        String sql = """
                UPDATE trains
                SET train_number = ?,
                    train_name = ?,
                    source_station = ?,
                    destination_station = ?,
                    total_seats = ?,
                    available_seats = ?,
                    fare = ?
                WHERE id = ?
                """;

        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            bindTrainColumns(stmt, train);
            stmt.setLong(8, train.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a train by its unique train number.
     *
     * @return {@code true} if a matching train row was deleted
     */
    public boolean removeTrainByNumber(String trainNumber) throws SQLException {
        if (trainNumber == null || trainNumber.isBlank()) {
            throw new IllegalArgumentException("Train number must not be blank");
        }

        String sql = "DELETE FROM trains WHERE train_number = ?";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, trainNumber.trim());
            return stmt.executeUpdate() > 0;
        }
    }

    private static void bindTrainColumns(PreparedStatement stmt, Train train) throws SQLException {
        stmt.setString(1, train.getTrainNumber().trim());
        stmt.setString(2, train.getTrainName().trim());
        stmt.setString(3, train.getSourceStation().trim());
        stmt.setString(4, train.getDestinationStation().trim());
        stmt.setInt(5, train.getTotalSeats());
        stmt.setInt(6, train.getAvailableSeats());
        stmt.setBigDecimal(7, train.getFare());
    }

    private static List<Train> readTrains(PreparedStatement stmt) throws SQLException {
        List<Train> trains = new ArrayList<>();
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                trains.add(mapRow(rs));
            }
        }
        return trains;
    }

    private static Train mapRow(ResultSet rs) throws SQLException {
        return new Train(
                rs.getLong("id"),
                rs.getString("train_number"),
                rs.getString("train_name"),
                rs.getString("source_station"),
                rs.getString("destination_station"),
                rs.getInt("total_seats"),
                rs.getInt("available_seats"),
                rs.getBigDecimal("fare"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                toLocalDateTime(rs.getTimestamp("updated_at"))
        );
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }

    private static void validateTrain(Train train, boolean requireId) {
        if (train == null) {
            throw new IllegalArgumentException("Train must not be null");
        }
        if (requireId && (train.getId() == null || train.getId() <= 0)) {
            throw new IllegalArgumentException("Valid train ID is required for update");
        }
        requireNonBlank(train.getTrainNumber(), "Train number");
        requireNonBlank(train.getTrainName(), "Train name");
        requireNonBlank(train.getSourceStation(), "Source station");
        requireNonBlank(train.getDestinationStation(), "Destination station");
        if (train.getTotalSeats() <= 0) {
            throw new IllegalArgumentException("Total seats must be greater than 0");
        }
        if (train.getAvailableSeats() < 0 || train.getAvailableSeats() > train.getTotalSeats()) {
            throw new IllegalArgumentException("Available seats must be between 0 and total seats");
        }
        if (train.getFare() == null || train.getFare().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Fare must be non-negative");
        }
    }

    private static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }
}
