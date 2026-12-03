package com.railway.console;

import com.railway.model.Booking;
import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.repository.TrainRepository;
import com.railway.service.BookingService;

import java.sql.SQLException;
import java.util.Optional;
import java.util.Scanner;

public class BookingMenu {

    private final Scanner scanner;
    private final TrainRepository trainRepository;
    private final TrainMenu trainMenu;
    private final PassengerMenu passengerMenu;
    private final BookingService bookingService;

    public BookingMenu(Scanner scanner,
                       TrainRepository trainRepository,
                       TrainMenu trainMenu,
                       PassengerMenu passengerMenu,
                       BookingService bookingService) {
        this.scanner = scanner;
        this.trainRepository = trainRepository;
        this.trainMenu = trainMenu;
        this.passengerMenu = passengerMenu;
        this.bookingService = bookingService;
    }

    public void bookTicket() {
        System.out.println("\n-- Book Ticket --");
        Optional<Passenger> selectedPassenger = passengerMenu.lookupPassengerForBooking();
        if (selectedPassenger.isEmpty()) {
            return;
        }
        Passenger passenger = selectedPassenger.get();
        System.out.print("Selected passenger: ");
        PassengerMenu.printPassengerDetails(passenger);

        String searchChoice = ConsoleInput.readLine(scanner, "Search trains by route first? [y/N]: ");
        if (searchChoice == null) {
            return;
        }
        if (searchChoice.equalsIgnoreCase("y") || searchChoice.equalsIgnoreCase("yes")) {
            trainMenu.searchTrains();
        }

        String trainNumber = ConsoleInput.readRequiredString(scanner, "Enter Train Number to book: ");
        if (trainNumber == null) {
            return;
        }

        try {
            Optional<Train> foundTrain = trainRepository.findByTrainNumber(trainNumber);
            if (foundTrain.isEmpty()) {
                System.out.println("Train not found: " + trainNumber);
                return;
            }

            Train train = foundTrain.get();
            System.out.println("Selected train: " + train.getTrainNumber() + " - " + train.getTrainName()
                    + " (" + train.getSourceStation() + " -> " + train.getDestinationStation()
                    + "), Available: " + train.getAvailableSeats() + "/" + train.getTotalSeats()
                    + ", Fare: " + train.getFare());

            String confirm = ConsoleInput.readLine(scanner, "Confirm booking? [y/N]: ");
            if (confirm == null || (!confirm.equalsIgnoreCase("y") && !confirm.equalsIgnoreCase("yes"))) {
                System.out.println("Booking cancelled.");
                return;
            }

            Booking booking = bookingService.bookTicket(passenger.getId(), train.getTrainNumber());
            System.out.println("Booking created successfully!");
            System.out.println("PNR: " + booking.getPnr()
                    + " | Status: " + booking.getStatus()
                    + " | Seat: " + (booking.getSeatNumber() != null ? booking.getSeatNumber() : "Waiting List"));
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not complete booking: " + e.getMessage());
        }
    }
}
