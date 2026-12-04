# Barbershop Booking System (Java)

![Build](https://github.com/maksymilian-lubieniecki/barbershop-booking-java/actions/workflows/build.yml/badge.svg)

An object-oriented Java rebuild of my [A-Level barbershop booking system](https://github.com/maksymilian-lubieniecki/barbershop-booking-system), which I first wrote in Python.

Staff sign in with their own role. Receptionists book and cancel appointments and manage clients, barbers see their own schedule and mark appointments as done, and the owner gets reports on money taken and how busy each barber is. Everything is stored in an SQLite database.

I rebuilt it to practise object-oriented design in Java. The original was one 1,600-line Python file, with the database code, the rules and the screens all mixed together. This version keeps them separate, and the booking rules are covered by automated tests.

## Features

- **Role-based access.** Owner, administrator, receptionist and barber accounts, each with its own permissions and menu
- **Secure logins.** Passwords are hashed with bcrypt. A wrong username and a wrong password give the same error, so the app doesn't reveal which usernames exist
- **Booking rules.** No double-booking a barber or a client, appointments have to fit inside opening hours, start times are on 15-minute slots and can't be in the past
- **Free-slot finder.** Lists every start time a barber still has free for the chosen treatment
- **Client records.** Add, edit and search clients by name, phone or email, with validation for UK phone numbers and email addresses
- **Reports.** Money taken per month, completed appointments per barber and cancellation rate
- **Demo data.** The first run fills a new database with sample staff, clients and three months of appointments

## Design

```
Main  ──►  ui (ConsoleApp)  ──►  service (BookingService, AuthService, ...)  ──►  repository interfaces
                                                                                       ▲
                                                                     sqlite implementations (JDBC)
```

| Package | What's in it |
|---|---|
| `model` | `Appointment`, `Client`, `Treatment`, `User`, `Role`, `OpeningHours`. Plain objects that check their own data, so an invalid client can never be created |
| `repository` | One interface per table, plus SQLite versions using JDBC and prepared statements |
| `service` | The business rules and permission checks. They don't know about SQL or the console |
| `ui` | A text-menu interface that only calls the services |

Some decisions I made:

- **Permissions live in the `Role` enum.** The code asks `user.can(Permission.VIEW_REPORTS)` instead of checking role names everywhere, so adding a role means changing one file.
- **Services depend on interfaces, not on SQLite.** The unit tests use simple in-memory repositories, so they run in milliseconds without a database.
- **Money is stored in pence as whole numbers.** Doubles can't store amounts like £0.10 exactly.
- **The price is copied onto each appointment when it's booked.** Changing a treatment's price later doesn't change past reports.
- **The clock is passed in.** `BookingService` takes a `java.time.Clock`, so tests can fix "now" to a set date and give the same result every day.

## Running it

You need Java 21 or newer and Maven.

```bash
mvn package
java -jar target/barbershop-booking.jar
```

This creates `barbershop.db` the first time it runs. To use a different file, pass its path: `java -jar target/barbershop-booking.jar my-shop.db`.

### Demo logins

| Username | Password | Role |
|---|---|---|
| `owner` | `owner123` | Owner: everything, including reports |
| `admin` | `admin123` | Administrator: appointments, clients and staff |
| `reception` | `reception123` | Receptionist: appointments and clients |
| `jack` / `sam` | `barber123` | Barber: own schedule only |

## Tests

```bash
mvn test
```

There are 40 JUnit 5 tests covering the booking rules (double-booking, opening hours, back-to-back appointments, permissions), login and password hashing, the reports, and the SQL against an in-memory SQLite database. GitHub Actions runs them on every push.

## What I'd add next

- A graphical interface (JavaFX or Swing) that uses the same services
- Editing an appointment's time, not just cancelling it
- Email reminders the day before an appointment, like the verification emails in the Python version

## Tech

Java 21 · Maven · SQLite (JDBC) · jBCrypt · JUnit 5 · GitHub Actions
