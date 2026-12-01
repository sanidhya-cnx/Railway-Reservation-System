package com.railway;

import com.railway.db.DatabaseConnection;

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

        System.out.println("Railway Reservation System is ready.");
    }
}