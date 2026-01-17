# Architecture Overview

## System Design

The Payment Gateway is built on a microservices-inspired architecture with async job processing.

```
┌─────────────────────────────────────────────────────────┐
│                    Merchant Applications                 │
│         (Website + Checkout SDK + Dashboard)             │
└──────────────────────┬──────────────────────────────────┘
                       │
        ┌──────────────┼──────────────┐
        │              │              │
        ▼              ▼              ▼
   ┌────────┐    ┌────────┐    ┌─────────┐
   │ Checkout│   │API     │    │Dashboard│
   │ Widget  │   │Server  │    │(Port 3001)
   │(Port 3001)  │(Port 8000)  │(Port 3000)
   └────────┘    └───┬────┘    └─────────┘
                     │
        ┌────────────┼────────────┐
        │            │            │
        ▼            ▼            ▼
   ┌────────────────────────────────────┐
   │   Payment Processing Layer          │
   │  ┌──────────────────────────────┐  │
   │  │   Spring Boot Application    │  │
   │  │  - Payment API Handlers      │  │
   │  │  - Refund Processing         │  │
   │  │  - Webhook Management        │  │
   │  └──────────────────────────────┘  │
   └─┬──────────────────────────────────┘
     │
     ├──────────────┬──────────────┐
     │              │              │
     ▼              ▼              ▼
┌────────────┐ ┌─────────┐ ┌──────────────┐
│ PostgreSQL │ │ Redis   │ │ Worker Pool  │
│ Database   │ │ Job     │ │ (Background  │
│            │ │ Queue   │ │  Processing) │
└────────────┘ └─────────┘ └──────────────┘
```

## Components

### 1. Frontend Services

#### Checkout Widget (Port 3001)
- React-based payment form
- Embeddable iframe modal
- Cross-origin communication via postMessage
- Webpack bundled as checkout.js

#### Dashboard (Port 3000)
- Merchant management interface
- Webhook configuration
- API documentation
- Webhook log viewer

### 2. Backend API (Port 8000)

Spring Boot application providing REST endpoints:

- **Payment Endpoints**
  - `POST /api/v1/payments` - Create payment
  - `POST /api/v1/payments/{id}/capture` - Capture payment

- **Refund Endpoints**
  - `POST /api/v1/payments/{payment_id}/refunds` - Create refund
  - `GET /api/v1/refunds/{refund_id}` - Get refund

- **Webhook Endpoints**
  - `GET /api/v1/webhooks` - List webhook logs
  - `POST /api/v1/webhooks/{id}/retry` - Retry webhook

- **Test Endpoints**
  - `GET /api/v1/test/jobs/status` - Job queue statistics

### 3. Data Storage

#### PostgreSQL Database
- Tables: merchants, orders, payments, refunds, webhook_logs, idempotency_keys
- Indexes on frequently queried columns
- Flyway migrations for schema versioning

#### Redis
- Job queue storage
- Session data
- Cache layer (future)

### 4. Background Workers

Three specialized workers process jobs asynchronously:

1. **PaymentWorker**
   - Processes payment transactions
   - Simulates payment gateway interaction
   - Updates payment status
   - Emits webhooks on completion

2. **WebhookWorker**
   - Delivers webhooks to merchant endpoints
   - Handles HTTP requests with timeout
   - Logs delivery attempts
   - Schedules retries on failure

3. **RefundWorker**
   - Processes refund requests
   - Validates refund eligibility
   - Updates refund status
   - Emits refund webhooks

## Data Flow

### Payment Creation Flow

```
1. Merchant calls: POST /api/v1/payments
   ├─ Request includes: order_id, method, amount
   └─ Validates API credentials

2. API Server:
   ├─ Validates request format
   ├─ Creates Payment record (status: pending)
   ├─ Enqueues ProcessPaymentJob to Redis
   ├─ Emits payment.created webhook
   └─ Returns 201 with payment details (status: pending)

3. PaymentWorker (Background):
   ├─ Retrieves payment from database
   ├─ Simulates processing delay (5-10 sec)
   ├─ Determines outcome (success/failure)
   ├─ Updates payment status
   ├─ Enqueues DeliverWebhookJob
   └─ Updates payment record

4. WebhookWorker (Background):
   ├─ Retrieves merchant webhook configuration
   ├─ Generates HMAC-SHA256 signature
   ├─ Posts to merchant endpoint with signature
   ├─ Logs delivery attempt
   ├─ On failure, schedules retry
   └─ Updates webhook_logs status
```

### Webhook Retry Flow

```
1. WebhookWorker fails to deliver webhook
   ├─ Increments attempts counter
   ├─ Calculates next_retry_at
   └─ Sets status to "pending"

2. WebhookRetryScheduler (every 30 seconds):
   ├─ Queries database for pending webhooks
   ├─ Filters by next_retry_at <= now
   └─ Enqueues DeliverWebhookJob for each

3. Retry Attempts:
   ├─ Attempt 1: Immediate (0s)
   ├─ Attempt 2: 1 minute
   ├─ Attempt 3: 5 minutes
   ├─ Attempt 4: 30 minutes
   ├─ Attempt 5: 2 hours
   └─ After 5 failed: status = "failed"

4. Manual Retry:
   ├─ Merchant clicks "Retry" in dashboard
   ├─ API sets status = "pending", attempts = 0
   └─ Webhook enqueued again
```

## Key Design Patterns

### 1. Idempotency

Prevent duplicate payments from network retries:

```
Request Header: Idempotency-Key: unique_request_id
└─ Check idempotency_keys table
   ├─ If found and not expired: return cached response
   ├─ If expired: delete and process new request
   └─ If not found: process and cache response (24hr expiry)
```

### 2. Event-Driven Architecture

Webhooks emit at key lifecycle points:

```
payment.created → payment.pending → {success|failed}
  ↓               ↓                  ↓
webhook_logs  webhook_logs      webhook_logs (enqueued)
              → DeliverWebhookJob
```

### 3. Job Queue Pattern

Redis-based job queue with worker processing:

```
API Server → enqueueJob(jobData) → Redis Queue
                                        ↓
                                  Worker Reads
                                        ↓
                                  Process Job
                                        ↓
                                  Update DB
```

### 4. Exponential Backoff

Retries follow exponential intervals to prevent thundering herd:

```
Attempt 1: 0s
Attempt 2: 1m = 60s
Attempt 3: 5m = 300s (5x from attempt 1)
Attempt 4: 30m = 1800s (6x from attempt 2)
Attempt 5: 2h = 7200s (4x from attempt 3)
```

## Security Considerations

### Authentication
- API Key + Secret validation on every request
- Credentials in request headers
- Test merchants pre-configured

### Webhook Security
- HMAC-SHA256 signatures on all webhooks
- Merchant webhook secrets stored securely
- Signature verification required on merchant side

### Idempotency
- Request deduplication prevents duplicate charges
- 24-hour key expiry

### Data Protection
- PostgreSQL encryption at rest (configurable)
- Redis connections over TLS (production)
- Sensitive data fields masked in logs

## Scalability

### Horizontal Scaling

1. **API Servers**: Stateless, can scale behind load balancer
2. **Workers**: Can run multiple instances consuming from same Redis queue
3. **Database**: PostgreSQL with read replicas (future)
4. **Redis**: Redis cluster for high throughput (future)

### Optimization Strategies

1. **Database Indexes**
   - payment_id on refunds table
   - merchant_id on webhook_logs
   - status on webhook_logs
   - next_retry_at on webhook_logs

2. **Job Processing**
   - Batch webhook retries every 30 seconds
   - Process jobs in parallel across workers
   - Timeout on webhook deliveries (5 seconds)

3. **Connection Pooling**
   - HikariCP for database connections
   - Redis connection pooling
   - HTTP connection reuse

## Monitoring & Observability

### Logs
- Structured logging in JSON format
- Request/response logging
- Job execution logging
- Webhook delivery logging

### Metrics (Future)
- Payment processing latency
- Webhook delivery success rate
- Queue depth
- Database connection pool usage

### Alerts (Future)
- High job queue depth
- Webhook delivery failures
- Database connection issues
- Worker process crashes

## Deployment

### Docker Compose (Development)
- All services in containers
- Automatic service discovery
- Health checks on all services

### Kubernetes (Production Ready)
- Separate deployments for API, Workers, Dashboard, Checkout
- StatefulSets for database/Redis (future)
- ConfigMaps for configuration
- Secrets for sensitive data

## Testing Strategy

### Unit Tests
- Service layer logic
- Repository queries
- Utility functions

### Integration Tests
- API endpoint testing
- Database operations
- Job processing workflow

### E2E Tests
- Payment creation to webhook delivery
- Refund flow
- Webhook retry mechanism

### Load Tests
- Job queue throughput
- Webhook delivery performance
- API request handling
