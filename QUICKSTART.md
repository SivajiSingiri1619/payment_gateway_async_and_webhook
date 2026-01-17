# Quick Start Guide

Get the Payment Gateway running in 5 minutes!

## Prerequisites

- Docker & Docker Compose (20.10+)
- Git
- curl or Postman (for testing)

## Step 1: Start All Services (30 seconds)

```bash
cd c:\Users\SIVAJI\Desktop\payment_gateway_async_and_webhook
docker-compose up -d
```

**What's starting:**
- PostgreSQL (port 5432) - Payment data storage
- Redis (port 6379) - Job queue
- API Server (port 8000) - Payment gateway API
- Background Worker (port 9000) - Job processing
- Dashboard (port 3000) - Admin interface
- Checkout (port 3001) - Payment form

## Step 2: Wait for Services (30 seconds)

```bash
# Check status
docker-compose ps

# Look for "healthy" status on postgres and redis
```

## Step 3: Test Create Payment (20 seconds)

```bash
curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_test_'$(date +%s)'",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 50000
  }'
```

**Expected Response:**
```json
{
  "id": "pay_xyz123",
  "order_id": "order_test_1234567890",
  "amount": 50000,
  "status": "pending",
  "created_at": "2024-01-15T10:30:00Z"
}
```

Copy the `id` for next step.

## Step 4: Wait for Payment Processing (5-10 seconds)

The job worker automatically processes the payment in background:
- Payment changes from `pending` → `success` (90% UPI, 95% card)
- Webhook is automatically queued for delivery
- Dashboard logs the transaction

## Step 5: Check Webhook Delivery

```bash
curl "http://localhost:8000/api/v1/webhooks?limit=5" \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789"
```

**Expected Response:**
```json
{
  "data": [
    {
      "event": "payment.success",
      "status": "success",
      "attempts": 1,
      "response_code": 200
    }
  ]
}
```

## Step 6: Open Dashboard

Visit: http://localhost:3000

**What you can do:**
- Configure webhook URL
- View webhook logs in real-time
- Retry failed webhooks
- View API documentation

## Step 7: Test SDK (Optional)

Visit: http://localhost:3001

**Includes:**
- Test payment form
- SDK configuration
- Modal payment flow

---

## Common Commands

### View logs
```bash
docker-compose logs -f api      # API logs
docker-compose logs -f worker   # Worker logs
docker-compose logs -f postgres # Database logs
```

### Stop services
```bash
docker-compose down
```

### Database access
```bash
docker exec -it payment_gateway_async_and_webhook_postgres_1 \
  psql -U postgres -d payment_gateway

# Then run:
SELECT id, status, amount FROM payments ORDER BY created_at DESC LIMIT 5;
```

### Redis access
```bash
docker exec -it payment_gateway_async_and_webhook_redis_1 redis-cli

# Then run:
KEYS payment*
```

---

## Test Credentials

| Item | Value |
|------|-------|
| API Key | key_test_abc123 |
| API Secret | secret_test_xyz789 |
| Webhook Secret | whsec_test_abc123 |
| Test Merchant Email | test@example.com |

---

## Test Scenarios

### Test 1: UPI Payment (Quick)
```bash
curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_upi_'$(date +%s)'",
    "method": "upi",
    "vpa": "user@paytm",
    "amount": 50000
  }'
```

### Test 2: Card Payment
```bash
curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_card_'$(date +%s)'",
    "method": "card",
    "card_number": "4111111111111111",
    "card_expiry": "12/25",
    "card_cvv": "123",
    "amount": 100000
  }'
```

### Test 3: Refund
```bash
# First, create payment and get pay_id from response

# Then create refund
curl -X POST http://localhost:8000/api/v1/payments/PAY_ID/refunds \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 25000,
    "reason": "Customer requested"
  }'
```

### Test 4: Idempotency
```bash
# Use same Idempotency-Key twice

KEY="unique_key_$(date +%s%N)"

curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_idem_1",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 30000
  }' > response1.json

# Repeat same request with same KEY
curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_idem_1",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 30000
  }' > response2.json

# Compare IDs - should be identical
jq .id response1.json
jq .id response2.json
```

---

## Troubleshooting

### Services not starting?
```bash
# Check Docker
docker ps

# Check syntax
docker-compose config

# View logs
docker-compose logs postgres
docker-compose logs redis
```

### Cannot connect to API?
```bash
# API might still be starting
sleep 10

# Check logs
docker-compose logs api

# Test with health endpoint
curl http://localhost:8000/actuator/health
```

### Webhooks not working?
```bash
# Check webhook logs
docker-compose logs worker | grep -i webhook

# View database logs
curl "http://localhost:8000/api/v1/webhooks?limit=10" \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789"
```

---

## Next Steps

1. ✅ Verify payment creation works
2. ✅ Check webhook delivery
3. ✅ Test refund functionality
4. ✅ Review dashboard at http://localhost:3000
5. 📖 Read [FINAL_DELIVERY.md](FINAL_DELIVERY.md) for comprehensive guide
6. 📖 Read [docs/WEBHOOK_INTEGRATION.md](docs/WEBHOOK_INTEGRATION.md) for webhook details
7. 📖 Read [docs/SDK_INTEGRATION.md](docs/SDK_INTEGRATION.md) for SDK usage

---

## Documentation

- **[README.md](README.md)** - Project overview
- **[FINAL_DELIVERY.md](FINAL_DELIVERY.md)** - Complete delivery document
- **[docs/WEBHOOK_INTEGRATION.md](docs/WEBHOOK_INTEGRATION.md)** - Webhook guide
- **[docs/SDK_INTEGRATION.md](docs/SDK_INTEGRATION.md)** - SDK guide
- **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** - System design

---

## Performance Tips

- Test Mode: Uses TEST_PROCESSING_DELAY (1s instead of 5-10s)
- Job Queue: Visible via `/api/v1/test/jobs/status`
- Database: Indexed for fast queries
- Redis: Pipelined for efficient job processing

---

**Time to first payment: ~2 minutes** ⚡

---

*Ready to test? Start with Step 1 above!*
