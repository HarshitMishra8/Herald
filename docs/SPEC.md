# Herald – spec

Herald is a notification service. Other services publish domain events
(`payment.received`, `order.shipped`, ...). Herald decides **whether**, **when**,
**where** and **how** to notify the user, then delivers through pluggable
providers and records what happened.

## Problem

Every service in a typical product sends its own emails/SMS/pushes. Nobody owns
user preferences, quiet hours or rate limits, so users get spammed at 3am and
a single provider outage means messages are silently lost.

## Scope

### Must ship

1. **Event ingest** – `POST /v1/events` validates and writes to Kafka
   (`herald.events`), keyed by user id. Duplicate `eventId`s are dropped
   (Redis `SETNX`, 24h TTL).
2. **Rules** – map an event type to channels, a template, a priority
   (`CRITICAL`/`NORMAL`/`LOW`), a fallback chain and an optional digest
   window. Stored in Postgres, CRUD API.
3. **Preferences** – per user: time zone, quiet hours, opted-out channels and
   categories, contact info (email, phone, device tokens).
4. **Quiet hours by time zone** – non-critical notifications that land inside
   the user's quiet window are parked and released when it ends.
   `CRITICAL` bypasses quiet hours.
5. **Fallback chains** – e.g. `PUSH -> SMS -> EMAIL`. Move to the next
   channel when a provider fails permanently, retries are exhausted, or the
   user has no address for that channel.
6. **Template versioning** – Handlebars templates per (key, channel).
   Versions are immutable; one version is active. Each delivery records the
   version it was rendered with.
7. **Per-provider rate limits** – Redis token bucket (Lua, atomic) per
   provider. Throttled sends are re-queued with a delay, not dropped.
8. **Digests** – rules with a digest window collect events per user and send
   one combined notification when the window closes.
9. **Providers** – simulated push/SMS/email providers with configurable
   latency and failure rate, an SES adapter (LocalStack SES locally), and an
   in-app inbox (`GET /v1/users/{id}/inbox`).
10. **Delivery analytics** – every attempt is stored; Prometheus metrics;
    Grafana dashboard provisioned automatically; `GET /v1/analytics/summary`.
11. **TrueLedger integration** – rule and template pack for transaction alerts
    plus a script that publishes sample TrueLedger events.
12. **Delivery** – `docker compose up` runs everything; GitHub Actions runs
    unit + Testcontainers tests; README with architecture diagram, design
    decisions/limitations and one benchmark number (notifications/sec and
    delivery success rate) produced by a k6 load test.

### Stretch (only after every must-ship item works end to end)

- Real FCM adapter (firebase-admin) behind a profile
- Server-sent events for the in-app inbox
- Transactional outbox for the ingest path
- Small admin page for rules/templates
- Per-user frequency caps ("max 3 marketing pushes/day")

## Architecture (short)

```
producer -> REST ingest -> Kafka herald.events -> Router
Router: rules + preferences + digest + quiet hours -> herald.deliveries
Dispatcher: rate limit -> render template -> provider -> record attempt
             failure -> retry (herald.retry) or next channel in fallback chain
Schedulers: release quiet-hour parked jobs, flush due digests
```

Postgres = source of truth (rules, templates, preferences, notifications,
attempts). Redis = idempotency keys, rate limit buckets, digest buffers.
Kafka = decouples ingest from delivery and gives per-user ordering.

## Tech

Java 21, Spring Boot 3.5, Spring Kafka, Spring Data JDBC + Flyway, PostgreSQL 16,
Redis 7, Kafka 3.9 (KRaft), Handlebars.java, AWS SDK v2 (SES), Micrometer +
Prometheus + Grafana, JUnit 5 + Testcontainers, k6.

## Folder structure

```
herald/
├── herald-service/                  Spring Boot app
│   ├── src/main/java/dev/herald/
│   │   ├── api/                     REST controllers + DTOs
│   │   ├── ingest/                  event validation, idempotency, publish
│   │   ├── routing/                 rules, router consumer, quiet hours, digests
│   │   ├── preference/              user preferences
│   │   ├── template/                versioned templates, Handlebars rendering
│   │   ├── delivery/                dispatcher, fallback, retries, rate limiter
│   │   ├── provider/                Provider SPI + sim/ses/inapp impls
│   │   ├── analytics/               attempt queries, metrics
│   │   └── config/
│   ├── src/main/resources/db/migration/
│   └── src/test/java/...
├── deploy/                          prometheus + grafana provisioning
├── integrations/trueledger/         rule pack + sample publisher
├── bench/                           k6 script + results
├── scripts/                         demo.sh, seed.sh
├── docs/                            SPEC.md, design notes, diagram
├── docker-compose.yml
└── .github/workflows/ci.yml
```

## Milestones

| # | Milestone | Done when |
|---|-----------|-----------|
| M1 | Skeleton, compose infra, schema, ingest API -> Kafka, rules + versioned templates | ingest + template tests green |
| M2 | Router, preferences, quiet hours, dispatcher, providers, rate limiter, retries, fallback | e2e test: event -> delivered / fallback |
| M3 | Digests, analytics + Grafana, TrueLedger pack, CI | CI green, dashboard shows data |
| M4 | k6 benchmark, README, design decisions, demo script | number in README, `docker compose up` works from clean clone |

Commit checkpoints after M1, M2 and M3; M4 is the final hand-off.
