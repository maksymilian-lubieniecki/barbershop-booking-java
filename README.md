# Barbershop Booking System (Java)

![Build](https://github.com/maksymilian-lubieniecki/barbershop-booking-java/actions/workflows/build.yml/badge.svg)

A Java rebuild of my [A-Level barbershop app](https://github.com/maksymilian-lubieniecki/barbershop-booking-system), which was one 1,600-line Python file. It has the same roles, treatments, prices and records, but the database, rules and menus are split into separate classes. It runs in the terminal instead of a window.

## Features

- **Role-based logins** for owner, administrator, receptionist and barber, each with its own menu
- **Secure passwords** hashed with bcrypt, which an owner or administrator can reset
- **Customer bookings** without an account, confirmed with a 6-digit code (shown in the terminal, like the Python version's demo mode)
- **Booking rules** to stop double bookings, past dates and appointments outside opening hours
- **Client records** you can add, edit, delete and search
- **Employees and payslips**, with total pay worked out from the wage and hours
- **Monthly report** of appointments, new clients, new employees and money made, plus the most popular treatments
- **Text files** for the opening hours, treatments, staff and clients

## Tech stack

Java 21 · Maven · SQLite · bcrypt · JUnit 5 · GitHub Actions

## Running it

You need Java 21 and Maven. Run it from the project folder so it can find the `data` folder.

```bash
mvn package
java -jar target/barbershop-booking.jar
```

The first run creates `BarberClub.db` with made-up demo data. You can sign in with these accounts:

| Username | Password | View |
|----------|----------|------|
| owner | owner123 | Owner |
| admin | admin123 | Administrator |
| reception | reception123 | Receptionist |
| nate, jack or peter | barber123 | Barber |

## Text files

| File | What it sets | When it's read |
|------|--------------|----------------|
| `data/opening_hours.txt` | Days and times the shop is open | Every time the app starts |
| `data/treatments.txt` | Treatments, how long they take and prices | When the database is created |
| `data/staff.txt` | Demo staff accounts, contact details and pay | When the database is created |
| `data/clients.txt` | Demo clients | When the database is created |

To start again with new treatments, staff or clients, delete `BarberClub.db` and run the app.

## Tests

`mvn test` runs 54 tests on the booking rules, logins, staff, reports and database. GitHub Actions also runs them on every push.

## What changed from the Python version

| Python | Java |
|--------|------|
| Up to 3 bookings in a time slot | Each appointment has a barber, who can't be double booked |
| Anyone can register a staff account | Only an owner or administrator can add staff |
| Treatments have a price | Treatments have a price and a length, so a booking can't run past closing time |
| `Page` class with one form for every table | A service class for each part, with its own checks |
| Matplotlib charts | Bars drawn in the terminal |

## Folders

- `model` - clients, appointments, treatments, users and employees
- `repository` - saving to and reading from SQLite
- `service` - booking rules, logins, payslips and reports
- `ui` - the text menus
