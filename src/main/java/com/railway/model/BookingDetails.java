package com.railway.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingDetails(
        long bookingId,
        String pnr,
        BookingStatus status,
        Integer seatNumber,
        Integer waitlistPosition,
        LocalDateTime bookedAt,
        LocalDateTime cancelledAt,
        String trainNumber,
        String trainName,
        String sourceStation,
        String destinationStation,
        BigDecimal fare,
        long passengerId,
        String passengerName,
        String passengerEmail
) {
}
