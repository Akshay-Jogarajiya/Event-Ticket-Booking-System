# Event Ticket Booking System

Marquee is a ticket house for live nights. Guests register, browse upcoming events, search the full bill, and book or cancel seats. Admins publish nights, edit them, delete them, and open more seats.

The backend is a Java Spring Boot API. The frontend is a React single-page app. MySQL stores the data. All event times are UTC, and a booking keeps the ticket price from the moment it was made.

## Features

### Accounts

- Register with full name, email, and a password of 8 to 72 characters. The account is a `USER`.
- Email is trimmed and stored in lowercase. A duplicate email is rejected.
- Log in with email and password. A wrong email and a wrong password return the same error.
- The API returns a Bearer JWT. Send it as `Authorization: Bearer <token>`. Tokens last 24 hours by default.
- Roles are `USER` and `ADMIN`. A token’s role claim cannot promote a user; the role is read from the database.

### Events

- Admins create, update, and delete events, and add seats.
- An event has a unique code (letters, digits, `_`, and `-`), name, venue, category, date and time, ticket price, and seats.
- Categories are `CONCERT`, `CONFERENCE`, `SPORTS`, and `THEATRE`.
- Codes are unique ignoring case. The stored code keeps the case you typed.
- Upcoming events are those whose start time is strictly after the current UTC time, soonest first.
- Search can filter by name, venue, category, date range, and price range. Ranges are inclusive. Blank name and venue are ignored. Search includes past events. A reversed date or price range is rejected.
- An event that already has bookings cannot be deleted.
- Adding seats increases the open count. The count cannot overflow.

### Bookings

- Any signed-in user can book a future event that still has seats.
- The ticket count must be a whole number of at least 1 and cannot exceed the seats left. A rejected request does not change the seats.
- An event that has already started, including one starting at the current UTC minute, cannot be booked.
- The booking stores the user, event, ticket count, total price, time, and status. Total price is the ticket price at booking time multiplied by the number of tickets. A later price change does not rewrite it.
- Seats are reserved in the same transaction as the booking.
- `My bookings` returns only the signed-in user’s bookings, newest first.
- Only the owner can cancel, and only before the event starts. Cancel marks the booking `CANCELLED`, records the time, and returns the seats. A second cancel is rejected. An admin cannot cancel someone else’s booking.

### Website

The UI is the Marquee house site.

| Screen | Who | What it does |
| --- | --- | --- |
| Enter | Public | Register or sign in |
| House list | Signed in | Upcoming nights, search, and a Book button |
| My bookings | Signed in | That user’s tickets, with Cancel while the night is still ahead |
| House desk | Admin | Add, edit, and delete nights, and open more seats |

Book stays disabled when the night is sold out or has already started. Prices on screen are shown in rupees. The API itself stores a plain decimal amount.

## Stack

- Java 21, Spring Boot 3.4.5, Spring Security, Spring Data JPA, Bean Validation, Flyway, Lombok
- MySQL 8.4
- JWT (jjwt)
- React 19, React Router, Vite, Tailwind CSS 4
- Tests: JUnit, MockMvc, H2 (tests only; the running app uses MySQL)

## Prerequisites

- JDK 21
- Docker, for MySQL
- Node.js 20 or newer and npm, for the website

Maven is not required on your PATH. The backend includes the Maven wrapper (`mvnw` / `mvnw.cmd`).

## Run the project

Start the database, then the API, then the website. Use three terminals, all from the project root.

### 1. Start MySQL

```powershell
docker compose up -d
```

Wait until the container is healthy:

```powershell
docker compose ps
```

The database is `event_booking` on `localhost:3306`. The user and password are both `eventbooking`. The root password is `root`.

### 2. Start the API

The JWT secret must be at least 32 characters. Set it for the terminal, then start Spring Boot.

PowerShell:

```powershell
cd backend
$env:JWT_SECRET = "dev-only-change-this-secret-key-32b"
.\mvnw.cmd spring-boot:run
```

macOS or Linux:

```bash
cd backend
export JWT_SECRET="dev-only-change-this-secret-key-32b"
./mvnw spring-boot:run
```

Flyway creates the tables on startup and a default admin is inserted if that email does not exist yet.

- API: http://localhost:8080
- Health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html

### 3. Start the website

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The dev server proxies `/api` to http://localhost:8080.

### Sign in

| Account | Email | Password |
| --- | --- | --- |
| Seeded admin | admin@eventbooking.com | Admin@12345 |

Register any other email to use the site as a guest. Guests can book and cancel their own seats. Only the admin sees House desk.

Change the admin password and JWT secret before any shared or public deployment. These defaults are for local use.

## API

Protected calls need `Authorization: Bearer <token>`. Unauthenticated calls return 401. A signed-in user who lacks the role returns 403.

| Method | Path | Who | Purpose |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Create a user and return a token |
| POST | `/api/auth/login` | Public | Return a token |
| GET | `/api/events` | Signed in | Upcoming events |
| GET | `/api/events/search` | Signed in | Search all events |
| POST | `/api/events` | Admin | Create an event |
| PUT | `/api/events/{id}` | Admin | Update an event |
| DELETE | `/api/events/{id}` | Admin | Delete an event with no bookings |
| POST | `/api/events/{id}/add-seats` | Admin | Add seats. Body: `{ "seats": 10 }` |
| POST | `/api/events/{id}/book` | Signed in | Book seats. Body: `{ "tickets": 2 }` |
| GET | `/api/bookings/me` | Signed in | The caller’s bookings |
| POST | `/api/bookings/{id}/cancel` | Owner | Cancel a future booking |

Search query parameters: `name`, `venue`, `category`, `from`, `to`, `minPrice`, `maxPrice`. Send dates as `yyyy-MM-ddTHH:mm:ss` in UTC.

Create or update body:

```json
{
  "eventCode": "ROCK_01",
  "name": "Rock Night",
  "venue": "Hall A",
  "category": "CONCERT",
  "eventDateTime": "2030-06-01T18:00:00",
  "ticketPrice": "49.50",
  "seatsAvailable": 100
}
```

Register body: `{ "fullName", "email", "password" }`. Login body: `{ "email", "password" }`.

## Tests

Backend tests use an in-memory H2 database. MySQL does not need to be running.

```powershell
cd backend
.\mvnw.cmd test
```

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `DB_HOST` | `localhost` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `event_booking` | Database name |
| `DB_USERNAME` | `eventbooking` | Database user |
| `DB_PASSWORD` | `eventbooking` | Database password |
| `JWT_SECRET` | see note below | Signing key, minimum 32 characters |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime |
| `ADMIN_EMAIL` | `admin@eventbooking.com` | Seeded admin email |
| `ADMIN_PASSWORD` | `Admin@12345` | Seeded admin password |
| `ADMIN_NAME` | `System Admin` | Seeded admin name |
| `VITE_API_BASE` | empty | Optional API origin for the website. Empty uses the Vite proxy |

The value written in `backend/src/main/resources/application.yml` for `app.jwt.secret` is shorter than 32 characters, so set `JWT_SECRET` in the environment before starting the API.

## Project layout

```
docker-compose.yml          MySQL 8.4
backend/                    Spring Boot API
  src/main/java/com/eventbooking
    controller              HTTP endpoints
    service                 booking, event, and auth rules
    repository              Spring Data access
    domain                  entities and enums
    security                JWT filter and access rules
    dto                     request and response records
frontend/                   React SPA (Marquee)
  src/pages                 Enter, house list, bookings, house desk
  src/components            Shell, event cards, booking sheet
```

Spring Data repositories are the data-access layer. There is no second DAO package.
