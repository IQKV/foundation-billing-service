> ## What is this template all about?
>
> A production-ready starter kit that comes with the routine checks already in place — CI build, commit-message and pull-request title validation, and automated dependency updates. It lets you start from working functionality rather than wiring the basics from scratch.

---

# iQ Key Value Billing Service

Billing and subscription management microservice. Provides a gateway-agnostic payment
abstraction layer — handles tenant-to-customer mapping, webhook ingestion, and lifecycle
event publishing. No custom billing logic lives here.

![CI](https://img.shields.io/github/actions/workflow/status/IQKV/foundation-billing-service/build-maven-project.yml?label=CI)
![License](https://img.shields.io/github/license/IQKV/foundation-billing-service)

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

---

## What this service does

The Billing service is the payment gateway integration layer for the platform. It abstracts
Stripe and Lemon Squeezy behind a single `PaymentGatewayPort` interface so the rest of the
platform never touches a gateway SDK directly.

**Customer provisioning** — when a tenant is created, the service automatically creates a
payment gateway customer and stores the external customer ID. Tenant lifecycle events
(suspended, deleted) trigger the corresponding billing actions and email notifications.

**Plan catalog** — plans are defined in YAML configuration under
`iqkv.billing.plan-catalog.products` and synchronized with the active payment gateway at
startup. Each plan carries typed quota fields (`maxUsers`, `maxProjects`), a pricing model
(`FLAT`, `PER_SEAT`, or `METERED`), and an extensible feature map keyed by feature code
(e.g. `priority_support`). Adding a new feature requires only a YAML change. There is no
REST API for plan management — all catalog changes go through configuration and deployment.

**Entitlements** — the entitlements endpoint returns the caller's complete `PlanEntitlement`
record, enabling fine-grained access control in client applications. When no active
subscription exists it returns a synthetic free plan rather than `404`, so clients never
have to handle a missing-entitlement case. The in-memory `PlanFeatureRegistry` serves
entitlement lookups at zero latency and backs the internal plans endpoint consumed by the
gateway's `PlanResolver`.

**Subscriptions** — subscriptions are cached locally so reads require no gateway round-trip.
Subject resolution (`TENANT` or `USER`) is mode-aware: multi-tenant mode scopes to the
tenant, single-tenant mode scopes to the user. Per-seat plans enforce the `maxUsers` ceiling
before the gateway call. Metered plans support usage-based billing with configurable
aggregation.

**Webhook processing** — payment gateway webhooks are ingested and processed idempotently
via a gateway-agnostic orchestrator. Duplicate delivery is safe. Webhook logs capture tenant
context and are queryable via the admin API.

**Resource consumption metering** — neutral `usage.reported` events from any service are
folded into an append-only ledger and materialized running totals. Ingestion is idempotent;
unregistered metrics are silently dropped. Gauge metrics are reconciled hourly against the
owning service's snapshot endpoint to repair drift.

**Grace period** — `past_due` subscriptions get a configurable grace window (default 15
days) before access is suspended. A daily ShedLock job publishes
`subscription.grace_period_ended` when the window lapses.

---

## API

Base path: `/api/v1/billing`

All endpoints require a valid RS256 Bearer token unless marked otherwise.
`X-Tenant-ID` header is required for tenant-scoped endpoints.

**Auth legend:** `JWT` = Bearer token · `JWT ROLE` = token with that authority ·
`X-Tenant-ID` = 8-char tenant key header

### Endpoint groups

| Group                                                                               | Base path                               | Auth                            |
| ----------------------------------------------------------------------------------- | --------------------------------------- | ------------------------------- |
| [Billing settings](./docs/api/README.md#billing-settings)                           | `/settings/{tenantKey}`                 | `TENANT_OWNER`/`ADMIN`          |
| [User billing settings](./docs/api/README.md#user-billing-settings)                 | `/user-settings`                        | JWT                             |
| [Billing settings (admin)](./docs/api/README.md#billing-settings-platform-admin)    | `/admin/tenants/{key}/billing-settings` | `PLATFORM_ADMIN`                |
| [Subscriptions](./docs/api/README.md#subscriptions)                                 | `/subscriptions`                        | `TENANT_OWNER`/`ADMIN`/`MEMBER` |
| [Subscriptions (admin)](./docs/api/README.md#subscriptions-platform-admin)          | `/admin/subscriptions`                  | `PLATFORM_ADMIN`                |
| [Payments & refunds](./docs/api/README.md#payments)                                 | `/payments`                             | `TENANT_OWNER`/`ADMIN`          |
| [Refunds (admin)](./docs/api/README.md#refunds-platform-admin)                      | `/admin/refunds`                        | `PLATFORM_ADMIN`                |
| [Plan catalog](./docs/api/README.md#plan-catalog)                                   | `/plans`                                | JWT                             |
| [Plan catalog (admin)](./docs/api/README.md#plan-catalog-platform-admin)            | `/admin/plans`                          | `PLATFORM_ADMIN`                |
| [Entitlements](./docs/api/README.md#entitlements)                                   | `/entitlements/me`                      | JWT                             |
| [Usage](./docs/api/README.md#usage)                                                 | `/usage`                                | JWT                             |
| [Gateway config (admin)](./docs/api/README.md#gateway-configuration-platform-admin) | `/admin/gateway`                        | `PLATFORM_ADMIN`                |
| [Webhooks](./docs/api/README.md#webhooks)                                           | `/webhooks`                             | gateway signature               |
| [Webhook logs](./docs/api/README.md#webhook-logs)                                   | `/webhook-logs`                         | JWT                             |
| [Usage ingest (internal)](./docs/api/README.md#usage-ingest-internal)               | `/internal/usage/report`                | none (internal)                 |
| [Plan catalog (internal)](./docs/api/README.md#plan-catalog-internal)               | `/internal/plans`                       | none (internal)                 |

Full endpoint tables with request/response details: [docs/api/README.md](./docs/api/README.md)

---

## Events

### Consumed (from RabbitMQ)

| Routing Key                  | Action                                                   |
| ---------------------------- | -------------------------------------------------------- |
| `tenant.created`             | Create payment gateway customer + initial billing record |
| `tenant.provisioned`         | Send `SUBSCRIPTION_ACTIVATED` email to billing contact   |
| `tenant.provisioning_failed` | No billing activation (settings kept for retry)          |
| `tenant.suspended`           | Send `ACCOUNT_SUSPENDED` email                           |
| `tenant.deleted`             | Clean up billing records                                 |
| `user.removed`               | Clear `profileOwnerId` on that tenant's billing settings |
| `user.deleted`               | Clear `profileOwnerId` across all billing settings rows  |
| `usage.reported`             | Fold into idempotent usage ledger and running totals     |

### Published (to `iqkv.events` exchange)

| Routing Key                                          | Trigger                                      |
| ---------------------------------------------------- | -------------------------------------------- |
| `subscription.created`                               | Gateway subscription created                 |
| `subscription.updated`                               | Plan, status, or seat count changed          |
| `subscription.cancelled`                             | Gateway subscription cancelled               |
| `subscription.grace_period_ended`                    | Grace period lapsed — entitlement cut-off    |
| `invoice.created` / `finalized` / `paid` / `updated` | Invoice lifecycle                            |
| `payment.failed`                                     | Payment transaction failed                   |
| `refund.created`                                     | Refund processed                             |
| `notification.billing.email`                         | Any billing lifecycle change requiring email |

---

## Tech Stack

- Java 25 / Spring Boot 4.2
- MyBatis + PostgreSQL 17 · Liquibase
- RabbitMQ (DLQ + retry)
- Stripe Java SDK · Lemon Squeezy adapter — both behind `PaymentGatewayPort`
- ShedLock (trial-ending, overdue-payment, grace-period expiry jobs)
- Micrometer + Prometheus · springdoc-openapi

---

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose

## Quick Start

```bash
git clone https://github.com/IQKV/foundation-billing-service.git
cd foundation-billing-service

pnpm install          # git hooks

cp .env.example .env.local
# Edit .env.local — set STRIPE_SECRET_KEY and STRIPE_WEBHOOK_SECRET at minimum

docker compose up -d  # PostgreSQL, RabbitMQ, MailHog, IAM service

./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# → API:      http://localhost:8080
# → Actuator: http://localhost:8081/actuator/health
# → Swagger:  http://localhost:8080/swagger-ui.html
# → MailHog:  http://localhost:8025
# → IAM API:  http://localhost:8082
```

## Environment Variables

| Variable                          | Default                         | Description                                              |
| --------------------------------- | ------------------------------- | -------------------------------------------------------- |
| `PAYMENT_GATEWAY_TYPE`            | `STRIPE`                        | Active gateway (`STRIPE` or `LEMON_SQUEEZY`)             |
| `ROLLOUT_MODE`                    | `MULTI_TENANT`                  | `MULTI_TENANT` or `SINGLE_TENANT`                        |
| `PLATFORM_WORKSPACE_KEY`          | `platform`                      | Tenant key of the hidden platform workspace              |
| `DB_HOST`                         | `localhost`                     | PostgreSQL host                                          |
| `DB_PORT`                         | `5432`                          | PostgreSQL port                                          |
| `DB_NAME`                         | `billingservice`                | Database name                                            |
| `DB_USERNAME`                     | `svc_billing_dba`               | Database user                                            |
| `DB_PASSWORD`                     | `svc_billing_dba`               | Database password                                        |
| `RABBITMQ_HOST`                   | `localhost`                     | RabbitMQ host                                            |
| `RABBITMQ_PORT`                   | `5672`                          | RabbitMQ AMQP port                                       |
| `RABBITMQ_USERNAME`               | `svc_billing_rmq`               | RabbitMQ user                                            |
| `RABBITMQ_PASSWORD`               | `svc_billing_rmq`               | RabbitMQ password                                        |
| `MESSAGING_ENABLED`               | `true`                          | Toggle RabbitMQ consuming/publishing                     |
| `STRIPE_SECRET_KEY`               | `sk_test_placeholder`           | Stripe secret key                                        |
| `STRIPE_WEBHOOK_SECRET`           | `whsec_placeholder`             | Stripe webhook signing secret                            |
| `STRIPE_PORTAL_RETURN_URL`        | `http://localhost:3000/billing` | Stripe portal return URL                                 |
| `LEMON_SQUEEZY_API_KEY`           | _(empty)_                       | Lemon Squeezy API key                                    |
| `LEMON_SQUEEZY_WEBHOOK_SECRET`    | _(empty)_                       | Lemon Squeezy webhook signing secret                     |
| `LEMON_SQUEEZY_STORE_ID`          | _(empty)_                       | Lemon Squeezy store ID                                   |
| `LEMON_SQUEEZY_PORTAL_RETURN_URL` | `http://localhost:3000/billing` | Lemon Squeezy portal return URL                          |
| `JWT_JWKS_URI`                    | _(empty)_                       | IAM JWKS URI (preferred in K8s)                          |
| `JWT_PUBLIC_KEY_PATH`             | `classpath:keys/public.pem`     | RS256 public key fallback                                |
| `MAIL_PROVIDER`                   | `smtp`                          | Email transport: `smtp` or `resend`                      |
| `RESEND_API_KEY`                  | _(empty)_                       | Resend API key (when `MAIL_PROVIDER=resend`)             |
| `MAIL_HOST`                       | `localhost`                     | SMTP host                                                |
| `MAIL_PORT`                       | `587`                           | SMTP port                                                |
| `MAIL_FROM`                       | `noreply@iqkv.com`              | Sender address                                           |
| `MAIL_FROM_NAME`                  | `iQ Key Value`                  | Sender display name                                      |
| `MAIL_REPLY_TO`                   | _(empty)_                       | Optional reply-to address                                |
| `APP_BASE_URL`                    | `http://localhost:3000`         | Frontend base URL (used in email links)                  |
| `DEFAULT_BILLING_EMAIL`           | _(empty)_                       | Fallback billing contact for single-tenant mode          |
| `GRACE_PERIOD_DAYS`               | `15`                            | Days a `past_due` renewal keeps access before suspension |
| `MAX_PAYMENT_RETRIES`             | `5`                             | Payment retry attempts tracked during grace period       |
| `LIQUIBASE_CONTEXTS`              | _(empty)_                       | Set `demo` on local/sit/uat to load demo seed data       |
| `IAM_SERVICE_URL`                 | `http://foundation-iam-service` | IAM base URL for usage reconciliation                    |

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd` and fill in values per environment.

## Maven Commands

```bash
./mvnw clean verify -Dcheckstyle.skip=true   # Build and test
./mvnw test -Dcheckstyle.skip=true           # Tests only
./mvnw checkstyle:check                       # Explicit style check
./mvnw jacoco:report                          # Coverage → target/site/jacoco/
./mvnw clean package -Pproduction            # Production build
```

## Docker

```bash
# Infrastructure only (run service from IDE)
docker compose up -d

# Full stack including service container
docker build -t iqkv/foundation-billing-service:latest .
docker compose -f compose.container.yaml up -d
```

## Monitoring

| Endpoint                   | Description                 |
| -------------------------- | --------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes |
| `GET /actuator/prometheus` | Prometheus scrape endpoint  |
| `GET /swagger-ui.html`     | Swagger UI                  |

Custom metrics: `billing_revenue_total`, `billing_payments_total`,
`billing_subscriptions_active_count`, `billing_subscriptions_total`,
`billing_checkout_sessions_total`, `billing_refunds_issued_total`,
`billing_webhooks_total`, `billing_webhooks_errors_total`.
Grafana dashboard in `docker/grafana/provisioning/dashboards/`.

## Project Structure

```
src/main/java/com/iqkv/foundation/billingservice/
├── gateway/            # Payment gateway abstraction (Strategy + Hexagonal)
│   ├── port/           # PaymentGatewayPort interface
│   ├── event/          # Gateway-agnostic webhook event models (sealed interface)
│   ├── command/        # Gateway-agnostic command models
│   └── adapter/
│       ├── stripe/     # Stripe implementation
│       └── lemon-squeezy/ # Lemon Squeezy implementation
├── plan/               # Plan catalog — registry, eligibility policy, scope validation
├── subscription/       # Subscription cache, subject resolution, entitlement evaluation
├── settings/           # Tenant billing settings
├── userbilling/        # Per-user billing settings
├── webhook/            # Webhook ingestion, idempotent processing, event log
├── usage/              # Resource consumption metering
├── tenancy/            # Tenant context extraction
├── shared/             # Common exceptions, utilities
└── infrastructure/     # Spring config, security, MyBatis, RabbitMQ setup
```

> See [AGENTS.md](AGENTS.md) for repository structure, development patterns, and agent guidelines.

---

## License

Apache License 2.0 — see [LICENSE](LICENSE).

## Contributing

[Contributing Guidelines](.github/CONTRIBUTING.md) · [Code of Conduct](.github/CODE_OF_CONDUCT.md)
