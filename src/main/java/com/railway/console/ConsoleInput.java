package com.railway.console;

import java.math.BigDecimal;
import java.util.Scanner;

public final class ConsoleInput {

    private ConsoleInput() {
    }

    public static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    public static String readRequiredString(Scanner scanner, String prompt) {
        while (true) {
            String input = readLine(scanner, prompt);
            if (input == null) {
                return null;
            }
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Value must not be empty.");
        }
    }

    public static String readStringWithDefault(Scanner scanner, String label, String currentValue) {
        String input = readLine(scanner, label + " [" + currentValue + "]: ");
        if (input == null) {
            return null;
        }
        return input.isEmpty() ? currentValue : input;
    }

    public static Integer readInt(Scanner scanner, String prompt, Integer defaultValue, int min, int max) {
        while (true) {
            String input = readLine(scanner, prompt);
            if (input == null) {
                return null;
            }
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

    public static Long readPositiveLong(Scanner scanner, String prompt) {
        while (true) {
            String input = readLine(scanner, prompt);
            if (input == null) {
                return null;
            }
            try {
                long value = Long.parseLong(input);
                if (value > 0) {
                    return value;
                }
                System.out.println("Please enter a positive number.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid ID number. Please try again.");
            }
        }
    }

    public static BigDecimal readDecimal(Scanner scanner, String prompt, BigDecimal defaultValue) {
        while (true) {
            String input = readLine(scanner, prompt);
            if (input == null) {
                return null;
            }
            if (input.isEmpty() && defaultValue != null) {
                return defaultValue;
            }
            try {
                BigDecimal value = new BigDecimal(input);
                if (value.compareTo(BigDecimal.ZERO) >= 0) {
                    return value;
                }
                System.out.println("Value must be 0 or greater.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Please try again.");
            }
        }
    }
}
