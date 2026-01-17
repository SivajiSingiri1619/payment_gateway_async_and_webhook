# Payment Gateway - Asynchronous Processing & Webhooks

Production-ready payment gateway system with asynchronous job processing, webhook delivery, embeddable SDK, and refund management.

## Features

### Core Features
- ✅ **Asynchronous Payment Processing** - Redis-based job queues with worker services
- ✅ **Webhook System** - Event-driven architecture with HMAC signature verification
- ✅ **Automatic Retry Logic** - 5 attempts with exponential backoff
- ✅ **Embeddable JavaScript SDK** - Modal/iframe integration without redirects
- ✅ **Refund Management** - Full and partial refund support
- ✅ **Idempotency Keys** - Prevent duplicate charges on network retries
- ✅ **Enhanced Dashboard** - Webhook configuration, logs, and API documentation

### Technologies
- **Backend**: Java Spring Boot 2.7, PostgreSQL, Redis
- **Job Queue**: Redis + Rqueue (Java Bull alternative)
- **Frontend**: React.js
- **Docker**: Multi-container orchestration

## Project Structure

```
payment_gateway_async_and_webhook/
├── backend/                          # Java Spring Boot API
│   ├── src/main/java/com/gateway/
│   │   ├── entities/                # Database entities
│   │   ├── repositories/            # Data access layer
│   │   ├── services/                # Business logic
│   │   ├── controllers/             # REST endpoints
│   │   ├── workers/                 # Background job workers
│   │   └── jobs/                    # Job definitions
│   ├── src/main/resources/
│   │   ├── application.yml          # Configuration
│   │   └── db/migration/            # Database migrations
│   ├── pom.xml                      # Maven dependencies
│   ├── Dockerfile                   # API container
│   └── Dockerfile.worker            # Worker container
├── dashboard/                        # React dashboard
│   ├── src/pages/
│   │   ├── WebhookConfig.jsx       # Webhook management
│   │   └── ApiDocs.jsx             # API documentation
│   ├── package.json
│   └── Dockerfile
├── checkout-widget/                 # Embeddable SDK
│   ├── src/sdk/
│   │   ├── PaymentGateway.js       # SDK main class
│   │   ├── modal.js                # Modal utilities
│   │   └── styles.css              # Styles
│   ├── webpack.config.js           # Bundling configuration
│   ├── package.json
│   └── Dockerfile
├── docker-compose.yml               # Multi-container setup
└── README.md

```

## Database Schema

### Key Tables
- **merchants** - Merchant accounts with webhook credentials
- **orders** - Customer orders
- **payments** - Payment transactions
- **refunds** - Refund requests
- **webhook_logs** - Webhook delivery history
- **idempotency_keys** - Idempotent request tracking

## Getting Started

### Prerequisites
- Docker & Docker Compose
- Java 11+
- Node.js 18+
- PostgreSQL 15
- Redis 7

### Quick Start

```bash
# Clone repository
git clone <repo-url>
cd payment_gateway_async_and_webhook

# Start all services
docker-compose up -d

# Services will be available at:
# API: http://localhost:8000
# Dashboard: http://localhost:3000
# Checkout Widget: http://localhost:3001
# PostgreSQL: localhost:5432
# Redis: localhost:6379
```

### Initial Setup

```bash
# Build backend
cd backend
mvn clean install

# Build dashboard
cd ../dashboard
npm install && npm run build

# Build checkout widget
cd ../checkout-widget
npm install && npm run build:sdk
```

## API Endpoints

### Payments
- `POST /api/v1/payments` - Create payment
- `POST /api/v1/payments/{id}/capture` - Capture payment

### Refunds
- `POST /api/v1/payments/{payment_id}/refunds` - Create refund
- `GET /api/v1/refunds/{refund_id}` - Get refund details

### Webhooks
- `GET /api/v1/webhooks` - List webhook logs
- `POST /api/v1/webhooks/{webhook_id}/retry` - Retry webhook

### Test
- `GET /api/v1/test/jobs/status` - Job queue statistics

## Authentication

All endpoints (except test endpoints) require:
- `X-Api-Key: key_test_abc123`
- `X-Api-Secret: secret_test_xyz789`

## Webhook Events

Supported events:
- `payment.created` - Payment initiated
- `payment.pending` - Payment pending
- `payment.success` - Payment successful
- `payment.failed` - Payment failed
- `refund.created` - Refund initiated
- `refund.processed` - Refund completed

### Webhook Payload
```json
{
  "event": "payment.success",
  "timestamp": 1705315870,
  "data": {
    "payment": {
      "id": "pay_H8sK3jD9s2L1pQr",
      "order_id": "order_NXhj67fGH2jk9mPq",
      "amount": 50000,
      "status": "success"
    }
  }
}
```

### Signature Verification
```javascript
const crypto = require('crypto');

const signature = headers['x-webhook-signature'];
const secret = 'whsec_test_abc123';

const expectedSignature = crypto
  .createHmac('sha256', secret)
  .update(JSON.stringify(payload))
  .digest('hex');

const isValid = signature === expectedSignature;
```

## Embeddable SDK Usage

### Installation
```html
<script src="http://localhost:3001/checkout.js"></script>
```

### Implementation
```javascript
const checkout = new PaymentGateway({
  key: 'key_test_abc123',
  orderId: 'order_xyz',
  onSuccess: function(response) {
    console.log('Payment successful:', response.paymentId);
  },
  onFailure: function(error) {
    console.log('Payment failed:', error);
  },
  onClose: function() {
    console.log('Modal closed');
  }
});

checkout.open();
```

## Configuration

### Environment Variables

#### Backend
- `DATABASE_URL` - PostgreSQL connection
- `REDIS_URL` - Redis connection
- `TEST_MODE` - Enable test mode (default: false)
- `WEBHOOK_RETRY_INTERVALS_TEST` - Use test retry intervals
- `TEST_PROCESSING_DELAY` - Processing delay in test mode (ms)
- `TEST_PAYMENT_SUCCESS` - Force payment success in test mode

#### Test Mode
Enable faster testing:
```bash
TEST_MODE=true \
WEBHOOK_RETRY_INTERVALS_TEST=true \
TEST_PROCESSING_DELAY=1000 \
docker-compose up
```

### Retry Logic

#### Production Intervals
- Attempt 1: Immediate (0s)
- Attempt 2: 1 minute
- Attempt 3: 5 minutes
- Attempt 4: 30 minutes
- Attempt 5: 2 hours

#### Test Intervals
- Attempt 1: 0 seconds
- Attempt 2: 5 seconds
- Attempt 3: 10 seconds
- Attempt 4: 15 seconds
- Attempt 5: 20 seconds

## Testing

### Manual Testing

```bash
# Create payment
curl -X POST http://localhost:8000/api/v1/payments \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_test_123",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 50000
  }'

# Get job status
curl http://localhost:8000/api/v1/test/jobs/status

# List webhooks
curl -X GET http://localhost:8000/api/v1/webhooks \
  -H "X-Api-Key: key_test_abc123" \
  -H "X-Api-Secret: secret_test_xyz789"
```

### Test Merchant Webhook Receiver

```javascript
// test-webhook-receiver.js
const express = require('express');
const crypto = require('crypto');

const app = express();
app.use(express.json());

app.post('/webhook', (req, res) => {
  const signature = req.headers['x-webhook-signature'];
  const payload = JSON.stringify(req.body);
  
  const expectedSignature = crypto
    .createHmac('sha256', 'whsec_test_abc123')
    .update(payload)
    .digest('hex');
  
  if (signature !== expectedSignature) {
    return res.status(401).send('Invalid signature');
  }
  
  console.log('✅ Valid webhook:', req.body.event);
  res.status(200).send('OK');
});

app.listen(4000);
```

## Common Issues

### Jobs not processing
- Ensure worker container is running
- Check Redis connectivity
- View worker logs: `docker logs gateway_worker`

### Webhook signatures don't match
- Verify webhook secret is correct
- Ensure JSON payload matches exactly (no whitespace changes)
- Check HMAC implementation

### Payment status stuck on "pending"
- Worker may be down
- Check `GET /api/v1/test/jobs/status`
- Verify payment details are valid

### SDK not loading in parent page
- Check iframe src attribute
- Verify CORS headers
- Check browser console for errors

## Performance Considerations

- **Job Queue**: Redis handles up to 100k jobs/sec
- **Database**: PostgreSQL indexed for fast queries
- **Webhook Delivery**: Async with configurable timeout (5s default)
- **Retry Strategy**: Exponential backoff prevents thundering herd

## Security Notes

- ✅ HMAC-SHA256 signature verification for webhooks
- ✅ API key and secret validation
- ✅ Idempotency keys prevent duplicate charges
- ⚠️ Use HTTPS in production
- ⚠️ Rotate webhook secrets regularly
- ⚠️ Validate event.origin in production SDK

## Future Enhancements

- [ ] Multi-currency support
- [ ] Rate limiting per merchant
- [ ] Webhook signature rotation
- [ ] Advanced fraud detection
- [ ] Payment method tokenization
- [ ] Settlement reports
- [ ] Admin analytics dashboard

## License

MIT License - See LICENSE file for details

## Support

For issues and questions:
1. Check documentation in `/dashboard/docs`
2. Review test examples
3. Check Docker logs

## Contributing

1. Fork repository
2. Create feature branch
3. Commit changes
4. Push to branch
5. Create Pull Request
