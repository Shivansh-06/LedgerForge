# LedgerForge Performance Baseline

## Purpose

This document records the initial performance characteristics of the LedgerForge
payment creation API under local load.

These benchmarks are intended as reproducible development baselines, not as
production capacity guarantees.

## Environment

- Application: LedgerForge / payment-ledger-service
- Runtime: Java 21
- Framework: Spring Boot 4.1.1
- Database: PostgreSQL 17
- Database deployment: Docker
- Load-testing tool: k6 v2.2.0
- Test duration: 30 seconds
- Application and database running locally

## Test 1: Payment Creation Baseline

### Configuration

- Virtual users: 10
- Duration: 30 seconds
- Endpoint: `POST /api/payments`
- Each request used a unique idempotency key.
- Amount: `1500.00`
- Currency: `INR`

### Results

| Metric | Result |
|---|---:|
| Requests | 20,053 |
| Throughput | 668.26 req/s |
| Error rate | 0% |
| Average latency | 14.57 ms |
| P50 latency | 14.06 ms |
| P90 latency | 21.72 ms |
| P95 latency | 25.92 ms |
| Maximum latency | 86.76 ms |
| Checks passed | 100% |

### Interpretation

The payment creation path sustained approximately 668 requests per second
with zero failed HTTP requests during the 30-second test.

The P95 latency was approximately 25.92 ms.

Because each request used a unique idempotency key, these requests exercised
the payment creation path rather than primarily returning an existing payment.

## Test 2: Idempotency Load Test

### Configuration

- Virtual users: 10
- Duration: 30 seconds
- Endpoint: `POST /api/payments`
- All requests used the same idempotency key:
  `K6-IDEMPOTENCY-TEST`
- Amount: `1500.00`
- Currency: `INR`

### k6 Results

| Metric | Result |
|---|---:|
| Requests | 85,338 |
| Throughput | 2,843.96 req/s |
| Error rate | 0% |
| Average latency | 3.30 ms |
| P50 latency | 3.10 ms |
| P90 latency | 4.01 ms |
| P95 latency | 4.67 ms |
| Maximum latency | 99.52 ms |
| Checks passed | 100% |

### Database Verification

After the load test, PostgreSQL was queried using the shared idempotency key.

Result:

- Exactly 1 payment persisted.
- Payment status: `COMPLETED`
- Payment amount: `1500.00 INR`
- Exactly 2 ledger entries persisted.

### Interpretation

The idempotency load test generated 85,338 requests using the same
idempotency key.

Despite the high request count, only one logical payment was persisted.

The corresponding payment contained exactly two ledger entries.

This demonstrates that the idempotency mechanism and database uniqueness
constraint preserved the single-payment invariant under concurrent load in
this local test environment.

## Important Limitations

These numbers should not be interpreted as production capacity.

The benchmark was performed:

- on a local development machine
- against a locally running PostgreSQL instance
- without a production network
- without production infrastructure
- without external payment-provider calls
- without production observability or deployment overhead

The results are therefore useful primarily for comparing future changes to
the LedgerForge implementation under the same or a deliberately changed
environment.

## Baseline Summary

| Test | VUs | Throughput | P95 | Errors |
|---|---:|---:|---:|---:|
| Unique payment creation | 10 | 668.26 req/s | 25.92 ms | 0% |
| Same-key idempotency | 10 | 2,843.96 req/s | 4.67 ms | 0% |

## Reproduction

Payment creation benchmark:

```text
k6 run k6/payment-creation.js

Idempotency benchmark:

k6 run k6/idempotency-test.js

Database verification:

docker exec -it payment-ledger-postgres psql -U payment_user -d payment_ledger -c "SELECT id, idempotency_key, amount, currency, status FROM payments WHERE idempotency_key = 'K6-IDEMPOTENCY-TEST';"
docker exec -it payment-ledger-postgres psql -U payment_user -d payment_ledger -c "SELECT COUNT(*) AS ledger_entries FROM ledger_entries le JOIN payments p ON le.payment_id = p.id WHERE p.idempotency_key = 'K6-IDEMPOTENCY-TEST';"

### Verify the file

From the project root:

```powershell
git status