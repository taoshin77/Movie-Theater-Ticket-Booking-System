# Movie Theater Ticket Booking System

A Java OOP desktop application for managing movies, customers, and movie
ticket bookings. The graphical user interface is built with Java Swing.

## Features

- Add, view, update, and delete movie records.
- Manage customer records.
- Create and manage ticket bookings.
- Display records using `JTable`.
- Navigate between application sections using the menu.
- Save and load records using Java object serialization.
- Store movie, customer, and ticket records in separate data files.

## Main Classes

| Class / Type | Purpose |
|---|---|
| `MovieTheaterApp` | Starts the application and builds the main GUI. |
| `Movie` | Represents movie information. |
| `Customer` | Represents customer information. |
| `Ticket` | Represents a booking and links a customer with a movie. |
| `BookingDate` | Represents the booking date. |
| `MovieGenre` | Enum containing movie genre values. |

## Data Files

The application uses object serialization to store records in these files:

- `movies.dat` – movie records
- `customers.dat` – customer records
- `tickets.dat` – ticket records

These files are created by the application when data is saved. They may not
exist in the repository before the application has been run and records saved.

## Requirements

- Java Development Kit (JDK)
- Visual Studio Code or another Java IDE

## How to Run

1. Install a JDK and make sure `java` and `javac` are available in the
   terminal.
2. Download or clone this repository.
3. Open the project folder in a terminal.
4. Compile the Java source file:

   ```bash
   javac MovieTheaterApp.java
   ```

5. Run the application:

   ```bash
   java MovieTheaterApp
   ```

## Project Files

- `MovieTheaterApp.java` – Java source code
- `Code_Explanation_English.txt` – explanation of the main code components
- `Movie_Theater_Ticket_Booking_Project_Report_Final.pdf` – project report
- `README.md` – project overview and running instructions

## Author

Taoshin Rahman

## Project

Java Object-Oriented Programming (OOP) Project
