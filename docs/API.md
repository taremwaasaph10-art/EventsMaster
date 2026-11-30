# EventMasterDZ mobile API

REST API used by the Android application. It runs inside the web application, on the same
MySQL database, and applies the same booking rules.

- **Base address:** `http://<server>:8080/EventMasterDZ/api`
  - From the Android emulator, the computer running Tomcat is `10.0.2.2`:
    `http://10.0.2.2:8080/EventMasterDZ/api`
  - From a real phone on the same Wi-Fi, use the computer's local IP address.
- **Format:** JSON in and out (`Content-Type: application/json`, UTF-8).
- **Dates:** local time, ISO-8601, e.g. `2026-12-18T20:00:00`.
- **Amounts:** Algerian dinars (DZD), as numbers.

## Signing in

`POST /auth/login` and `POST /auth/register` return a token. Send it on every later request:

```
Authorization: Bearer <token>
```

Signing in again replaces the previous token (one device at a time). Changing the password
returns a new token. Administrators cannot use the mobile API.

## Errors

Every error is `{"error": "message for the user"}` with one of these statuses:

| Status | Meaning |
|---|---|
| 400 | Missing or invalid input |
| 401 | Not signed in, or the token is no longer valid |
| 403 | Signed in, but this role may not do it |
| 404 | Not found (also used for things that belong to someone else) |
| 409 | A rule was broken: no seats left, already paid, already used, email taken, ... |
| 500 | Server or database problem |

The `error` text is written for end users and can be shown as is.

## Endpoints

### Public (no token)

| Method | Path | Body | Returns |
|---|---|---|---|
| POST | `/auth/register` | `fullName`, `email`, `password` (8+ chars), `phone` (optional) | `{token, user}`; creates a participant |
| POST | `/auth/login` | `email`, `password` | `{token, user}` |
| GET | `/categories` | | list of categories |
| GET | `/events` | query: `category` (id), `q` (text) | published events that have not ended, soonest first |
| GET | `/events/{id}` | | one event |

### Any signed-in user

| Method | Path | Body | Returns |
|---|---|---|---|
| POST | `/auth/logout` | | `{message}`; the token stops working |
| GET | `/me` | | user |
| PUT | `/me` | `fullName`, `email`, `phone` | updated user |
| PUT | `/me/password` | `currentPassword`, `newPassword` | `{token, user}` with a **new** token |
| GET | `/notifications` | | `{unread, notifications: [...]}` |
| POST | `/notifications/{id}/read` | | `{message}` |
| POST | `/notifications/read-all` | | `{message}` |

### Participant

| Method | Path | Body | Returns |
|---|---|---|---|
| GET | `/reservations` | | my reservations, newest first |
| POST | `/reservations` | `eventId`, `seats` | the new reservation (status `PENDING`) |
| GET | `/reservations/{id}` | | one reservation |
| PUT | `/reservations/{id}` | `seats` | updated reservation (only while pending and unpaid) |
| POST | `/reservations/{id}/cancel` | | cancelled reservation; tickets cancelled, payment refunded |
| POST | `/reservations/{id}/pay` | `method`: `CASH`, `CARD`, `CCP` or `BARIDIMOB` | paid reservation (payment is simulated) |
| GET | `/reservations/{id}/tickets` | | tickets of that reservation |
| GET | `/tickets` | | all my tickets |
| GET | `/tickets/{id}` | | one ticket |
| GET | `/payments` | | my payment history |

### Organizer

| Method | Path | Body | Returns |
|---|---|---|---|
| GET | `/organizer/events` | | my events (every status) |
| GET | `/organizer/events/{id}/reservations` | | reservations for one of my events, with participant details |
| POST | `/organizer/reservations/{id}/confirm` | | confirmed reservation |
| POST | `/organizer/reservations/{id}/decline` | | declined reservation |
| GET | `/organizer/tickets/check?code=...` | | the ticket and its validity (does not use it) |
| POST | `/organizer/tickets/use` | `code` | the ticket, now `USED` |

## How a booking progresses

1. The participant books: `POST /reservations` → status `PENDING`, seats are held.
2. The participant pays (`POST /reservations/{id}/pay`) and the organizer confirms
   (`POST /organizer/reservations/{id}/confirm`), in either order.
3. As soon as the reservation is both confirmed and paid, one ticket per seat is issued.
   Free events need no payment: tickets are issued on confirmation.
4. At the entrance the organizer scans the QR code, calls `GET /organizer/tickets/check`
   to see the verdict, then `POST /organizer/tickets/use` to admit the person.

Use the booleans on a reservation to decide which buttons to show: `payable`, `editable`,
`cancellable`. `ticketCount` tells how many tickets are available.

## Objects

### user
```json
{"id": 4, "fullName": "Amine Cherif", "email": "amine@example.com", "phone": "0660000004", "role": "PARTICIPANT"}
```
`role` is `PARTICIPANT` or `ORGANIZER`.

### event
```json
{
  "id": 1, "title": "Soirée Chaâbi", "description": "An evening of classic chaâbi music...",
  "imageUrl": "http://10.0.2.2:8080/EventMasterDZ/uploads/af46...9c.png",
  "categoryId": 1, "categoryName": "Concert",
  "venueName": "Grande Salle des Spectacles", "venueAddress": "12 Boulevard de l'Indépendance", "venueCity": "Alger",
  "organizerName": "Karim Benali",
  "startAt": "2026-12-18T20:00:00", "endAt": "2026-12-18T23:00:00",
  "price": 1500.00, "maxParticipants": 500, "reservedSeats": 6, "availableSeats": 494,
  "status": "PUBLISHED"
}
```
`imageUrl` is `null` when the event has no image. It can be loaded without a token.

### reservation
```json
{
  "id": 10, "reference": "R-000010", "eventId": 1, "eventTitle": "Soirée Chaâbi",
  "eventStartAt": "2026-12-18T20:00:00", "seats": 2, "totalAmount": 3000.00,
  "status": "PENDING", "statusLabel": "Pending",
  "paid": false, "payable": true, "editable": true, "cancellable": true,
  "ticketCount": 0, "createdAt": "2026-11-30T11:32:06"
}
```
`status` is `PENDING`, `CONFIRMED`, `DECLINED` or `CANCELLED`. For organizers the object also has
`participantName`, `participantEmail` and `participantPhone`.

### ticket
```json
{
  "id": 14, "code": "EMDZ-000010-2XN5RD", "status": "VALID",
  "validity": "VALID", "validityLabel": "Valid",
  "validityExplanation": "This ticket is valid and has not been used.", "usable": true,
  "seatNumber": 3, "seats": 3, "reservationId": 10, "reservationReference": "R-000010",
  "eventId": 1, "eventTitle": "Soirée Chaâbi",
  "eventStartAt": "2026-12-18T20:00:00", "eventEndAt": "2026-12-18T23:00:00",
  "venueName": "Grande Salle des Spectacles", "venueAddress": "12 Boulevard de l'Indépendance", "venueCity": "Alger",
  "participantName": "Nour Test", "participantEmail": "nour@example.com", "participantPhone": null,
  "issuedAt": "2026-11-30T11:32:07", "usedAt": null
}
```
- `code` is the unique ticket number **and** the text to put in the QR code.
- `validity` is `VALID`, `USED`, `CANCELLED`, `EVENT_CANCELLED` or `EXPIRED`; `usable` is true only for `VALID`.

### payment
```json
{
  "id": 9, "reference": "P-000009", "reservationId": 10, "reservationReference": "R-000010",
  "eventTitle": "Soirée Chaâbi", "seats": 3, "amount": 4500.00,
  "method": "BARIDIMOB", "methodLabel": "BaridiMob", "status": "PAID", "statusLabel": "Paid",
  "paidAt": "2026-11-30T11:32:06", "createdAt": "2026-11-30T11:32:06"
}
```
`status` is `PENDING`, `PAID`, `FAILED` or `REFUNDED`.

### notification
```json
{"id": 12, "title": "Tickets ready", "message": "Your 3 tickets for “Soirée Chaâbi” are ready.", "read": false, "createdAt": "2026-11-30T11:32:07"}
```

### category
```json
{"id": 1, "name": "Concert", "description": "Live music and shows"}
```

## Trying it from a terminal

```bash
curl -X POST http://localhost:8080/EventMasterDZ/api/auth/login -H "Content-Type: application/json" -d '{"email":"amine@example.com","password":"<demo password from db/seed.sql>"}'
```

```bash
curl http://localhost:8080/EventMasterDZ/api/events
```

```bash
curl http://localhost:8080/EventMasterDZ/api/reservations -H "Authorization: Bearer <token>"
```
