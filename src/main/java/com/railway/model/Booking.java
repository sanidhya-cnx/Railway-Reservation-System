package com.railway.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a ticket booking identified by a unique PNR.
 * {@code seatNumber} is 1-based when {@link BookingStatus#CONFIRMED}, or {@code null}
 * when {@link BookingStatus#WAITING} or {@link BookingStatus#CANCELLED}.
 */
public class Booking {
    private Long id;
    private String pnr;
    private long trainId;
    private long passengerId;
    private Integer seatNumber;
    private BookingStatus status;
    private LocalDateTime bookedAt;

    public Booking() {
    }

    public Booking(String pnr, long trainId, long passengerId, Integer seatNumber, BookingStatus status) {
        this.pnr = pnr;
        this.trainId = trainId;
        this.passengerId = passengerId;
        this.seatNumber = seatNumber;
        this.status = status;
    }

    public Booking(Long id, String pnr, long trainId, long passengerId,
                   Integer seatNumber, BookingStatus status, LocalDateTime bookedAt) {
        this(pnr, trainId, passengerId, seatNumber, status);
        this.id = id;
        this.bookedAt = bookedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public long getTrainId() {
        return trainId;
    }

    public void setTrainId(long trainId) {
        this.trainId = trainId;
    }

    public long getPassengerId() {
        return passengerId;
    }

    public void setPassengerId(long passengerId) {
        this.passengerId = passengerId;
    }

    public Integer getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(Integer seatNumber) {
        this.seatNumber = seatNumber;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Booking booking)) {
            return false;
        }
        return Objects.equals(id, booking.id) && Objects.equals(pnr, booking.pnr);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, pnr);
    }

    @Override
    public String toString() {
        return "Booking{"
                + "id=" + id
                + ", pnr='" + pnr + '\''
                + ", trainId=" + trainId
                + ", passengerId=" + passengerId
                + ", seatNumber=" + seatNumber
                + ", status=" + status
                + ", bookedAt=" + bookedAt
                + '}';
    }
}
