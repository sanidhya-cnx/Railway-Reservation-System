package com.railway.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a train and its seat availability.
 */
public class Train {
    private Long id;
    private String trainNumber;
    private String trainName;
    private String sourceStation;
    private String destinationStation;
    private int totalSeats;
    private int availableSeats;
    private BigDecimal fare;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Train() {
    }

    public Train(String trainNumber, String trainName, String sourceStation,
                 String destinationStation, int totalSeats, int availableSeats, BigDecimal fare) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.fare = fare;
    }

    public Train(Long id, String trainNumber, String trainName, String sourceStation,
                 String destinationStation, int totalSeats, int availableSeats,
                 BigDecimal fare, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(trainNumber, trainName, sourceStation, destinationStation, totalSeats, availableSeats, fare);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public void setSourceStation(String sourceStation) {
        this.sourceStation = sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public void setDestinationStation(String destinationStation) {
        this.destinationStation = destinationStation;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(int availableSeats) {
        this.availableSeats = availableSeats;
    }

    public BigDecimal getFare() {
        return fare;
    }

    public void setFare(BigDecimal fare) {
        this.fare = fare;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Train train)) {
            return false;
        }
        return Objects.equals(id, train.id) && Objects.equals(trainNumber, train.trainNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, trainNumber);
    }

    @Override
    public String toString() {
        return "Train{"
                + "id=" + id
                + ", trainNumber='" + trainNumber + '\''
                + ", trainName='" + trainName + '\''
                + ", sourceStation='" + sourceStation + '\''
                + ", destinationStation='" + destinationStation + '\''
                + ", totalSeats=" + totalSeats
                + ", availableSeats=" + availableSeats
                + ", fare=" + fare
                + '}';
    }
}
