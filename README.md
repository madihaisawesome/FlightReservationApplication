# Flight Reservation Application

ENSF 480 Term Project — Group 14

Java Swing desktop app for flight search, reservations, payment simulation, and admin flight management. Data is stored locally with SQLite.

## Team
- Youssef Ibrahim
- Jeeya Somaiya
- Madiha Khan
- Kaitlyn Dhamo

## Roles

| Role | Purpose |
|---|---|
| **Customer** | Search flights, book, pay, manage reservations, receive promotions |
| **Flight Agent** | Search flights, manage customer profiles and reservations |
| **System Administrator** | Add, update, and remove flights |

## Requirements
- Java 11 or newer
- SQLite JDBC driver: `lib/sqlite-jdbc-3.46.1.3.jar`

## How to run (working modules)

Full `MainGUI` login is not runnable yet (missing user/login classes and some Java 11 incompatibilities). Run the finished screens directly:

**Windows**
```bash
javac -cp "lib/sqlite-jdbc-3.46.1.3.jar" Flight.java Promotion.java DatabaseManager.java FlightController.java SearchFlightGUI.java AdminGUI.java

java -cp ".;lib/sqlite-jdbc-3.46.1.3.jar" SearchFlightGUI
java -cp ".;lib/sqlite-jdbc-3.46.1.3.jar" AdminGUI
```

**macOS / Linux** (use `:` in the classpath)
```bash
javac -cp "lib/sqlite-jdbc-3.46.1.3.jar" Flight.java Promotion.java DatabaseManager.java FlightController.java SearchFlightGUI.java AdminGUI.java

java -cp ".:lib/sqlite-jdbc-3.46.1.3.jar" SearchFlightGUI
java -cp ".:lib/sqlite-jdbc-3.46.1.3.jar" AdminGUI
```

| Screen | Who it’s for |
|---|---|
| `SearchFlightGUI` | Customer / Flight Agent — search and view flights |
| `AdminGUI` | System Administrator — add, update, remove flights |

On first run, SQLite creates `flight_reservation.db` with sample flights.

### AdminGUI buttons
- **Add Flight** — insert a new flight
- **Update Flight** — save edits for the selected row
- **Remove Flight** — delete the selected flight
- **Open for Booking** — set status so seats can be reserved
- **Refresh** — reload the table from the database (does not save form edits)
- **Filter by Airline** — show flights matching the airline field
- **Clear Form** — empty the input fields

### Intended full-app entry (when complete)
```bash
javac -cp "lib/sqlite-jdbc-3.46.1.3.jar" *.java
java -cp ".;lib/sqlite-jdbc-3.46.1.3.jar" MainGUI
```

## Architecture

- **Presentation** — Swing GUIs (`MainGUI`, `SearchFlightGUI`, `AdminGUI`, `BookingGUI`, `PaymentGUI`, …)
- **Business logic** — Controllers and entities (`FlightController`, `ReservationController`, `PaymentController`, …)
- **Data** — `DatabaseManager` (Singleton) + SQLite

### Design patterns
- **Singleton** — `DatabaseManager`
- **Strategy** — `PaymentStrategy` (`CreditCardPayment`, `DebitCardPayment`)
- **Factory / Observer** — in design; not fully implemented yet

## Project status

| Feature | Status |
|---|---|
| Search / view flights | Done |
| Flight management (add / update / remove) | Done |
| GUI role menu (`MainGUI`) | Started — not fully runnable |
| Booking management | In progress |
| Customer management | In progress |
| Payment simulation | In progress |
| Monthly promotion news | Stub |
| Database | Flights table done; other tables still needed |

## Design document
See the Group 14 design document for use cases, diagrams, and class details.
