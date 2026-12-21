# Barbershop Booking System (Java)

![Build](https://github.com/maksymilian-lubieniecki/barbershop-booking-java/actions/workflows/build.yml/badge.svg)

A Java rebuild of my [A-Level barbershop app](https://github.com/maksymilian-lubieniecki/barbershop-booking-system), which was one 1,600-line Python file. This version splits the database, rules and menus into separate classes, and runs in the terminal instead of a window.

## Features

- **Role-based logins** for owner, administrator, receptionist and barber, each with its own menu
- **Secure passwords** hashed with bcrypt
- **Booking rules** to stop double bookings, past dates and appointments outside opening hours
- **Free slots** listed for the chosen barber, treatment and day
- **Client records** you can add and search
- **Reports** on money made per month, appointments per barber and cancellations
- **Text files** for the opening hours, treatments, staff and clients

## Tech stack

Java 21 · Maven · SQLite · bcrypt · JUnit 5 · GitHub Actions

## Running it

You need Java 21 and Maven. Run it from the project folder so it can find the `data` folder.

```bash
mvn package
java -jar target/barbershop-booking.jar
```

The first run creates `barbershop.db` with made-up demo data. You can sign in with these accounts:

| Username | Password | View |
|----------|----------|------|
| owner | owner123 | Owner |
| admin | admin123 | Administrator |
| reception | reception123 | Receptionist |
| jack | barber123 | Barber |
| sam | barber123 | Barber |

## Text files

| File | What it sets | When it's read |
|------|--------------|----------------|
| `data/opening_hours.txt` | Days and times the shop is open | Every time the app starts |
| `data/treatments.txt` | Treatments, how long they take and prices | When the database is created |
| `data/staff.txt` | Demo staff accounts | When the database is created |
| `data/clients.txt` | Demo clients | When the database is created |

To start again with new treatments, staff or clients, delete `barbershop.db` and run the app.

## Tests

`mvn test` runs 40 tests on the booking rules, logins, reports and database. GitHub Actions also runs them on every push.

## Folders

- `model` - clients, appointments, treatments, staff
- `repository` - saving to and reading from SQLite
- `service` - booking rules, logins and reports
- `ui` - the text menus
