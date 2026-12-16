# Movie Ticket Booking — Backend Interview Exercise

A backend-only implementation of the Greenfield Movie Ticket Booking assignment. The project intentionally does not include a frontend, authentication, a real database, a real payment provider, or CI/CD because these are explicitly out of scope in the assignment.

## 1. Technology

- Java 17
- Spring Boot 3.3.5
- Maven
- In-memory storage using `ConcurrentHashMap`
- Per-show `ReentrantLock` for atomic seat state changes
- Spring Scheduler for automatic hold expiry
- `CompletableFuture` with a bounded executor for simulated payment latency and timeout
- JUnit 5, Spring Boot Test and Mockito

## 2. Requirements covered

| Requirement | Implementation |
|---|---|
| Seat map API | `GET /shows/{id}/seats` |
| Hold seats API | `POST /shows/{id}/hold` |
| Confirm booking API | `POST /bookings` |
| Booking status API | `GET /bookings/{id}` |
| No double hold/booking | All seat mutations for a show use the same lock |
| Atomic multi-seat hold | Validate every requested seat before changing any seat |
| Automatic hold expiry | Scheduled cleanup plus expiry checks on API operations |
| Payment latency/failure/timeout | Configurable simulated downstream service |
| Idempotent checkout | Required `Idempotency-Key` header, scoped to user |
| REST errors | Centralized exception handler and meaningful HTTP status codes |
| Concurrency proof | 100 concurrent requests compete for the same seat in a JUnit test |

## 3. Prerequisites

- JDK 17 (verify with `java -version`)
- Maven 3.8+ (verify with `mvn -version`)

## 4. Run the application

From the project root:

```bash
mvn clean test
mvn spring-boot:run
```

Or build and run the JAR:

```bash
mvn clean package
java -jar target/movie-ticket-booking-1.0.0.jar
```

The service starts at `http://localhost:8080`. Startup seeds one sample show (`showId=1`) with 50 seats, A1–E10. All state is in memory and resets when the application restarts.

## 5. API examples

### Get seat map

```http
GET http://localhost:8080/shows/1/seats
```

### Hold seats

```http
POST http://localhost:8080/shows/1/hold
Content-Type: application/json
```

```json
{
  "userId": "USER101",
  "seatIds": ["A1", "A2"]
}
```

A successful hold returns `201 Created`, a `holdId`, and `expiresAt`. A seat conflict returns `409 Conflict`. The hold duration defaults to 180 seconds.

### Confirm booking

```http
POST http://localhost:8080/bookings
Content-Type: application/json
Idempotency-Key: checkout-USER101-001
```

```json
{
  "holdId": "RETURNED_HOLD_ID",
  "userId": "USER101"
}
```

A successful payment returns `201 Created` and `CONFIRMED`. A simulated decline returns `502 Bad Gateway`; a timeout returns `504 Gateway Timeout`. A repeated request using the same user and idempotency key returns the original booking rather than creating a duplicate.

### Get booking

```http
GET http://localhost:8080/bookings/RETURNED_BOOKING_ID
```

## 6. Important design decisions

1. **Per-show lock:** the seat availability check and all seat assignments happen under one `ReentrantLock`. This keeps the concurrency rule easy to reason about. It serializes seat changes for a show, favoring correctness over maximum throughput.
2. **Atomic holds:** all requested seat IDs are validated before any seat is updated. Invalid or unavailable seats cannot cause a partial hold.
3. **Expiry:** a scheduled task cleans up expired holds. Seat-map, hold and booking operations also check expiry while holding the show lock, so correctness does not depend on scheduler timing.
4. **Payment boundary:** the hold changes to `CONFIRMING` before the payment call. The show lock is released during the downstream call, while the seats remain unavailable. Payment completion then reacquires the lock to book or release the seats.
5. **Idempotency:** checkout requires an `Idempotency-Key`. The key is scoped to the user and cannot be reused for a different hold.
6. **Clock:** time is obtained through an injected `Clock`, making expiry behavior easier to test and control.
7. **Visibility:** mutable booking outcome fields are volatile so status updates are visible to concurrent booking-status reads.

## 7. Configuration

Edit `src/main/resources/application.properties`:

- `booking.hold-duration-seconds`: hold duration (default 180 seconds).
- `booking.expiry-scan-ms`: scheduled expiry scan interval (default 1000 ms).
- `payment.timeout-ms`: simulated payment timeout.
- `payment.min-latency-ms` / `payment.max-latency-ms`: random payment delay range.
- `payment.success-rate`: probability of simulated payment success, from 0.0 to 1.0. Use `1.0` for predictable success during manual testing and `0.0` for predictable decline.

The simulator does not charge money. In a real provider integration, a timeout can mean that the provider processed the payment but the response was lost. A production system must reconcile provider status and use provider-side idempotency before releasing seats after an uncertain outcome.

## 8. Tests

Run all tests:

```bash
mvn clean test
```

The test suite covers:

- `SeatHoldConcurrencyTest`: 100 concurrent requests for one seat; exactly one hold succeeds.
- `HoldExpiryTest`: an expired hold releases its seat and cannot be booked.
- `BookingServiceTest`: successful payment, failed payment seat release, idempotent retry (including concurrent retry), and all-or-nothing multi-seat hold behavior.
- `PaymentServiceTest`: simulated downstream payment timeout is surfaced as a failed payment result.

## 9. Known limitations and what I would do next

- **Single process only:** in-memory state and JVM locks do not coordinate multiple application instances. For production, use a shared database with transactions and row-level locking (or another distributed coordination mechanism).
- **Restart loses data:** in-memory state is intentionally non-persistent for this exercise.
- **Payment timeout ambiguity:** a timeout is treated as failure in this simulator. A real provider needs reconciliation because the remote outcome may be unknown.
- **Sample data only:** one show and one screen are seeded; show administration is not part of the required API scope.
- **User identity:** user ID is supplied in the request because authentication is out of scope.
- **Future work:** add persistence and transactional seat locking, provider reconciliation, observability/metrics, API documentation, more property-based/load tests, and multi-instance deployment support.

## 10. Git history

This submission is initialized as a Git repository and contains commits documenting the backend implementation and test coverage. The `.git` directory is included in the submission ZIP as requested.
