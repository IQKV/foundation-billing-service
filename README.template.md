# Foundation Billing Service 💳

Billing and subscription management microservice for the Key Value Platform. Provides a gateway-agnostic payment abstraction layer — handles tenant-to-customer mapping, plan catalog management, webhook ingestion, and lifecycle event publishing. No custom billing logic lives here.

## About

The Billing service owns the payment gateway integration layer for the platform:

- **Automatic customer provisioning** — listens for the `tenant.created` event on RabbitMQ and creates a payment gateway customer per tenant; the `external_customer_id` is stored in `billing_settings`. `tenant.provisioned` triggers the activation email; `user.removed` / `user.deleted` clear the billing profile owner reference
- **Multi-gateway strategy** — `PaymentGatewayPort` interface (Strategy pattern + Hexagonal Architecture) decouples business logic from gateway SDKs; Stripe and Lemon Squeezy are implemented, additional gateways are reserved
- **Plan catalog** — plan definitions with typed `PlanEntitlement` (scoped to `MULTI_TENANT` or `SINGLE_TENANT` mode); quota fields (`maxUsers`, `maxProjects`) are typed `int` fields; `trialPeriodDays` to define free trial length in days (0 means no trial); display features (e.g. `priority_support`) are held in an extensible `Map<String, PlanFeature>` keyed by feature code — adding a new feature requires only a YAML change. Each plan carries a `pricingModel` field — `FLAT` (fixed price per period, default), `PER_SEAT` (price multiplied by seat count; `maxUsers` acts as the seat ceiling; checkout validates and routes quantity automatically), or `METERED` (usage-based billing). METERED plans have an optional `metering` config including `metricName`, `externalMeterId` (e.g., Stripe Meter ID), `aggregationType` (SUM/LAST/MAX/PER_SEAT), and tier configuration. `BillingSeedRunner` synchronizes plans with the active payment gateway catalog (external Product and Price ID creation) at application startup. Plan management is config-driven — there is no REST API for creating, updating, or deactivating plans. The static feature registry is loaded into the in-memory `PlanFeatureRegistry` at startup and served via a public internal endpoint for gateway and downstream service caching; **entitlement evaluation is tightly coupled with plan features** — the entitlements endpoint returns complete feature data enabling client-side access control; `PlanEligibilityPolicy` validates scope against active rollout mode
- **Billing settings** — each tenant has a 1:1 `billing_settings` record that is the single source of truth for payment gateway customer metadata; decoupled from IAM users by design
- **Billing email** — a separate `billing_email` field allows finance teams to receive invoices without a system account
- **Tax ID / VAT/GST** — stored in `billing_settings` for compliant B2B invoices
- **Webhook processing** — payment gateway webhooks are ingested and processed idempotently via a gateway-agnostic orchestrator; duplicate delivery is safe; webhook logs capture tenant context and are queryable via admin API
- **Lifecycle events** — publishes `subscription.created`, `subscription.updated`, `subscription.cancelled`, `subscription.grace_period_ended`, `invoice.paid`, `invoice.created`, `invoice.finalized`, `invoice.updated`, `payment.failed`, and `refund.created` to the platform event bus
- **Grace period & payment retries** — `past_due` subscriptions get a configurable grace window (`GRACE_PERIOD_DAYS`, default 15); a daily ShedLock job publishes `subscription.grace_period_ended` and suspends access once it lapses
- **Resource consumption metering** — folds neutral `usage.reported` statements (from IAM) into an append-only ledger and materialized running totals; ingestion is idempotent and drops unregistered metrics. Metrics are registered in `iqkv.usage.metrics`; gauge metrics are reconciled hourly against the owning service's internal `UsageSnapshotProvider` endpoint to repair drift. Services that report over REST rather than the bus can POST to the internal `/api/v1/billing/internal/usage/report` fallback
- **Observability** — instrumented with Micrometer for Prometheus metrics; includes a custom Grafana dashboard for business KPIs (revenue, subscriptions, webhook health)
- **Email notifications** — publishes `notification.billing.email` events for async delivery by the notification service
- **Subject-aware subscriptions** — `subjectType` (`TENANT` | `USER`) and `subjectKey` support both multi-tenant and single-tenant entitlement evaluation

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Lifecycle Events & Email Notifications](./docs/lifecycle-events.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

## API

Base path: `/api/v1/billing`

### Billing Settings — `/api/v1/billing/settings`

| Method  | Path                           | Auth                                       | Description                                        |
| ------- | ------------------------------ | ------------------------------------------ | -------------------------------------------------- |
| `GET`   | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Get billing settings (contact email, tax ID, etc.) |
| `POST`  | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Create billing settings for a tenant               |
| `PATCH` | `/settings/{tenantKey}`        | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Update billing settings (syncs to payment gateway) |
| `POST`  | `/settings/{tenantKey}/portal` | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Create a payment gateway Customer Portal session   |

### User Billing Settings — `/api/v1/billing/user-settings`

User-scoped billing settings (the caller is resolved from the JWT `user_id` claim). Active in all rollout modes: these back user-scoped subscriptions in `SINGLE_TENANT` mode and personal (organization-less) subscriptions in `MULTI_TENANT` mode.

| Method  | Path                    | Auth | Description                                        |
| ------- | ----------------------- | ---- | -------------------------------------------------- |
| `GET`   | `/user-settings`        | JWT  | Get billing settings for the authenticated user    |
| `POST`  | `/user-settings`        | JWT  | Create billing settings for the authenticated user |
| `PATCH` | `/user-settings`        | JWT  | Partially update the authenticated user's settings |
| `POST`  | `/user-settings/portal` | JWT  | Create a payment gateway Customer Portal session   |

### Billing Settings (platform admin) — `/api/v1/billing/admin/tenants/{tenantKey}/billing-settings`

| Method   | Path                                          | Auth                 | Description                          |
| -------- | --------------------------------------------- | -------------------- | ------------------------------------ |
| `GET`    | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Get billing settings for a tenant    |
| `POST`   | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Create billing settings for a tenant |
| `PUT`    | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Replace billing settings             |
| `PATCH`  | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Partially update billing settings    |
| `DELETE` | `/admin/tenants/{tenantKey}/billing-settings` | JWT `PLATFORM_ADMIN` | Delete billing settings              |

### Subscriptions — `/api/v1/billing/subscriptions`

| Method  | Path                                                | Auth                                                | Description                                       |
| ------- | --------------------------------------------------- | --------------------------------------------------- | ------------------------------------------------- |
| `GET`   | `/subscriptions/{tenantKey}/active`                 | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Get active subscription for tenant                |
| `GET`   | `/subscriptions/{tenantKey}`                        | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID`          | Get all subscriptions for tenant                  |
| `POST`  | `/subscriptions/{tenantKey}/checkout`               | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID`          | Create a Checkout Session for the tenant          |
| `POST`  | `/subscriptions/me/checkout`                        | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Create a Checkout Session for the current subject |
| `POST`  | `/subscriptions/{tenantKey}/{subscriptionId}`       | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID`          | Update an existing subscription                   |
| `PATCH` | `/subscriptions/{tenantKey}/{subscriptionId}/seats` | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID`          | Adjust seat count (PER_SEAT plans only)           |
| `GET`   | `/subscriptions/me/active`                          | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Get active subscription for current subject       |
| `GET`   | `/subscriptions/me`                                 | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Get all subscriptions for current subject         |

> `/subscriptions/me/checkout` is self-service for any member when the subject is user-scoped (personal subscription); tenant-scoped checkouts still require `TENANT_OWNER` or `ADMIN`.

### Payments — `/api/v1/billing/payments`

| Method | Path                            | Auth                                       | Description                             |
| ------ | ------------------------------- | ------------------------------------------ | --------------------------------------- |
| `POST` | `/payments/{tenantKey}/refund`  | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Create a refund for a tenant            |
| `GET`  | `/payments/{tenantKey}/refunds` | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | List refunds for a tenant               |
| `POST` | `/payments/me/refund`           | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | Create a refund for the current subject |
| `GET`  | `/payments/me/refunds`          | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID` | List refunds for the current subject    |

> Subscription data is a local cache — no gateway round-trips on read. Subject resolves to tenant (multi-tenant) or user (single-tenant) based on `ROLLOUT_MODE`.

### Subscriptions (platform admin) — `/api/v1/billing/admin/subscriptions`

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

### Refunds (platform admin) — `/api/v1/billing/admin/refunds`

| Method | Path                  | Auth                 | Description                            |
| ------ | --------------------- | -------------------- | -------------------------------------- |
| `GET`  | `/admin/refunds`      | JWT `PLATFORM_ADMIN` | List all refunds (paginated, filtered) |
| `GET`  | `/admin/refunds/{id}` | JWT `PLATFORM_ADMIN` | Get refund by ID                       |

### Gateway Configuration (platform admin) — `/api/v1/billing/admin/gateway`

| Method | Path             | Auth                 | Description                              |
| ------ | ---------------- | -------------------- | ---------------------------------------- |
| `GET`  | `/admin/gateway` | JWT `PLATFORM_ADMIN` | Get active payment gateway configuration |

### Plan Catalog — `/api/v1/billing/plans`

| Method | Path                | Auth                    | Description           |
| ------ | ------------------- | ----------------------- | --------------------- |
| `GET`  | `/plans`            | JWT (any authenticated) | List all active plans |
| `GET`  | `/plans/{planCode}` | JWT (any authenticated) | Get plan by planCode  |

### Plan Catalog (platform admin) — `/api/v1/billing/admin/plans`

| Method | Path                      | Auth                 | Description                         |
| ------ | ------------------------- | -------------------- | ----------------------------------- |
| `GET`  | `/admin/plans`            | JWT `PLATFORM_ADMIN` | List all plans (including inactive) |
| `GET`  | `/admin/plans/{planCode}` | JWT `PLATFORM_ADMIN` | Get plan by planCode                |

> Plans are defined in `application.yml` under `iqkv.billing.plan-catalog.products` and synchronized with the active payment gateway at startup by `BillingSeedRunner`. There is no REST API for creating, updating, or deactivating plans — all catalog changes go through configuration and deployment.

### Entitlements — `/api/v1/billing/entitlements`

| Method | Path               | Auth                                                | Description                                                              |
| ------ | ------------------ | --------------------------------------------------- | ------------------------------------------------------------------------ |
| `GET`  | `/entitlements/me` | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Active plan, subscription status, and typed features for current subject |

**Entitlement evaluation is tightly coupled with plan features** — this endpoint serves as the primary integration point between billing and platform access control. The response includes complete `PlanEntitlement` data enabling downstream services to make fine-grained authorization decisions.

**Response Structure:**

```json
{
    "planCode": "pro-monthly",
    "status": "trialing",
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

When no active subscription exists it returns a synthetic free plan (`planCode: "free"`, `status: "active"`, `PlanEntitlement.NONE`) instead of `404`, so clients never have to handle a missing-entitlement case. Resolves subject by rollout mode.

### Usage — `/api/v1/billing/usage`

| Method | Path            | Auth                                                | Description                                                      |
| ------ | --------------- | --------------------------------------------------- | ---------------------------------------------------------------- |
| `GET`  | `/usage/me`     | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | Recorded running totals for every metric of the current subject  |
| `GET`  | `/usage/series` | JWT `TENANT_OWNER`/`ADMIN`/`MEMBER` + `X-Tenant-ID` | A metric's usage over time, bucketed by hour/day/week/month      |
| `GET`  | `/usage/report` | JWT `TENANT_OWNER`/`ADMIN` + `X-Tenant-ID`          | Paginated consumption report for the current subject             |

> The subject resolves the same way subscriptions do — tenant in multi-tenant mode, user in single-tenant mode. `/usage/series` sums counters per bucket and takes the peak level for gauges. Metrics are registered in `iqkv.usage.metrics` (`platform.members`).

### Usage Ingest (internal) — `/api/v1/billing/internal/usage`

| Method | Path                     | Auth | Description                                                         |
| ------ | ------------------------ | ---- | ------------------------------------------------------------------- |
| `POST` | `/internal/usage/report` | None | Ingest one `UsageReportedEvent` over REST — fallback for the bus    |

**Internal-network only, no authentication** — the payload is trusted exactly like a bus-delivered event. Ingestion is idempotent on `eventId`; duplicate reports and reports for unregistered metrics are accepted and dropped (uniform `202 Accepted`).

### Plan Catalog (internal) — `/api/v1/billing/internal/plans`

| Method | Path                     | Auth | Description                                                        |
| ------ | ------------------------ | ---- | ------------------------------------------------------------------ |
| `GET`  | `/internal/plans`        | None | Full plan feature catalog — used by gateway/service `PlanResolver` |
| `GET`  | `/internal/plans/public` | None | Full plan catalog details for public pricing pages                 |

**Public within internal network** — no authentication required since the response contains only non-sensitive plan feature data (same as any public pricing page). Not exposed via a public gateway route. `/internal/plans` is backed by the in-memory `PlanFeatureRegistry` and returns `[{ planCode, entitlement }]`; `/internal/plans/public` is derived from the config-driven plan catalog and returns the `PublicPlanEntry` shape below — no DB reads.

**Response Structure (`/internal/plans/public`):**

```json
[
    {
        "planCode": "basic-monthly",
        "displayName": "Basic Monthly",
        "description": "Entry-level plan for small teams.",
        "billingPeriod": "MONTHLY",
        "priceMinor": 1000,
        "currency": "USD",
        "scope": "TENANT",
        "active": true,
        "pricingModel": "FLAT",
        "entitlement": {
            "maxUsers": 5,
            "maxProjects": 3,
            "pricingModel": "FLAT",
            "features": {}
        }
    },
    {
        "planCode": "pro-monthly",
        "displayName": "Pro Monthly",
        "description": "Pro plan for larger teams with priority support.",
        "billingPeriod": "MONTHLY",
        "priceMinor": 3000,
        "currency": "USD",
        "scope": "TENANT",
        "active": true,
        "pricingModel": "FLAT",
        "entitlement": {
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
]
```

### Webhooks — `/api/v1/billing/webhooks`

| Method | Path                      | Auth                    | Description                                      |
| ------ | ------------------------- | ----------------------- | ------------------------------------------------ |
| `POST` | `/webhooks/stripe`        | Stripe signature        | Receive and process Stripe webhook events        |
| `POST` | `/webhooks/lemon-squeezy` | Lemon Squeezy signature | Receive and process Lemon Squeezy webhook events |

### Webhook Logs — `/api/v1/billing/webhook-logs`

| Method | Path                       | Auth                                  | Description                                      |
| ------ | -------------------------- | ------------------------------------- | ------------------------------------------------ |
| `GET`  | `/webhook-logs/me`         | JWT `TENANT_OWNER`, `ADMIN`, `MEMBER` | List webhook logs for current subject            |
| `GET`  | `/webhook-logs/me/{id}`    | JWT `TENANT_OWNER`, `ADMIN`, `MEMBER` | Get single webhook log by ID for current subject |
| `GET`  | `/admin/webhook-logs`      | JWT `PLATFORM_ADMIN`                  | List all webhook logs (paginated, filterable)    |
| `GET`  | `/admin/webhook-logs/{id}` | JWT `PLATFORM_ADMIN`                  | Get single webhook log entry by UUID             |

> Auth legend: `JWT` = valid Bearer token; `JWT ROLE` = JWT with that authority; `X-Tenant-ID` = 8-char tenantKey header; Stripe signature = `Stripe-Signature` header; Lemon Squeezy signature = `X-Signature` header (both verified against webhook secret).

## Events

### Consumed (from platform services via RabbitMQ)

| Routing Key                  | Trigger                    | Action                                                   |
| ---------------------------- | -------------------------- | -------------------------------------------------------- |
| `tenant.created`             | New tenant provisioned     | Create payment gateway customer + initial billing record |
| `tenant.provisioned`         | Tenant schema ready        | Send `SUBSCRIPTION_ACTIVATED` email to billing contact   |
| `tenant.provisioning_failed` | Tenant provisioning failed | No billing activation (billing settings kept for retry)  |
| `tenant.updated`             | Tenant metadata updated    | (reserved — no action)                                   |
| `tenant.suspended`           | Tenant suspended           | Send `ACCOUNT_SUSPENDED` email                           |
| `tenant.deleted`             | Tenant deleted             | Clean up billing records                                 |
| `user.removed`               | User removed from a tenant | Clear `profileOwnerId` on that tenant's billing settings |
| `user.deleted`               | User account deleted       | Clear `profileOwnerId` across all billing settings rows  |
| `usage.reported`             | Usage reported by a service | Fold into the idempotent usage ledger and running totals |

> The `iqkv.billing.tenant.events` queue binds the `tenant.#` wildcard, so all tenant lifecycle events are received; `tenant.created` additionally routes to the dedicated `iqkv.billing.tenant.provisioning` queue. `user.#` billing-relevant events arrive on `iqkv.billing.user.events`. Neutral usage statements from any service arrive on `iqkv.billing.usage.events`.

### Published (to RabbitMQ `iqkv.events` exchange)

| Routing Key                       | Trigger                                          |
| --------------------------------- | ------------------------------------------------ |
| `subscription.created`            | Gateway subscription created                     |
| `subscription.updated`            | Subscription plan, status, or seat count changed |
| `subscription.cancelled`          | Gateway subscription cancelled                   |
| `subscription.grace_period_ended` | Grace period lapsed — entitlement cut-off        |
| `invoice.paid`                    | Gateway invoice payment succeeded                |
| `invoice.created`                 | Gateway invoice created                          |
| `invoice.finalized`               | Gateway invoice finalized                        |
| `invoice.updated`                 | Gateway invoice updated                          |
| `payment.failed`                  | Gateway invoice payment failed                   |
| `refund.created`                  | Gateway refund created                           |
| `notification.billing.email`      | Any billing lifecycle change requiring email     |

### Email Notifications (async, via notification service)

| Type                     | Trigger                                                    |
| ------------------------ | ---------------------------------------------------------- |
| `SUBSCRIPTION_ACTIVATED` | New subscription or tenant provisioned                     |
| `SUBSCRIPTION_UPDATED`   | Plan or quantity changed                                   |
| `SUBSCRIPTION_CANCELLED` | Subscription cancelled                                     |
| `INVOICE_PAID`           | Payment succeeded                                          |
| `PAYMENT_FAILED`         | Payment failed                                             |
| `TRIAL_ENDING`           | Trial ends in 3 days (scheduled, 9 AM UTC)                 |
| `PAYMENT_OVERDUE`        | Payment past due (scheduled, 10 AM UTC)                    |
| `BILLING_UPDATED`        | Billing settings changed                                   |
| `ACCOUNT_SUSPENDED`      | Account suspended (tenant suspended or grace period ended) |
| `REFUND_CREATED`         | Refund processed                                           |

## Tech Stack

- Java 25 / Spring Boot 4.2
- MyBatis 3.x (no JPA) + PostgreSQL 17
- Liquibase for schema migrations
- RabbitMQ (event consumption and publishing, DLQ + retry)
- Stripe Java SDK + Lemon Squeezy adapters behind `PaymentGatewayPort` (`PAYMENT_GATEWAY_TYPE` selects the active one)
- ShedLock 7.x (trial-ending, overdue-payment, and grace-period expiry scheduled jobs)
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
# Edit .env.local — set STRIPE_SECRET_KEY and STRIPE_WEBHOOK_SECRET at minimum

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

| Variable                          | Default                         | Description                                                                 |
| --------------------------------- | ------------------------------- | --------------------------------------------------------------------------- |
| `PAYMENT_GATEWAY_TYPE`            | `STRIPE`                        | Active payment gateway adapter (`STRIPE` or `LEMON_SQUEEZY`)                |
| `ROLLOUT_MODE`                    | `MULTI_TENANT`                  | Platform mode: `MULTI_TENANT` or `SINGLE_TENANT`                            |
| `PLATFORM_WORKSPACE_KEY`          | `platform`                      | Tenant key of the hidden platform "personal workspace" (multi-tenant mode)  |
| `DB_HOST`                         | `localhost`                     | PostgreSQL host                                                             |
| `DB_PORT`                         | `5432`                          | PostgreSQL port                                                             |
| `DB_NAME`                         | `billingservice`                | Database name                                                               |
| `DB_USERNAME`                     | `svc_billing_dba`               | Database user                                                               |
| `DB_PASSWORD`                     | `svc_billing_dba`               | Database password                                                           |
| `RABBITMQ_HOST`                   | `localhost`                     | RabbitMQ host                                                               |
| `RABBITMQ_PORT`                   | `5672`                          | RabbitMQ AMQP port                                                          |
| `RABBITMQ_USERNAME`               | `svc_billing_rmq`               | RabbitMQ user                                                               |
| `RABBITMQ_PASSWORD`               | `svc_billing_rmq`               | RabbitMQ password                                                           |
| `MESSAGING_ENABLED`               | `true`                          | Toggle RabbitMQ consuming/publishing (set `false` for local dev)            |
| `STRIPE_SECRET_KEY`               | `sk_test_placeholder`           | Stripe secret key (required when `PAYMENT_GATEWAY_TYPE=STRIPE`)             |
| `STRIPE_WEBHOOK_SECRET`           | `whsec_placeholder`             | Stripe webhook signing secret                                               |
| `STRIPE_PORTAL_RETURN_URL`        | `http://localhost:3000/billing` | Stripe portal return URL                                                    |
| `LEMON_SQUEEZY_API_KEY`           | _(empty)_                       | Lemon Squeezy API key (required when `PAYMENT_GATEWAY_TYPE=LEMON_SQUEEZY`)  |
| `LEMON_SQUEEZY_WEBHOOK_SECRET`    | _(empty)_                       | Lemon Squeezy webhook signing secret                                        |
| `LEMON_SQUEEZY_STORE_ID`          | _(empty)_                       | Lemon Squeezy store ID (required when `PAYMENT_GATEWAY_TYPE=LEMON_SQUEEZY`) |
| `LEMON_SQUEEZY_PORTAL_RETURN_URL` | `http://localhost:3000/billing` | Lemon Squeezy portal return URL                                             |
| `JWT_JWKS_URI`                    | _(empty)_                       | IAM JWKS URI for dynamic key fetch/rotation (preferred in K8s)              |
| `JWT_PUBLIC_KEY_PATH`             | `classpath:keys/public.pem`     | RS256 public key fallback (used when `JWT_JWKS_URI` is unset)               |
| `MAIL_PROVIDER`                   | `smtp`                          | Email transport: `smtp` or `resend`                                         |
| `RESEND_API_KEY`                  | _(empty)_                       | Resend API key (required when `MAIL_PROVIDER=resend`)                       |
| `MAIL_HOST`                       | `localhost`                     | SMTP host                                                                   |
| `MAIL_PORT`                       | `587`                           | SMTP port (local MailHog uses `1025`)                                       |
| `MAIL_USERNAME`                   | _(empty)_                       | SMTP username                                                               |
| `MAIL_PASSWORD`                   | _(empty)_                       | SMTP password                                                               |
| `MAIL_FROM`                       | `noreply@iqkv.com`              | Sender address                                                              |
| `MAIL_FROM_NAME`                  | `iQ Key Value`                  | Sender display name                                                         |
| `MAIL_REPLY_TO`                   | _(empty)_                       | Optional reply-to address                                                   |
| `APP_BASE_URL`                    | `http://localhost:3000`         | Frontend base URL (used in email links)                                     |
| `DEFAULT_BILLING_EMAIL`           | _(empty)_                       | Fallback billing contact for single-tenant mode                             |
| `GRACE_PERIOD_DAYS`               | `15`                            | Days a `past_due` renewal keeps access before suspension                    |
| `MAX_PAYMENT_RETRIES`             | `5`                             | Gateway payment retry attempts tracked during the grace period              |
| `LIQUIBASE_CONTEXTS`              | _(empty)_                       | Liquibase contexts (set `demo` on local/sit/uat to load demo seed data)     |
| `IAM_SERVICE_URL`                 | `http://foundation-iam-service` | IAM base URL — usage reconciliation pulls `platform.members` from it        |

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd` and fill in values per environment.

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
│   ├── event/          # Gateway-agnostic webhook event models (sealed interface)
│   ├── command/        # Gateway-agnostic command models
│   └── adapter/        # Gateway implementations
│       ├── stripe/     # Stripe implementation of PaymentGatewayPort
│       └── lemon-squeezy/ # Lemon Squeezy implementation of PaymentGatewayPort
├── plan/               # Plan catalog (config-driven, read-only) — registry, eligibility policy, scope validation
├── subscription/       # Subscription queries, subject resolution, entitlement evaluation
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

---

## 🧩 Boilerplate Architecture

- **Persistence**: MyBatis with XML mappers + PostgreSQL; Liquibase manages schema migrations; `subscriptions` table carries `subject_type` (`TENANT` | `USER`) and `subject_key` for mode-aware entitlement evaluation; `user_billing_settings` backs user-scoped subscriptions in all rollout modes (personal subscriptions in multi-tenant, all subscriptions in single-tenant)
- **Messaging**: RabbitMQ consumers for tenant lifecycle events (`TENANT_CREATED`, `TENANT_PROVISIONED`, `TENANT_PROVISIONING_FAILED`, `TENANT_UPDATED`, `TENANT_SUSPENDED`, `TENANT_DELETED`) and user lifecycle events (`USER_REMOVED`, `USER_DELETED`); publishes `subscription.created`, `subscription.updated`, `subscription.cancelled`, `subscription.grace_period_ended`, `invoice.*`, `payment.failed`, `refund.created`, and `notification.billing.email`; queues are `iqkv.billing.tenant.provisioning`, `iqkv.billing.tenant.events`, `iqkv.billing.user.events`, `iqkv.billing.notifications` with DLQ + 24h TTL + bounded retry; `ownerEmail` in `TENANT_CREATED` is optional — `BillingContactResolver` applies a fallback chain (event → `DEFAULT_BILLING_EMAIL` → null)
- **Resource consumption metering**: neutral `usage.reported` statements from any domain service (IAM) are folded into an append-only `usage_event` ledger plus a materialized `usage_current` running total; ingestion is idempotent on `eventId` and drops metrics not registered in `iqkv.usage.metrics` (seeded into the `usage_metric` catalog by `UsageMetricSeeder` at startup); gauge metrics are reconciled hourly against the owning service's `UsageSnapshotProvider` endpoint (`iqkv.usage.providers`) so missed or mis-applied deltas self-correct; services without the bus can POST a single statement to the internal `/api/v1/billing/internal/usage/report` fallback
- **Security**: Spring Security + JWT RS256 validation (tokens issued by IAM, validated locally via public key)
- **Platform rollout mode**: Controlled via `ROLLOUT_MODE` (`MULTI_TENANT` | `SINGLE_TENANT`); must be identical across IAM, Billing, and Gateway; `SubscriptionSubjectResolver` selects `TENANT` or `USER` subject scope based on active mode; service fails readiness on invalid/missing mode
- **Single-tenant mode**: `UserBillingSettingsServiceImpl` handles per-user billing settings; `SingleTenantSubscriptionSubjectResolver` scopes subscriptions to `subject_type=USER`; `BillingContactResolver` uses `DEFAULT_BILLING_EMAIL` fallback when `ownerEmail` is absent
- **Payment gateway abstraction**: Strategy pattern via `PaymentGatewayPort` — `getGatewayType`, `createCustomer`, `createCheckoutSession`, `updateSubscription`, `cancelSubscription`, `pauseSubscription`, `reactivateSubscription`, `createRefund`, `syncProduct`, `verifyAndParseWebhookEvent`, `createPortalSession`, and `reportUsage`; `StripeGatewayAdapter` and `LemonSqueezyGatewayAdapter` are the gateway SDK consumers (each activated by `@ConditionalOnGateway`); `WebhookProcessingService` operates entirely on gateway-agnostic `GatewayWebhookEvent` sealed types; active gateway selected via `PAYMENT_GATEWAY_TYPE` env var (`/admin/gateway` exposes it read-only)
- **Plan catalog**: Config-driven only (`iqkv.billing.plan-catalog.products` in YAML; persisted to the `plan_catalog` table; `PLATFORM_ADMIN` required for the admin catalogue, any authenticated caller for active plans). `PlanEntitlement` holds typed quota fields (`maxUsers`, `maxProjects`), a `pricingModel` field, and an extensible `Map<String, PlanFeature>` keyed by feature code (e.g. `priority_support`). Each `PlanFeature` carries `code`, `title`, `value`, and `description` — adding a new feature requires only a YAML change, no recompilation. Each plan carries a `pricingModel` field (`FLAT`, `PER_SEAT`, or `METERED`); `FLAT` is the default. For `PER_SEAT` plans, `SubscriptionService.resolveEffectiveQuantity` routes the correct gateway line-item quantity at checkout and `validateSeatCount` enforces the `maxUsers` ceiling before the gateway call. For `METERED` plans, an optional `metering` config can be provided including `metricName`, `externalMeterId` (e.g., Stripe Meter ID), `aggregationType` (SUM/LAST/MAX/PER_SEAT), and tier configuration. `BillingSeedRunner` serializes features, `pricingModel`, and metering config to the database on startup and synchronizes plans with the active payment gateway (external Product and Price ID creation). There is no REST API for creating, updating, or deactivating plans — all catalog changes go through configuration and deployment. `PlanFeatureRegistry` holds an in-memory `planCode → PlanEntitlement` map used for zero-latency entitlement evaluation and the internal plans endpoint (`/internal/plans`); **entitlement evaluation is tightly coupled with plan features** — the entitlements endpoint (`/entitlements/me`) returns complete feature data enabling fine-grained access control decisions; `PlanEligibilityPolicy` validates plan scope against active rollout mode; deactivation is a soft-delete managed via config change and redeployment
- **Observability**: Micrometer + Prometheus; structured JSON logging with Logstash encoder; health probes for Kubernetes
- **GitHub Integration**: Issue templates, labels, Dependabot, and CI workflows
- **Quality Tools**: Checkstyle, JaCoCo (90% gate), ArchUnit, commit convention enforcement

> See [AGENTS.md](AGENTS.md) for repository structure, DDD patterns, and agent guidelines.
