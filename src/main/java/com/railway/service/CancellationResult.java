package com.railway.service;

import com.railway.model.Booking;

import java.util.Optional;

public record CancellationResult(
        Booking cancelledBooking,
        Optional<Booking> promotedBooking
) {
}
