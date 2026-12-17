# Frontline Tickets: Events API

Starter repository for the **Spring Web Fundamentals** applied lab. Read the lab
brief alongside this repository; it explains the business, what you must deliver,
and how your work is assessed.

## What this is

The working, layered Spring Boot API (Spring Boot 4.1, JDK 21) that Frontline Tickets'
website uses today to list events and the ticket types on sale: controller, service and
repository layers, request and response DTOs with validation, and a global error handler.
It stores data in memory.

## Running it

Needs JDK 21 and Maven.

```bash
mvn spring-boot:run      # starts the API on http://localhost:8080
mvn test                 # runs the existing tests
```

The API description is at `http://localhost:8080/swagger-ui.html`.

## The endpoints today

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/events` | List the events |
| GET | `/api/events/{id}` | Fetch one event |
| POST | `/api/events` | Add an event |
| PUT | `/api/events/{id}` | Change an event |
| DELETE | `/api/events/{id}` | Remove an event |
| GET | `/api/events/{eventId}/ticket-types` | List an event's ticket types |
| GET | `/api/events/{eventId}/ticket-types/{id}` | Fetch one ticket type |
| POST | `/api/events/{eventId}/ticket-types` | Add a ticket type |
| PUT | `/api/events/{eventId}/ticket-types/{id}` | Change a ticket type |
| DELETE | `/api/events/{eventId}/ticket-types/{id}` | Remove a ticket type |
| POST | `/api/events/{eventId}/claims` | Claim one ticket. Needs an `Idempotency-Key` header |
| GET | `/api/events/{eventId}/claims` | List an event's claims |
| GET | `/api/events/{eventId}/claims/{id}` | Fetch one claim |

The website depends on these endpoints, and the existing tests describe how they
behave today. Both must still hold when you are done.

## Links in event and ticket type responses

Event and ticket type responses have a `_links` field that tells the client where it can go next.

| Request | Links |
| --- | --- |
| `GET /api/events/{id}`, `POST /api/events`, `PUT /api/events/{id}` | `self`, `events` and `ticket-types`. Also `claim-ticket` if the event has not started and tickets are left |
| `GET /api/events` with `Accept: application/hal+json` | `self` for the list, and `self` for each event |
| `GET /api/events` without that header | None. It returns a plain array, as before |
| `GET /api/events/{eventId}/ticket-types/{id}`, and `POST` or `PUT` for a ticket type | `self`, `event` and `ticket-types`. Also `claim-ticket` if the event has not started and this ticket type has places left |
| `GET /api/events/{eventId}/ticket-types` with `Accept: application/hal+json` | `self` and `event` for the list. `self` for each ticket type, and `claim-ticket` if the event has not started and it has places left |
| `GET /api/events/{eventId}/ticket-types` without that header | None. It returns a plain array, as before |

To use `claim-ticket`, send a POST request with an `Idempotency-Key` header. See
`APIDesignNote.MD`.

A single event or ticket type has the content type `application/hal+json` unless the client asks for
`application/json`.

## What to hand in

See the lab brief. You will talk through your work in a live review.
