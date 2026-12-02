package com.railway.console;

import com.railway.model.Train;
import com.railway.repository.TrainRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Interactive console menu for managing trains (add, list, update, remove).
 */
public class TrainMenu {

    private final Scanner scanner;
    private final TrainRepository trainRepository;

    public TrainMenu(Scanner scanner, TrainRepository trainRepository) {
        this.scanner = scanner;
        this.trainRepository = trainRepository;
    }

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("--- Train Management ---");
            System.out.println("1. Add Train");
            System.out.println("2. List All Trains");
            System.out.println("3. Update Train");
            System.out.println("4. Remove Train");
            System.out.println("0. Back to Main Menu");
            System.out.print("Choose an option: ");

            if (!scanner.hasNextLine()) {
                return;
            }
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> addTrain();
                case "2" -> listTrains();
                case "3" -> updateTrain();
                case "4" -> removeTrain();
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid choice. Please enter 0-4.");
            }
        }
    }

    private void addTrain() {
        System.out.println("\n-- Add New Train --");
        String trainNumber = readRequiredString("Train Number (e.g. 12951): ");
        if (trainNumber == null) {
            return;
        }
        String trainName = readRequiredString("Train Name: ");
        if (trainName == null) {
            return;
        }
        String source = readRequiredString("Source Station: ");
        if (source == null) {
            return;
        }
        String destination = readRequiredString("Destination Station: ");
        if (destination == null) {
            return;
        }
        Integer totalSeats = readInt("Total Seats: ", null, 1, Integer.MAX_VALUE);
        if (totalSeats == null) {
            return;
        }
        BigDecimal fare = readDecimal("Fare: ", null);
        if (fare == null) {
            return;
        }

        Train train = new Train(trainNumber, trainName, source, destination, totalSeats, totalSeats, fare);
        try {
            Train saved = trainRepository.addTrain(train);
            System.out.println("Train added successfully (ID: " + saved.getId()
                    + ", Number: " + saved.getTrainNumber() + ").");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("A train with number '" + trainNumber + "' already exists.");
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not add train: " + e.getMessage());
        }
    }

    private void listTrains() {
        System.out.println("\n-- Registered Trains --");
        try {
            List<Train> trains = trainRepository.listAllTrains();
            if (trains.isEmpty()) {
                System.out.println("No trains found.");
                return;
            }

            printTrainsTable(trains);
        } catch (IllegalStateException | SQLException e) {
            System.err.println("Could not list trains: " + e.getMessage());
        }
    }

    /**
     * Prompts for source and destination stations and displays matching trains with seat availability.
     */
    public void searchTrains() {
        System.out.println("\n-- Search Trains by Route --");
        String source = readRequiredString("Source Station: ");
        if (source == null) {
            return;
        }
        String destination = readRequiredString("Destination Station: ");
        if (destination == null) {
            return;
        }
        if (source.equalsIgnoreCase(destination)) {
            System.out.println("Invalid input: source and destination stations must be different.");
            return;
        }

        try {
            List<Train> matches = trainRepository.searchByRoute(source, destination);
            if (matches.isEmpty()) {
                System.out.println("No trains found from '" + source + "' to '" + destination + "'.");
                return;
            }

            System.out.println("\nMatching trains (" + matches.size() + "):");
            printTrainsTable(matches);
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not search trains: " + e.getMessage());
        }
    }

    public static void printTrainsTable(List<Train> trains) {
        System.out.printf("%-12s %-24s %-18s %-18s %-16s %-10s%n",
                "Number", "Name", "Source", "Destination", "Available Seats", "Fare");
        System.out.println("-".repeat(102));
        for (Train train : trains) {
            String seats = train.getAvailableSeats() == 0
                    ? "FULL (0/" + train.getTotalSeats() + ")"
                    : train.getAvailableSeats() + "/" + train.getTotalSeats();
            System.out.printf("%-12s %-24s %-18s %-18s %-16s %-10s%n",
                    train.getTrainNumber(),
                    train.getTrainName(),
                    train.getSourceStation(),
                    train.getDestinationStation(),
                    seats,
                    train.getFare());
        }
    }

    private void updateTrain() {
        System.out.println("\n-- Update Train --");
        String trainNumber = readRequiredString("Enter Train Number to update: ");
        if (trainNumber == null) {
            return;
        }

        try {
            Optional<Train> found = trainRepository.findByTrainNumber(trainNumber);
            if (found.isEmpty()) {
                System.out.println("Train not found: " + trainNumber);
                return;
            }

            Train train = found.get();
            System.out.println("Press Enter to keep the current value shown in brackets.");

            String name = readStringWithDefault("Train Name", train.getTrainName());
            if (name == null) {
                return;
            }
            String source = readStringWithDefault("Source Station", train.getSourceStation());
            if (source == null) {
                return;
            }
            String destination = readStringWithDefault("Destination Station", train.getDestinationStation());
            if (destination == null) {
                return;
            }
            Integer totalSeats = readInt("Total Seats [" + train.getTotalSeats() + "]: ",
                    train.getTotalSeats(), 1, Integer.MAX_VALUE);
            if (totalSeats == null) {
                return;
            }
            int defaultAvailable = Math.min(train.getAvailableSeats(), totalSeats);
            Integer availableSeats = readInt("Available Seats [" + defaultAvailable + "]: ",
                    defaultAvailable, 0, totalSeats);
            if (availableSeats == null) {
                return;
            }
            BigDecimal fare = readDecimal("Fare [" + train.getFare() + "]: ", train.getFare());
            if (fare == null) {
                return;
            }

            train.setTrainName(name);
            train.setSourceStation(source);
            train.setDestinationStation(destination);
            train.setTotalSeats(totalSeats);
            train.setAvailableSeats(availableSeats);
            train.setFare(fare);

            if (trainRepository.updateTrain(train)) {
                System.out.println("Train '" + train.getTrainNumber() + "' updated successfully.");
            } else {
                System.out.println("Train was not updated (record no longer exists).");
            }
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not update train: " + e.getMessage());
        }
    }

    private void removeTrain() {
        System.out.println("\n-- Remove Train --");
        String trainNumber = readRequiredString("Enter Train Number to remove: ");
        if (trainNumber == null) {
            return;
        }

        try {
            Optional<Train> found = trainRepository.findByTrainNumber(trainNumber);
            if (found.isEmpty()) {
                System.out.println("Train not found: " + trainNumber);
                return;
            }

            Train train = found.get();
            System.out.print("Confirm removal of " + train.getTrainNumber()
                    + " (" + train.getTrainName() + ")? [y/N]: ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String confirm = scanner.nextLine().trim();
            if (!confirm.equalsIgnoreCase("y") && !confirm.equalsIgnoreCase("yes")) {
                System.out.println("Removal cancelled.");
                return;
            }

            if (trainRepository.removeTrainByNumber(train.getTrainNumber())) {
                System.out.println("Train '" + train.getTrainNumber() + "' removed.");
            } else {
                System.out.println("Train not found: " + train.getTrainNumber());
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("Cannot remove train '" + trainNumber
                    + "' because existing bookings reference it.");
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not remove train: " + e.getMessage());
        }
    }

    private String readRequiredString(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Value must not be empty.");
        }
    }

    private String readStringWithDefault(String label, String currentValue) {
        System.out.print(label + " [" + currentValue + "]: ");
        if (!scanner.hasNextLine()) {
            return null;
        }
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? currentValue : input;
    }

    private Integer readInt(String prompt, Integer defaultValue, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (input.isEmpty() && defaultValue != null) {
                return defaultValue;
            }
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Invalid whole number. Please try again.");
            }
        }
    }

    private BigDecimal readDecimal(String prompt, BigDecimal defaultValue) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (input.isEmpty() && defaultValue != null) {
                return defaultValue;
            }
            try {
                BigDecimal value = new BigDecimal(input);
                if (value.compareTo(BigDecimal.ZERO) >= 0) {
                    return value;
                }
                System.out.println("Fare must be 0 or greater.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Please try again.");
            }
        }
    }
}
