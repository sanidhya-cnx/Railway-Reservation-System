package com.railway.console;

import com.railway.model.Passenger;
import com.railway.repository.PassengerRepository;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class PassengerMenu {

    private final Scanner scanner;
    private final PassengerRepository passengerRepository;

    public PassengerMenu(Scanner scanner, PassengerRepository passengerRepository) {
        this.scanner = scanner;
        this.passengerRepository = passengerRepository;
    }

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("--- Passenger Management ---");
            System.out.println("1. Register Passenger");
            System.out.println("2. Find Passenger by Email");
            System.out.println("3. Find Passenger by ID");
            System.out.println("4. List All Passengers");
            System.out.println("0. Back to Main Menu");

            String choice = ConsoleInput.readLine(scanner, "Choose an option: ");
            if (choice == null) {
                return;
            }

            switch (choice) {
                case "1" -> registerPassenger();
                case "2" -> findByEmail();
                case "3" -> findById();
                case "4" -> listAllPassengers();
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid choice. Please enter 0-4.");
            }
        }
    }

    public Optional<Passenger> lookupPassengerForBooking() {
        System.out.println("\n-- Select Passenger --");
        System.out.println("1. Lookup by Email");
        System.out.println("2. Lookup by Passenger ID");
        System.out.println("3. Register New Passenger");
        System.out.println("0. Cancel");

        String choice = ConsoleInput.readLine(scanner, "Choose an option: ");
        if (choice == null || "0".equals(choice)) {
            return Optional.empty();
        }

        return switch (choice) {
            case "1" -> queryByEmail();
            case "2" -> queryById();
            case "3" -> registerAndReturn();
            default -> {
                System.out.println("Invalid choice.");
                yield Optional.empty();
            }
        };
    }

    private void registerPassenger() {
        registerAndReturn();
    }

    private Optional<Passenger> registerAndReturn() {
        System.out.println("\n-- Register Passenger --");
        String fullName = ConsoleInput.readRequiredString(scanner, "Full Name: ");
        if (fullName == null) {
            return Optional.empty();
        }
        Integer age = ConsoleInput.readInt(scanner, "Age (1-150): ", null, 1, 150);
        if (age == null) {
            return Optional.empty();
        }
        String gender = ConsoleInput.readRequiredString(scanner, "Gender: ");
        if (gender == null) {
            return Optional.empty();
        }
        String email = ConsoleInput.readRequiredString(scanner, "Email: ");
        if (email == null) {
            return Optional.empty();
        }
        String phone = ConsoleInput.readRequiredString(scanner, "Phone: ");
        if (phone == null) {
            return Optional.empty();
        }

        Passenger passenger = new Passenger(fullName, age, gender, email, phone);
        try {
            Passenger saved = passengerRepository.registerPassenger(passenger);
            System.out.println("Passenger registered successfully (ID: " + saved.getId()
                    + ", Email: " + saved.getEmail() + ").");
            return Optional.of(saved);
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("A passenger with email '" + email + "' is already registered.");
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not register passenger: " + e.getMessage());
        }
        return Optional.empty();
    }

    private void findByEmail() {
        System.out.println("\n-- Find Passenger by Email --");
        queryByEmail().ifPresent(PassengerMenu::printPassengerDetails);
    }

    private void findById() {
        System.out.println("\n-- Find Passenger by ID --");
        queryById().ifPresent(PassengerMenu::printPassengerDetails);
    }

    private Optional<Passenger> queryByEmail() {
        String email = ConsoleInput.readRequiredString(scanner, "Email: ");
        if (email == null) {
            return Optional.empty();
        }
        try {
            Optional<Passenger> found = passengerRepository.findByEmail(email);
            if (found.isEmpty()) {
                System.out.println("No passenger found with email: " + email);
            }
            return found;
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not find passenger: " + e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Passenger> queryById() {
        Long id = ConsoleInput.readPositiveLong(scanner, "Passenger ID: ");
        if (id == null) {
            return Optional.empty();
        }
        try {
            Optional<Passenger> found = passengerRepository.findById(id);
            if (found.isEmpty()) {
                System.out.println("No passenger found with ID: " + id);
            }
            return found;
        } catch (IllegalArgumentException | IllegalStateException | SQLException e) {
            System.err.println("Could not find passenger: " + e.getMessage());
            return Optional.empty();
        }
    }

    private void listAllPassengers() {
        System.out.println("\n-- Registered Passengers --");
        try {
            List<Passenger> passengers = passengerRepository.listAllPassengers();
            if (passengers.isEmpty()) {
                System.out.println("No passengers found.");
                return;
            }
            System.out.printf("%-6s %-24s %-5s %-10s %-28s %-15s%n",
                    "ID", "Name", "Age", "Gender", "Email", "Phone");
            System.out.println("-".repeat(92));
            for (Passenger passenger : passengers) {
                System.out.printf("%-6d %-24s %-5d %-10s %-28s %-15s%n",
                        passenger.getId(),
                        passenger.getFullName(),
                        passenger.getAge(),
                        passenger.getGender(),
                        passenger.getEmail(),
                        passenger.getPhone());
            }
        } catch (IllegalStateException | SQLException e) {
            System.err.println("Could not list passengers: " + e.getMessage());
        }
    }

    public static void printPassengerDetails(Passenger passenger) {
        System.out.println("ID: " + passenger.getId()
                + " | Name: " + passenger.getFullName()
                + " | Age: " + passenger.getAge()
                + " | Gender: " + passenger.getGender()
                + " | Email: " + passenger.getEmail()
                + " | Phone: " + passenger.getPhone());
    }
}
