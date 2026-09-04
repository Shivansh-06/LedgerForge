# LedgerForge

A transactional payment ledger service built with Java 21, Spring Boot, and PostgreSQL.

LedgerForge models payment creation as an atomic financial operation: a successful payment produces exactly two balanced ledger entries — a debit from the customer account and a credit to the merchant account.

The project focuses on correctness under failure and concurrency, rather than simply exposing CRUD endpoints.

## Key Engineering Problems

LedgerForge is designed around several properties expected from a payment system:

- **Atomic payment creation** — payment and ledger entries are committed as one transaction.
- **Idempotent requests** — retrying the same idempotency key returns the original payment instead of creating another one.
- **Database-enforced uniqueness** — PostgreSQL provides the final uniqueness guarantee for idempotency keys.
- **Double-entry ledgering** — every payment produces one debit and one credit for the same amount.
- **Rollback on failure** — failures during ledger persistence roll back the entire payment transaction.
- **Concurrent request handling** — simultaneous requests using the same idempotency key resolve to one logical payment.
- **Validation and consistent API errors** — malformed and invalid requests return structured error responses.
- **Observability** — Actuator/Micrometer metrics and correlation IDs provide operational visibility.
- **Performance measurement** — k6 benchmarks measure payment creation and idempotency behavior under concurrent load.

---

## Architecture

```text
                         Client
                           |
                           v
                +---------------------+
                | PaymentController   |
                +----------+----------+
                           |
                           v
                +---------------------+
                | PaymentService      |
                |                     |
                | Idempotency lookup  |
                | Request coordination|
                +----------+----------+
                           |
                           v
                +---------------------+
                | PaymentCreationService
                | @Transactional      |
                +----------+----------+
                           |
                    +------+------+
                    |             |
                    v             v
             +-----------+  +-------------+
             | Payments  |  | LedgerEntry |
             | PostgreSQL|  | PostgreSQL  |
             +-----------+  +-------------+

                Observability
        +---------------------------+
        | Actuator / Micrometer     |
        | Correlation ID / MDC      |
        +---------------------------+

The application uses a layered architecture:

Controller
    ↓
Service
    ↓
Repository
    ↓
PostgreSQL

PaymentService coordinates the application-level idempotency behavior, while PaymentCreationService owns the transactional creation workflow.

Payment and Ledger Model

A payment contains:

id
idempotencyKey
amount
currency
status
createdAt

A ledger entry contains:

id
payment
account
entryType
amount
createdAt

For a payment of ₹1500:

CUSTOMER_ACCOUNT
        |
      DEBIT
      ₹1500
        |
        v
     PAYMENT
        |
        v
      CREDIT
      ₹1500
        |
        v
MERCHANT_ACCOUNT

The ledger therefore satisfies:

SUM(DEBIT) = SUM(CREDIT)

The relationship between payments and ledger entries is persisted in PostgreSQL using JPA/Hibernate.

Transactional Guarantees

Payment creation is executed inside a Spring transaction.

The creation workflow is:

1. Create payment
2. Persist payment
3. Create customer debit entry
4. Create merchant credit entry
5. Mark payment COMPLETED
6. Commit transaction

If a failure occurs before the transaction commits, the transaction is rolled back.

This prevents states such as:

Payment exists
    +
Only one ledger entry exists

from being committed as successful payment state.

The rollback behavior is covered by integration testing against PostgreSQL.

Idempotency

Clients provide an idempotency key with payment creation requests.

Example:

POST /api/payments
Content-Type: application/json

{
  "idempotencyKey": "ORDER-12345",
  "amount": 1500.00,
  "currency": "INR"
}

If the same key is submitted again, LedgerForge returns the previously created payment.

The implementation uses two layers of protection:

Application lookup
        +
PostgreSQL UNIQUE constraint

The application checks for an existing payment before creating one.

However, the application-level check alone is not sufficient under concurrency:

Request A ── check ── not found ── create
Request B ── check ── not found ── create

Therefore PostgreSQL enforces a unique constraint on idempotency_key.

If concurrent requests race, the database rejects the duplicate insertion and the service resolves the request using the existing payment.

This behavior is covered by both integration and concurrency tests.

API
Create Payment
POST /api/payments

Request:

{
  "idempotencyKey": "ORDER-12345",
  "amount": 1500.00,
  "currency": "INR"
}

Response:

{
  "id": 1,
  "idempotencyKey": "ORDER-12345",
  "amount": 1500.00,
  "currency": "INR",
  "status": "COMPLETED",
  "createdAt": "2026-09-04T17:41:51.447320Z"
}
Get Payment
GET /api/payments/{id}
Get Payment Ledger
GET /api/payments/{id}/ledger
Get All Payments
GET /api/payments
Error Handling

The API uses centralized exception handling through @RestControllerAdvice.

Examples include:

Payment not found
{
  "code": "PAYMENT_NOT_FOUND",
  "message": "Payment not found: 999"
}
Validation failure
{
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "fieldErrors": {
    "amount": "must be greater than or equal to 0.01"
  }
}
Malformed request
{
  "code": "MALFORMED_REQUEST",
  "message": "Request body could not be parsed"
}
Testing

The project uses JUnit, Mockito, Spring Boot integration testing, and a real PostgreSQL database for persistence-level verification.

The test suite covers:

Payment service behavior
Payment creation
Idempotency
Concurrent requests
PostgreSQL uniqueness constraints
Transaction rollback
Repository persistence
Ledger retrieval
REST controller behavior
Validation errors
Malformed JSON
Unexpected server errors
Correlation ID propagation
MDC cleanup
Database failure propagation

The final test suite contains 32 tests.

Tests run: 32
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS

Run the complete suite with:

.\mvnw.cmd clean test
Performance

Load testing is performed using k6.

Unique Payment Creation

Configuration:

Virtual users: 10
Duration:      30 seconds

Results:

Metric	Result
Throughput	~668 req/s
Average latency	14.57 ms
P50	14.06 ms
P90	21.72 ms
P95	25.92 ms
Maximum	86.76 ms
Error rate	0%
Idempotency Under Concurrent Load

Configuration:

Virtual users: 10
Duration:      30 seconds
Same idempotency key

Results:

Metric	Result
Throughput	~2,844 req/s
Average latency	3.30 ms
P50	3.10 ms
P90	4.01 ms
P95	4.67 ms
Maximum	99.52 ms
Error rate	0%

The idempotency benchmark was also verified against PostgreSQL to ensure that concurrent requests produced exactly one payment and two ledger entries.

Detailed benchmark information is available in:

docs/performance/baseline.md
Observability

LedgerForge exposes Spring Boot Actuator endpoints for operational visibility.

Enabled endpoints:

/actuator/health
/actuator/metrics

Available metrics include:

HTTP server request metrics
HikariCP connection-pool metrics
JDBC metrics
JVM metrics
Process/system metrics

Custom business metrics include:

ledgerforge.payments.created
ledgerforge.payments.idempotency_hits
Correlation IDs

Requests can provide:

X-Correlation-ID: ORDER-12345

The service propagates the ID back in the response and stores it in SLF4J MDC during request processing.

If no correlation ID is supplied, the service generates a UUID.

This allows request logs to be correlated across the request lifecycle while ensuring the MDC value is removed after request processing.

Resilience

The project intentionally focuses on a small number of meaningful failure scenarios rather than adding unnecessary infrastructure.

Covered scenarios include:

Failure during payment persistence
Failure during ledger persistence
Transaction rollback
Concurrent idempotency races
Database uniqueness violations
Invalid and malformed requests

The goal is to preserve the core invariant:

A payment should not be considered successfully created unless its corresponding ledger state is persisted atomically.

Project Structure
LedgerForge/
├── k6/
│   ├── payment-creation.js
│   └── idempotency-test.js
│
├── docs/
│   └── performance/
│       └── baseline.md
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/shivansh/payment_ledger_service/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── dto/
│   │   │       ├── entity/
│   │   │       ├── exception/
│   │   │       ├── repository/
│   │   │       └── service/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│           └── com/shivansh/payment_ledger_service/
│
├── docker-compose.yml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
Tech Stack
Backend
Java 21
Spring Boot 4.1.1
Spring Web
Spring Data JPA
Hibernate
Spring Validation
Spring Boot Actuator
Database
PostgreSQL 17
HikariCP
Testing
JUnit
Mockito
Spring Boot Test
k6
Infrastructure
Docker
Docker Compose
Maven
Running Locally
Prerequisites

Install:

Java 21
Docker Desktop
1. Start PostgreSQL

From the project root:

docker compose up -d
2. Start the application
.\mvnw.cmd spring-boot:run

The API will be available at:

http://localhost:8080
3. Verify health
curl.exe http://localhost:8080/actuator/health
4. Create a payment
curl.exe -X POST http://localhost:8080/api/payments `
  -H "Content-Type: application/json" `
  -d "{\"idempotencyKey\":\"LOCAL-TEST-001\",\"amount\":1500.00,\"currency\":\"INR\"}"
5. Run tests
.\mvnw.cmd clean test
6. Run the k6 benchmarks

Start the application first, then:

k6 run k6/payment-creation.js

and:

k6 run k6/idempotency-test.js
Scope and Limitations

LedgerForge is intentionally implemented as a focused transactional backend rather than a distributed payment platform.

It does not attempt to model:

external payment gateways
distributed transactions
multi-service payment orchestration
Kafka/event streaming
real banking settlement
authentication/authorization
production deployment infrastructure

The project focuses on the core engineering problems of transactional correctness, idempotency, concurrency, persistence, testing, observability, and measured performance.

Engineering Focus

The main design principle behind LedgerForge is:

Correctness first
      ↓
Concurrency safety
      ↓
Failure handling
      ↓
Observability
      ↓
Measured performance

Rather than adding infrastructure for its own sake, the project uses the minimum architecture required to demonstrate and test these properties.