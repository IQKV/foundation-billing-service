> ## 🤔 What is this service all about?
>
> - Billing and subscription management microservice for the iQ Key Value platform.
> - Payment gateway abstraction layer — supports multiple providers (Stripe and Lemon Squeezy implemented) via Strategy pattern; subscriptions, invoices, and the dashboard are managed on the gateway's side.
> - Make the project easy to maintain with **8 issue templates**.
> - Quick-start documentation
> - Manage issues with **20 issue labels**.
> - Make _community healthier_ with all the guides like code of conduct, contributing, support, security...

---

# 💳 iQ Key Value Billing Service

Billing and subscription management microservice. Provides a gateway-agnostic payment abstraction layer — handles tenant-to-customer mapping, webhook ingestion, and lifecycle event publishing. No custom billing logic lives here.

## About

The Billing service owns the payment gateway integration layer for the platform:

- **Automatic customer provisioning** — listens for the `tenant.created` event on RabbitMQ and creates a payment gateway customer per tenant; the `external_customer_id` is stored in `billing_settings`. `tenant.provisioned` triggers the activation email; `user.removed` / `user.deleted` clear the billing profile owner reference
- **Billing settings** — each tenant has a 1:1 `billing_settings` record that is the single source of truth for payment gateway customer metadata; decoupled from IAM users by design
- **Billing email** — a separate `billing_email` field allows finance teams to receive invoices without a system account
- **Tax ID / VAT/GST** — stored in `billing_settings` for compliant B2B invoices
- **Webhook processing** — payment gateway webhooks are ingested and processed idempotently; duplicate delivery is safe; webhook logs capture tenant context and are queryable via admin API
- **Lifecycle events** — publishes `subscription.created`, `subscription.updated`, `subscription.cancelled`, `subscription.grace_period_ended`, `invoice.paid`, `invoice.created`, `invoice.finalized`, `invoice.updated`, `payment.failed`, and `refund.created` to the platform event bus
- **Grace period & payment retries** — `past_due` subscriptions get a configurable grace window (`GRACE_PERIOD_DAYS`, default 15); a daily ShedLock job publishes `subscription.grace_period_ended` and suspends access once it lapses
- **Resource consumption metering** — folds neutral `usage.reported` statements (from IAM) into an append-only ledger and materialized running totals; ingestion is idempotent and drops unregistered metrics. Metrics are registered in `iqkv.usage.metrics`; gauge metrics are reconciled hourly against the owning service's internal `UsageSnapshotProvider` endpoint to repair drift. Services that report over REST rather than the bus can POST to the internal `/api/v1/billing/internal/usage/report` fallback
- **Multi-gateway strategy** — `PaymentGatewayPort` interface decouples business logic from gateway SDKs; Stripe and Lemon Squeezy are implemented
- **Plan catalog** — plan definitions with typed `PlanEntitlement` (`maxUsers`, `maxProjects` as typed quota fields; extensible `features` map keyed by feature code such as `priority_support`; a `pricingModel` field) defined in YAML configuration under `iqkv.billing.plan-catalog.products`. Each plan carries a `pricingModel` field — `FLAT` (fixed price per period, default), `PER_SEAT` (price × seat count; `maxUsers` acts as the seat ceiling), or `METERED` (usage-based billing). METERED plans have an optional `metering` config including `metricName`, `externalMeterId` (e.g., Stripe Meter ID), `aggregationType` (SUM/LAST/MAX/PER_SEAT), and tier configuration. Plan-level `trialPeriodDays` (0 = no trial) defines the free trial length and is a catalog config field, not part of `PlanEntitlement`. `BillingSeedRunner` synchronizes plans with the active payment gateway at application startup. Plan management is config-driven — there is no REST API for creating, updating, or deactivating plans. `PlanFeatureRegistry` serves an in-memory feature map loaded at startup for zero-latency entitlement evaluation and the internal plans endpoint (`/internal/plans`); features are the single source of truth for platform-wide access control
- **Observability** — instrumented with Micrometer for Prometheus metrics; includes a custom Grafana dashboard for business KPIs (revenue, subscriptions, webhook health)

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

## API

Base path: `/api/v1/billing`

### Billing Settings

| Method  | Path                           | Auth                       | Description                                        |
| ------- | ------------------------------ | -------------------------- | -------------------------------------------------- |
| `GET`   | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` | Get billing settings for a tenant                  |
| `POST`  | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` | Create billing settings for a tenant               |
| `PATCH` | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` | Update billing settings (syncs to payment gateway) |
| `POST`  | `/settings/{tenantKey}/portal` | JWT `TENANT_OWNER`/`ADMIN` | Create a payment gateway Customer Portal session   |

### User Billing Settings

| Method  | Path                    | Auth | Description                                        |
| ------- | ----------------------- | ---- | -------------------------------------------------- |
| `GET`   | `/user-settings`        | JWT  | Get billing settings for the authenticated user    |
| `POST`  | `/user-settings`        | JWT  | Create billing settings for the authenticated user |
| `PATCH` | `/user-settings`        | JWT  | Partially update the authenticated user's settings |
| `POST`  | `/user-settings/portal` | JWT  | Create a payment gateway Customer Portal session   |

Active in all rollout modes — backs user-scoped personal subscriptions.

### Billing Settings (platform admin)

| Method   | Path                                          | Auth                 | Description                          |
| -------- | --------------------------------------------- | -------------------- | ------------------------------------ |
| `GET`    | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Get billing settings for a tenant    |
| `POST`   | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Create billing settings for a tenant |
| `PUT`    | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Replace billing settings             |
| `PATCH`  | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Partially update billing settings    |
| `DELETE` | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Delete billing settings              |

### Subscriptions

| Method  | Path                                                | Auth                                | Description                                   |
| ------- | --------------------------------------------------- | ----------------------------------- | --------------------------------------------- |
| `GET`   | `/subscriptions/{tenantKey}/active`                 | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Get active subscription for a tenant          |
| `GET`   | `/subscriptions/{tenantKey}`                        | JWT `TENANT_OWNER`/`ADMIN`          | Get all subscriptions for a tenant            |
| `POST`  | `/subscriptions/{tenantKey}/checkout`               | JWT `TENANT_OWNER`/`ADMIN`          | Create a Checkout Session for the tenant      |
| `POST`  | `/subscriptions/me/checkout`                        | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Create a Checkout Session for current subject |
| `POST`  | `/subscriptions/{tenantKey}/{subscriptionId}`       | JWT `TENANT_OWNER`/`ADMIN`          | Update an existing subscription               |
| `PATCH` | `/subscriptions/{tenantKey}/{subscriptionId}/seats` | JWT `TENANT_OWNER`/`ADMIN`          | Adjust seat count (PER_SEAT plans only)       |
| `GET`   | `/subscriptions/me/active`                          | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Get active subscription for current subject   |
| `GET`   | `/subscriptions/me`                                 | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Get all subscriptions for current subject     |

### Payments

| Method | Path                            | Auth                       | Description                             |
| ------ | ------------------------------- | -------------------------- | --------------------------------------- |
| `POST` | `/payments/{tenantKey}/refund`  | JWT `TENANT_OWNER`/`ADMIN` | Create a refund for a tenant            |
| `GET`  | `/payments/{tenantKey}/refunds` | JWT `TENANT_OWNER`/`ADMIN` | List refunds for a tenant               |
| `POST` | `/payments/me/refund`           | JWT `TENANT_OWNER`/`ADMIN` | Create a refund for the current subject |
| `GET`  | `/payments/me/refunds`          | JWT `TENANT_OWNER`/`ADMIN` | List refunds for the current subject    |

### Subscriptions (platform admin)

| Method   | Path                                   | Auth                 | Description                                 |
| -------- | -------------------------------------- | -------------------- | ------------------------------------------- |
| `GET`    | `/admin/subscriptions`                 | JWT `PLATFORM_ADMIN` | List subscriptions (paginated, filterable)  |
| `GET`    | `/admin/subscriptions/count`           | JWT `PLATFORM_ADMIN` | Count all subscriptions                     |
| `GET`    | `/admin/subscriptions/{id}`            | JWT `PLATFORM_ADMIN` | Get subscription by ID                      |
| `PATCH`  | `/admin/subscriptions/{id}`            | JWT `PLATFORM_ADMIN` | Partially update subscription               |
| `POST`   | `/admin/subscriptions/{id}/cancel`     | JWT `PLATFORM_ADMIN` | Cancel subscription via payment gateway     |
| `POST`   | `/admin/subscriptions/{id}/pause`      | JWT `PLATFORM_ADMIN` | Pause subscription via payment gateway      |
| `POST`   | `/admin/subscriptions/{id}/reactivate` | JWT `PLATFORM_ADMIN` | Reactivate subscription via payment gateway |
| `DELETE` | `/admin/subscriptions/{id}`            | JWT `PLATFORM_ADMIN` | Delete subscription                         |

### Refunds (platform admin)

| Method | Path                  | Auth                 | Description                            |
| ------ | --------------------- | -------------------- | -------------------------------------- |
| `GET`  | `/admin/refunds`      | JWT `PLATFORM_ADMIN` | List all refunds (paginated, filtered) |
| `GET`  | `/admin/refunds/{id}` | JWT `PLATFORM_ADMIN` | Get refund by ID                       |

### Gateway Configuration (platform admin)

| Method | Path             | Auth                 | Description                              |
| ------ | ---------------- | -------------------- | ---------------------------------------- |
| `GET`  | `/admin/gateway` | JWT `PLATFORM_ADMIN` | Get active payment gateway configuration |

### Plan Catalog

| Method | Path                | Auth                    | Description           |
| ------ | ------------------- | ----------------------- | --------------------- |
| `GET`  | `/plans`            | JWT (any authenticated) | List all active plans |
| `GET`  | `/plans/{planCode}` | JWT (any authenticated) | Get plan by planCode  |

### Plan Catalog (platform admin)

| Method | Path                      | Auth                 | Description                         |
| ------ | ------------------------- | -------------------- | ----------------------------------- |
| `GET`  | `/admin/plans`            | JWT `PLATFORM_ADMIN` | List all plans (including inactive) |
| `GET`  | `/admin/plans/{planCode}` | JWT `PLATFORM_ADMIN` | Get plan by planCode                |

> Plans are defined in `application.yml` under `iqkv.billing.plan-catalog.products` and synchronized with the active payment gateway at startup by `BillingSeedRunner`. There is no REST API for creating, updating, or deactivating plans — all catalog changes go through configuration and deployment.

### Entitlements

| Method | Path               | Auth                                | Description                                                              |
| ------ | ------------------ | ----------------------------------- | ------------------------------------------------------------------------ |
| `GET`  | `/entitlements/me` | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Active plan, subscription status, and typed features for current subject |

**Entitlement evaluation is tightly coupled with plan features** — the response includes the complete `PlanEntitlement` record for the tenant's active plan, enabling fine-grained access control decisions in client applications. Resolves subject by rollout mode (tenant in multi-tenant, user in single-tenant and platform-workspace personal subscriptions).

**Example Response:**

```json
{
    "planCode": "pro-monthly",
    "status": "active",
    "currentPeriodEnd": "2026-07-15T00:00:00Z",
    "planEntitlement": {
        "maxUsers": 50,
        "maxProjects": 0,
        "pricingModel": "FLAT",
        "features": {
            "priority_support": {
                "code": "priority_support",
                "title": "Priority Support",
                "value": "true",
                "description": "Access to priority support channel"
            }
        }
    }
}
```

When no active subscription exists it returns a synthetic free plan (`planCode: "free"`, `status: "active"`, `PlanEntitlement.NONE`) instead of `404`.

### Usage

| Method | Path            | Auth                                | Description                                                     |
| ------ | --------------- | ----------------------------------- | --------------------------------------------------------------- |
| `GET`  | `/usage/me`     | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | Recorded running totals for every metric of the current subject |
| `GET`  | `/usage/series` | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` | A metric's usage over time, bucketed by hour/day/week/month     |
| `GET`  | `/usage/report` | JWT `TENANT_OWNER`/`ADMIN`          | Paginated consumption report for the current subject            |

The subject resolves the same way subscriptions do — tenant in multi-tenant mode, user in single-tenant mode. `/usage/series` sums counters per bucket and takes the peak level for gauges. Metrics are registered in `iqkv.usage.metrics` (`platform.members`).

### Usage Ingest (internal service-to-service)

| Method | Path                     | Auth | Description                                                         |
| ------ | ------------------------ | ---- | ------------------------------------------------------------------- |
| `POST` | `/internal/usage/report` | None | Ingest one `UsageReportedEvent` over REST — fallback for the bus    |

**Internal-network only, no authentication** — the payload is trusted exactly like a bus-delivered event. Ingestion is idempotent on `eventId`; duplicate reports and reports for unregistered metrics are accepted and dropped (uniform `202 Accepted`).

### Plan Catalog (internal service-to-service)

| Method | Path                     | Auth | Description                                                        |
| ------ | ------------------------ | ---- | ------------------------------------------------------------------ |
| `GET`  | `/internal/plans`        | None | Full plan feature catalog — used by gateway/service `PlanResolver` |
| `GET`  | `/internal/plans/public` | None | Full plan catalog details for public pricing pages                 |

**Public within internal network** — no authentication required since the response contains only non-sensitive plan feature data (same as any public pricing page). Not exposed via a public gateway route. `/internal/plans` is backed by the in-memory `PlanFeatureRegistry` and returns `[{ planCode, entitlement }]`; `/internal/plans/public` is derived from the config-driven plan catalog (`iqkv.billing.plan-catalog.products`) — no DB reads.

## Events & Messaging

The Billing service publishes payment-related events to RabbitMQ for downstream consumption.

**Exchange**: `iqkv.events` (Topic)

### Subscription Events (`subscription.*`)

| Routing Key                       | Event Type                        | Description                                |
| :-------------------------------- | :-------------------------------- | :----------------------------------------- |
| `subscription.created`            | `SUBSCRIPTION_CREATED`            | New subscription activated for a tenant.   |
| `subscription.updated`            | `SUBSCRIPTION_UPDATED`            | Plan, status, or seat count changed.       |
| `subscription.cancelled`          | `SUBSCRIPTION_CANCELLED`          | Subscription ended.                        |
| `subscription.grace_period_ended` | `SUBSCRIPTION_GRACE_PERIOD_ENDED` | Grace period lapsed — entitlement cut-off. |

### Consumed Events

The service also **consumes** lifecycle and usage events from platform services over RabbitMQ:

| Routing Key                  | Action                                                     |
| :--------------------------- | :--------------------------------------------------------- |
| `tenant.created`             | Create payment gateway customer + initial billing record   |
| `tenant.provisioned`         | Send `SUBSCRIPTION_ACTIVATED` email to the billing contact |
| `tenant.provisioning_failed` | No billing activation (billing settings kept for retry)    |
| `tenant.updated`             | Reserved (no action)                                       |
| `tenant.suspended`           | Send `ACCOUNT_SUSPENDED` email                             |
| `tenant.deleted`             | Clean up billing records                                   |
| `user.removed`               | Clear `profileOwnerId` on that tenant's billing settings   |
| `user.deleted`               | Clear `profileOwnerId` across all billing settings rows    |
| `usage.reported`             | Fold into the idempotent usage ledger and running totals   |

### Invoice Events (`invoice.*`)

| Routing Key         | Event Type          | Description                              |
| :------------------ | :------------------ | :--------------------------------------- |
| `invoice.created`   | `INVOICE_CREATED`   | Draft invoice generated.                 |
| `invoice.finalized` | `INVOICE_FINALIZED` | Invoice finalized and ready for payment. |
| `invoice.paid`      | `INVOICE_PAID`      | Payment successfully received.           |
| `invoice.updated`   | `INVOICE_UPDATED`   | Invoice metadata changed.                |

### Payment Events (`payment.*`)

| Routing Key      | Event Type       | Description                                      |
| :--------------- | :--------------- | :----------------------------------------------- |
| `payment.failed` | `PAYMENT_FAILED` | Payment transaction failed (e.g. card declined). |

### Refund Events (`refund.*`)

| Routing Key      | Event Type       | Description       |
| :--------------- | :--------------- | :---------------- |
| `refund.created` | `REFUND_CREATED` | Refund initiated. |

### Notifications (`notification.billing.*`)

| Routing Key                  | Description                                              |
| :--------------------------- | :------------------------------------------------------- |
| `notification.billing.email` | Billing-specific emails (Invoice Paid, Payment Overdue). |

### Webhooks

| Method | Path                      | Auth                    | Description                                      |
| ------ | ------------------------- | ----------------------- | ------------------------------------------------ |
| `POST` | `/webhooks/stripe`        | Stripe signature        | Receive and process Stripe webhook events        |
| `POST` | `/webhooks/lemon-squeezy` | Lemon Squeezy signature | Receive and process Lemon Squeezy webhook events |

### Webhook Logs

| Method | Path                       | Auth                                  | Description                                      |
| ------ | -------------------------- | ------------------------------------- | ------------------------------------------------ |
| `GET`  | `/webhook-logs/me`         | JWT `TENANT_OWNER`, `ADMIN`, `MEMBER` | List webhook logs for current subject            |
| `GET`  | `/webhook-logs/me/{id}`    | JWT `TENANT_OWNER`, `ADMIN`, `MEMBER` | Get single webhook log by ID for current subject |
| `GET`  | `/admin/webhook-logs`      | JWT `PLATFORM_ADMIN`                  | List all webhook logs (paginated, filterable)    |
| `GET`  | `/admin/webhook-logs/{id}` | JWT `PLATFORM_ADMIN`                  | Get single webhook log entry by UUID             |

## Tech Stack

- Java 25 / Spring Boot 4.2
- MyBatis 3.x (no JPA) + PostgreSQL 17
- Liquibase for schema migrations
- RabbitMQ for async event consumption and publishing (DLQ + retry)
- Stripe Java SDK + Lemon Squeezy adapters behind `PaymentGatewayPort` (`PAYMENT_GATEWAY_TYPE` selects the active one)
- ShedLock 7.x for distributed scheduled jobs (trial-ending, overdue-payment, grace-period expiry)
- Micrometer + Prometheus
- springdoc-openapi (Swagger UI)

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose

## Quick Start

```bash
# Clone the repository
git clone https://github.com/IQKV/foundation-billing-service.git
cd foundation-billing-service

# Install git hooks
pnpm install

# Copy environment variables
cp .env.example .env.local
# Edit .env.local — defaults work for local Docker setup

# Start infrastructure (PostgreSQL, RabbitMQ, MailHog, IAM-service)
docker compose up -d

# Run the service (locally via IDE or CLI)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# → API:      http://localhost:8080
# → Actuator: http://localhost:8081/actuator/health
# → Swagger:  http://localhost:8080/swagger-ui.html
# → MailHog:  http://localhost:8025
# → IAM API:  http://localhost:8082
```

## Environment Variables

| Variable                          | Default                         | Description                                                                |
| --------------------------------- | ------------------------------- | -------------------------------------------------------------------------- |
| `PAYMENT_GATEWAY_TYPE`            | `STRIPE`                        | Active payment gateway (`STRIPE` or `LEMON_SQUEEZY`)                       |
| `ROLLOUT_MODE`                    | `MULTI_TENANT`                  | Platform mode: `MULTI_TENANT` or `SINGLE_TENANT`                           |
| `PLATFORM_WORKSPACE_KEY`          | `platform`                      | Tenant key of the hidden platform "personal workspace" (multi-tenant mode) |
| `DB_HOST`                         | `localhost`                     | PostgreSQL host                                                            |
| `DB_PORT`                         | `5432`                          | PostgreSQL port                                                            |
| `DB_NAME`                         | `billingservice`                | Database name                                                              |
| `DB_USERNAME`                     | `svc_billing_dba`               | Database user                                                              |
| `DB_PASSWORD`                     | `svc_billing_dba`               | Database password                                                          |
| `RABBITMQ_HOST`                   | `localhost`                     | RabbitMQ host                                                              |
| `RABBITMQ_PORT`                   | `5672`                          | RabbitMQ AMQP port                                                         |
| `RABBITMQ_USERNAME`               | `svc_billing_rmq`               | RabbitMQ user                                                              |
| `RABBITMQ_PASSWORD`               | `svc_billing_rmq`               | RabbitMQ password                                                          |
| `MESSAGING_ENABLED`               | `true`                          | Toggle RabbitMQ consuming/publishing (set `false` for local dev)           |
| `STRIPE_SECRET_KEY`               | `sk_test_placeholder`           | Stripe secret key (required when gateway=STRIPE)                           |
| `STRIPE_WEBHOOK_SECRET`           | `whsec_placeholder`             | Stripe webhook signing secret                                              |
| `STRIPE_PORTAL_RETURN_URL`        | `http://localhost:3000/billing` | Stripe portal return URL                                                   |
| `LEMON_SQUEEZY_API_KEY`           | _(empty)_                       | Lemon Squeezy API key (required when gateway=LEMON_SQUEEZY)                |
| `LEMON_SQUEEZY_WEBHOOK_SECRET`    | _(empty)_                       | Lemon Squeezy webhook signing secret                                       |
| `LEMON_SQUEEZY_STORE_ID`          | _(empty)_                       | Lemon Squeezy store ID (required when gateway=LEMON_SQUEEZY)               |
| `LEMON_SQUEEZY_PORTAL_RETURN_URL` | `http://localhost:3000/billing` | Lemon Squeezy portal return URL                                            |
| `JWT_JWKS_URI`                    | _(empty)_                       | IAM JWKS URI for dynamic key fetch/rotation (preferred in K8s)             |
| `JWT_PUBLIC_KEY_PATH`             | `classpath:keys/public.pem`     | RS256 public key fallback (used when `JWT_JWKS_URI` is unset)              |
| `MAIL_PROVIDER`                   | `smtp`                          | Email transport: `smtp` or `resend`                                        |
| `RESEND_API_KEY`                  | _(empty)_                       | Resend API key (required when `MAIL_PROVIDER=resend`)                      |
| `MAIL_HOST`                       | `localhost`                     | SMTP host                                                                  |
| `MAIL_PORT`                       | `587`                           | SMTP port (local MailHog uses `1025`)                                      |
| `MAIL_USERNAME`                   | _(empty)_                       | SMTP username                                                              |
| `MAIL_PASSWORD`                   | _(empty)_                       | SMTP password                                                              |
| `MAIL_FROM`                       | `noreply@iqkv.com`              | Sender address                                                             |
| `MAIL_FROM_NAME`                  | `iQ Key Value`                  | Sender display name                                                        |
| `MAIL_REPLY_TO`                   | _(empty)_                       | Optional reply-to address                                                  |
| `APP_BASE_URL`                    | `http://localhost:3000`         | Frontend base URL (used in email links)                                    |
| `DEFAULT_BILLING_EMAIL`           | _(empty)_                       | Fallback billing contact for single-tenant mode                            |
| `GRACE_PERIOD_DAYS`               | `15`                            | Days a `past_due` renewal keeps access before suspension                   |
| `MAX_PAYMENT_RETRIES`             | `5`                             | Payment retry attempts tracked during the grace period                     |
| `LIQUIBASE_CONTEXTS`              | _(empty)_                       | Liquibase contexts (set `demo` on local/sit/uat to load demo seed data)    |
| `IAM_SERVICE_URL`                 | `http://foundation-iam-service` | IAM base URL — usage reconciliation pulls `platform.members` from it       |

Copy `.env.example` to `.env.local` (or `.env.uat` / `.env.prd`) and fill in production values.

## Maven Commands

```bash
# Build and test (skip Checkstyle during development)
./mvnw clean verify -Dcheckstyle.skip=true

# Run tests only
./mvnw test -Dcheckstyle.skip=true

# Explicit Checkstyle check
./mvnw checkstyle:check

# Coverage report → target/site/jacoco/index.html
./mvnw jacoco:report

# Production build
./mvnw clean package -Pproduction
```

## Docker

```bash
# Build image
docker build -t iqkv/foundation-billing-service:latest .

# Run full stack (Billing Service + IAM Service + Infrastructure)
docker compose -f compose.container.yaml up -d
```

The Dockerfile uses a multi-stage build: Maven compiles in `eclipse-temurin:25-jdk-alpine`, the runtime stage uses `eclipse-temurin:25-jre-alpine` with a non-root `appuser` and layered JAR extraction for optimal cache reuse.

Note: The root `compose.yaml` is for development purposes only and is self-contained. It starts all required external services (PostgreSQL with pre-initialized `billing` and `iam` databases, RabbitMQ, MailHog, and the IAM Service) but excludes the Billing Service itself, which should be run locally in your IDE for a better development experience.

## Monitoring

| Endpoint                   | Description                 |
| -------------------------- | --------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes |
| `GET /actuator/metrics`    | Application metrics         |
| `GET /actuator/prometheus` | Prometheus scrape endpoint  |
| `GET /swagger-ui.html`     | API documentation           |

The service is instrumented with custom business metrics:

- **Revenue & Payments**: `billing_revenue_total`, `billing_payments_total` (success/failure)
- **Subscriptions**: `billing_subscriptions_active_count` (gauge), `billing_subscriptions_total` (lifecycle), `billing_subscription_updates_total` (plan/quantity changes), `billing_seat_adjustments_total` (per-seat changes)
- **Checkout**: `billing_checkout_sessions_total`
- **Refunds**: `billing_refunds_issued_total`
- **Webhook Health**: `billing_webhooks_total`, `billing_webhooks_processing_duration_seconds`, `billing_webhooks_errors_total`
- **System Health**: `billing_emails_sent_total`, `billing_entitlements_check_total`

A Grafana dashboard (`docker/grafana/provisioning/dashboards/BillingService.json`) is provided to visualize these KPIs alongside standard JVM metrics.

## Project Structure

```
src/main/java/com/iqkv/foundation/billingservice/
├── gateway/            # Payment gateway abstraction (Strategy pattern + Hexagonal Architecture)
│   ├── port/           # PaymentGatewayPort interface
│   ├── event/          # Gateway-agnostic webhook event models
│   ├── command/        # Gateway-agnostic command models
│   └── adapter/        # Gateway implementations
│       ├── stripe/     # Stripe implementation of PaymentGatewayPort
│       └── lemon-squeezy/ # Lemon Squeezy implementation of PaymentGatewayPort
├── plan/               # Plan catalog (config-driven, read-only) — registry, eligibility policy, scope validation
├── subscription/       # Subscription cache, subject resolution, entitlement evaluation, entitlements endpoint
├── settings/           # Tenant billing settings (contact email, tax ID, external customer ID)
├── userbilling/        # Per-user billing settings (user-scoped subscriptions in all rollout modes)
├── webhook/            # Webhook ingestion, idempotent gateway-agnostic processing, event log
├── usage/              # Resource consumption metering (metric catalog, ingest ledger, reconciliation)
├── tenancy/            # Tenant context extraction from X-Tenant-ID header
├── shared/             # Common exceptions, utilities
└── infrastructure/     # Spring config, security, MyBatis, RabbitMQ setup
```

## License

This project is licensed under the Apache License. See the [LICENSE](LICENSE) file for details.

## Contributing

Please read our [Contributing Guidelines](.github/CONTRIBUTING.md) and [Code of Conduct](.github/CODE_OF_CONDUCT.md).

> See [AGENTS.md](AGENTS.md) for repository structure, DDD patterns, and agent guidelines.
