package com.railway;

import com.railway.console.TrainMenu;
import com.railway.db.DatabaseConnection;
import com.railway.repository.TrainRepository;

import java.util.Scanner;

/**
 * Entry point for the Railway Reservation System console application.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  Railway Reservation System");
        System.out.println("====================================");

        if (args.length > 0 && "--check-db".equals(args[0])) {
            if (DatabaseConnection.testConnection()) {
                System.out.println("Database connection check passed.");
            } else {
                System.err.println("Database connection check failed.");
                System.exit(1);
            }
            return;
        }

        runConsoleMenu();
    }

    private static void runConsoleMenu() {
        TrainRepository trainRepository = new TrainRepository();
        try (Scanner scanner = new Scanner(System.in)) {
            TrainMenu trainMenu = new TrainMenu(scanner, trainRepository);

            while (true) {
                System.out.println();
                System.out.println("--- Main Menu ---");
                System.out.println("1. Train Management");
                System.out.println("2. Search Trains");
                System.out.println("3. Check Database Connection");
                System.out.println("0. Exit");
                System.out.print("Choose an option: ");

                if (!scanner.hasNextLine()) {
                    return;
                }
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> trainMenu.show();
                    case "2" -> trainMenu.searchTrains();
                    case "3" -> {
                        if (DatabaseConnection.testConnection()) {
                            System.out.println("Database connection check passed.");
                        } else {
                            System.err.println("Database connection check failed.");
                        }
                    }
                    case "0" -> {
                        System.out.println("Goodbye.");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Please enter 0-3.");
                }
            }
        }
    }
}