package com.railway.console;

import com.railway.model.Booking;
import com.railway.model.BookingDetails;
import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.repository.BookingRepository;
import com.railway.repository.TrainRepository;
import com.railway.service.BookingService;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class BookingMenu {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;
    private final TrainRepository trainRepository;
    private final BookingRepository bookingRepository;
    private final TrainMenu trainMenu;
    private final PassengerMenu passengerMenu;
    private final BookingService bookingService;

    public BookingMenu(Scanner scanner,
                       TrainRepository trainRepository,
                       BookingRepository bookingRepository,
                       TrainMenu trainMenu,
                       PassengerMenu passengerMenu,
                       BookingService bookingService) {
        this.scanner = scanner;
        this.trainRepository = trainRepository;
        this.bookingRepository = bookingRepository;
        this.trainMenu = trainMenu;
        this.passengerMenu = passengerMenu;
        this.bookingService = bookingService;
    }

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("--- Bookings & Reservations ---");
            System.out.println("1. Book Ticket");
            System.out.println("2. Find Booking by PNR");
            System.out.println("3. Passenger Booking History");
            System.out.println("0. Back to Main Menu");

            String choice = ConsoleInput.readLine(scanner, "Choose an option: ");
            if (choice == null) {
                return;
            }

            switch (choice) {
                case "1" -> bookTicket();
                case "2" -> lookupByPnr();
                case "3" -> viewPassengerHistory();
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid choice. Please enter 0-3.");
            }
        }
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

    private void lookupByPnr() {
        System.out.println("\n-- Find Booking by PNR --");
        String pnr = ConsoleInput.readRequiredString(scanner, "Enter PNR: ");
        if (pnr == null) {
            return;
        }

        try {
            Optional<BookingDetails> found = bookingRepository.findDetailsByPnr(pnr);
            if (found.isEmpty()) {
                System.out.println("No booking found for PNR: " + pnr);
                return;
            }
            printBookingDetails(found.get());
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not look up booking: " + e.getMessage());
        }
    }

    private void viewPassengerHistory() {
        System.out.println("\n-- Passenger Booking History --");
        System.out.println("1. Lookup by Passenger Email");
        System.out.println("2. Lookup by Passenger ID");
        System.out.println("0. Back");

        String choice = ConsoleInput.readLine(scanner, "Choose an option: ");
        if (choice == null || "0".equals(choice)) {
            return;
        }

        try {
            List<BookingDetails> history;
            switch (choice) {
                case "1" -> {
                    String email = ConsoleInput.readRequiredString(scanner, "Passenger Email: ");
                    if (email == null) {
                        return;
                    }
                    history = bookingRepository.findHistoryByPassengerEmail(email);
                }
                case "2" -> {
                    Long id = ConsoleInput.readPositiveLong(scanner, "Passenger ID: ");
                    if (id == null) {
                        return;
                    }
                    history = bookingRepository.findHistoryByPassengerId(id);
                }
                default -> {
                    System.out.println("Invalid choice.");
                    return;
                }
            }

            if (history.isEmpty()) {
                System.out.println("No bookings found for this passenger.");
                return;
            }

            System.out.printf("%-14s %-11s %-8s %-10s %-20s %-24s %-16s%n",
                    "PNR", "Status", "Seat", "Train No", "Train Name", "Route", "Booked At");
            System.out.println("-".repeat(108));
            for (BookingDetails item : history) {
                String seat = item.seatNumber() != null ? String.valueOf(item.seatNumber()) : "-";
                String route = item.sourceStation() + " -> " + item.destinationStation();
                String bookedAt = item.bookedAt() != null ? item.bookedAt().format(DATE_FORMAT) : "-";
                System.out.printf("%-14s %-11s %-8s %-10s %-20s %-24s %-16s%n",
                        item.pnr(),
                        item.status(),
                        seat,
                        item.trainNumber(),
                        item.trainName(),
                        route,
                        bookedAt);
            }
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not retrieve booking history: " + e.getMessage());
        }
    }

    public static void printBookingDetails(BookingDetails details) {
        System.out.println("PNR         : " + details.pnr());
        System.out.println("Status      : " + details.status());
        System.out.println("Seat        : " + (details.seatNumber() != null ? details.seatNumber() : "Waiting List / None"));
        System.out.println("Train       : " + details.trainNumber() + " - " + details.trainName());
        System.out.println("Route       : " + details.sourceStation() + " -> " + details.destinationStation());
        System.out.println("Fare        : " + details.fare());
        System.out.println("Passenger   : " + details.passengerName() + " (ID: " + details.passengerId() + ", " + details.passengerEmail() + ")");
        if (details.bookedAt() != null) {
            System.out.println("Booked At   : " + details.bookedAt().format(DATE_FORMAT));
        }
    }
}
