package com.railway.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Booking {
    private Long id;
    private String pnr;
    private long trainId;
    private long passengerId;
    private Integer seatNumber;
    private Integer waitlistPosition;
    private BookingStatus status;
    private LocalDateTime bookedAt;
    private LocalDateTime cancelledAt;

    public Booking() {
    }

    public Booking(String pnr, long trainId, long passengerId, Integer seatNumber, BookingStatus status) {
        this.pnr = pnr;
        this.trainId = trainId;
        this.passengerId = passengerId;
        this.seatNumber = seatNumber;
        this.status = status;
    }

    public Booking(String pnr, long trainId, long passengerId, Integer seatNumber,
                   Integer waitlistPosition, BookingStatus status) {
        this(pnr, trainId, passengerId, seatNumber, status);
        this.waitlistPosition = waitlistPosition;
    }

    public Booking(Long id, String pnr, long trainId, long passengerId,
                   Integer seatNumber, Integer waitlistPosition, BookingStatus status,
                   LocalDateTime bookedAt, LocalDateTime cancelledAt) {
        this(pnr, trainId, passengerId, seatNumber, waitlistPosition, status);
        this.id = id;
        this.bookedAt = bookedAt;
        this.cancelledAt = cancelledAt;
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

    public Integer getWaitlistPosition() {
        return waitlistPosition;
    }

    public void setWaitlistPosition(Integer waitlistPosition) {
        this.waitlistPosition = waitlistPosition;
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

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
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
                + ", waitlistPosition=" + waitlistPosition
                + ", status=" + status
                + ", bookedAt=" + bookedAt
                + ", cancelledAt=" + cancelledAt
                + '}';
    }
}
