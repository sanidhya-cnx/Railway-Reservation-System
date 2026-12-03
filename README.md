# Railway Reservation System

A console-based Java and MySQL railway reservation platform built with Maven and pure JDBC. The application models train inventory, passenger registration, route search, transactional ticket booking with unique PNR generation, FIFO waiting-list management, seat promotion on cancellation, and row-level concurrency control.

---

## Key Features

- **Train Management:** Add, list, update, and remove train schedules with route, seat capacity, and fare validation.
- **Route Search:** Case-insensitive search by source and destination stations displaying real-time seat availability (`available/total` or `FULL`).
- **Passenger Management:** Register passengers with field, age, email, and phone validation, and look up passengers by ID or email.
- **Transactional Ticket Booking:** Atomically allocates the lowest open seat number, decrements `available_seats`, generates a unique `PNR-XXXXXXXX` code, and records the reservation in a single database transaction.
- **Booking Lookup & History:** Retrieve reservation details by PNR and inspect chronological booking history by passenger ID or email.
- **Cancellation & Waiting List Promotion:** Automatically places bookings on a FIFO waiting list when a train is full, and promotes the earliest waiting passenger directly into the freed seat when a confirmed booking is cancelled (or returns the seat to inventory if no one is waiting).
- **Concurrency Safety:** Serializes booking and cancellation operations per train using `READ COMMITTED` transactions, `SELECT ... FOR UPDATE` row-level locks acquired in a consistent `trains` → `bookings` order (preventing deadlocks), database-level `UNIQUE (train_id, seat_number)` constraints, and bounded retries on transient rollback errors.

---

## Architecture & Project Structure

```text
├── pom.xml
└── src/main/
    ├── java/com/railway/
    │   ├── Main.java                         # Application entry point, --check-db flag, and main menu
    │   ├── console/
    │   │   ├── ConsoleInput.java             # Shared input parsing and validation helpers
    │   │   ├── TrainMenu.java                # Train CRUD and route search console UI
    │   │   ├── PassengerMenu.java            # Passenger registration and lookup console UI
    │   │   └── BookingMenu.java              # Ticket booking, PNR lookup, history, and cancellation UI
    │   ├── db/
    │   │   └── DatabaseConnection.java       # Environment-driven JDBC connection and health check
    │   ├── model/
    │   │   ├── Train.java
    │   │   ├── Passenger.java
    │   │   ├── Booking.java
    │   │   ├── BookingStatus.java            # CONFIRMED, WAITING, CANCELLED
    │   │   └── BookingDetails.java           # Joined booking, train, and passenger view record
    │   ├── repository/
    │   │   ├── TrainRepository.java          # Train JDBC CRUD and route queries
    │   │   ├── PassengerRepository.java      # Passenger JDBC persistence and lookups
    │   │   └── BookingRepository.java        # Booking queries, seat selection, and waitlist helpers
    │   └── service/
    │       ├── BookingService.java           # Transactional booking, cancellation, and row locking
    │       ├── CancellationResult.java       # Cancellation outcome including optional promoted booking
    │       └── PnrGenerator.java             # SecureRandom PNR-XXXXXXXX generator
    └── resources/db/
        ├── create_database.sql               # Creates railway_reservation database (utf8mb4)
        └── schema.sql                        # Defines trains, passengers, and bookings tables
```

---

## Database Design

1. **`trains`**: Stores `train_number` (unique), `train_name`, `source_station`, `destination_station`, `total_seats`, `available_seats`, `fare`, and route index `(source_station, destination_station)` with `CHECK` constraints ensuring `0 <= available_seats <= total_seats`.
2. **`passengers`**: Stores `full_name`, `age` (`1..150`), `gender`, `email` (unique), and `phone`.
3. **`bookings`**: Stores `pnr` (`VARCHAR(16)` unique), `train_id`, `passenger_id`, `seat_number` (1-based `INT` when `CONFIRMED`, `NULL` when `WAITING` or `CANCELLED`), `waitlist_position`, `status` (`ENUM('CONFIRMED', 'WAITING', 'CANCELLED')`), `booked_at`, and `cancelled_at`, guarded by `UNIQUE (train_id, seat_number)`.

---

## Prerequisites

- **Java:** JDK 24
- **Build Tool:** Apache Maven 3.9+
- **Database:** MySQL Server 8.0+ / 9.x

---

## Database Setup

1. Create the database:
   ```sh
   mysql -u root -p < src/main/resources/db/create_database.sql
   ```
2. Apply the schema:
   ```sh
   mysql -u root -p < src/main/resources/db/schema.sql
   ```

---

## Configuration

Database credentials are never hardcoded. Set the following environment variables before running the application:

```sh
export DB_URL="jdbc:mysql://localhost:3306/railway_reservation"
export DB_USER="your_mysql_user"
export DB_PASSWORD="your_mysql_password"
```

---

## Build & Run

1. Package the application and copy runtime dependencies into `target/lib/`:
   ```sh
   mvn clean package
   ```
2. Verify the MySQL connection:
   ```sh
   java -jar target/railway-reservation-system-1.0-SNAPSHOT.jar --check-db
   ```
3. Launch the interactive console application:
   ```sh
   java -jar target/railway-reservation-system-1.0-SNAPSHOT.jar
   ```
