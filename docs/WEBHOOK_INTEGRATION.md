# Webhook Integration Guide

## Webhook Events

Your application will receive webhook events for payment and refund lifecycle events.

### Event Types

1. **payment.created** - Fired immediately when a payment record is created
2. **payment.pending** - Fired when payment enters pending state
3. **payment.success** - Fired when payment processes successfully
4. **payment.failed** - Fired when payment processing fails
5. **refund.created** - Fired when refund is initiated
6. **refund.processed** - Fired when refund completes

### Webhook Payload Structure

All webhooks follow this format:

```json
{
  "event": "payment.success",
  "timestamp": 1705315870,
  "data": {
    "payment": {
      "id": "pay_H8sK3jD9s2L1pQr",
      "order_id": "order_NXhj67fGH2jk9mPq",
      "amount": 50000,
      "currency": "INR",
      "method": "upi",
      "vpa": "user@paytm",
      "status": "success",
      "created_at": "2024-01-15T10:31:00Z"
    }
  }
}
```

## Verifying Webhook Signatures

All webhooks are signed with HMAC-SHA256. Verify the signature using your webhook secret:

### Node.js Example

```javascript
const crypto = require('crypto');

function verifyWebhookSignature(payload, signature, webhookSecret) {
  const expectedSignature = crypto
    .createHmac('sha256', webhookSecret)
    .update(JSON.stringify(payload))
    .digest('hex');
  
  return signature === expectedSignature;
}

// In your webhook handler:
app.post('/webhook', (req, res) => {
  const signature = req.headers['x-webhook-signature'];
  
  // IMPORTANT: Use the raw body string, not the parsed JSON
  const isValid = verifyWebhookSignature(
    req.body,
    signature,
    'whsec_test_abc123'
  );
  
  if (!isValid) {
    return res.status(401).json({ error: 'Invalid signature' });
  }
  
  console.log('✅ Valid webhook received:', req.body.event);
  res.status(200).send('OK');
});
```

### Python Example

```python
import hmac
import hashlib
import json

def verify_webhook_signature(payload, signature, webhook_secret):
    if isinstance(payload, dict):
        payload = json.dumps(payload)
    
    expected_signature = hmac.new(
        webhook_secret.encode(),
        payload.encode(),
        hashlib.sha256
    ).hexdigest()
    
    return hmac.compare_digest(signature, expected_signature)

# In your webhook handler:
@app.route('/webhook', methods=['POST'])
def handle_webhook():
    signature = request.headers.get('X-Webhook-Signature')
    payload = request.get_json()
    
    if not verify_webhook_signature(payload, signature, 'whsec_test_abc123'):
        return {'error': 'Invalid signature'}, 401
    
    print(f"✅ Valid webhook: {payload['event']}")
    return {'status': 'ok'}, 200
```

## Webhook Reliability

### Retry Logic

Webhooks are automatically retried if delivery fails with these intervals:

- Attempt 1: Immediately
- Attempt 2: 1 minute later
- Attempt 3: 5 minutes later
- Attempt 4: 30 minutes later
- Attempt 5: 2 hours later

After 5 failed attempts, the webhook is marked as permanently failed. You can manually retry from the dashboard.

### Success Criteria

A webhook is considered successfully delivered if it receives an HTTP response with status code 2xx (200-299).

### Best Practices

1. **Respond Quickly** - Acknowledge webhooks within 5 seconds
2. **Idempotent Processing** - Handle duplicate webhooks gracefully by tracking event IDs
3. **Validate Signatures** - Always verify the HMAC signature
4. **Handle Retries** - Your webhook endpoint may receive the same event multiple times
5. **Async Processing** - Don't perform long operations in the webhook handler

## Testing Webhooks

### Using the Dashboard

1. Navigate to `/dashboard/webhooks`
2. Configure your webhook URL
3. Click "Send Test Webhook" to test delivery
4. View logs to verify signature and response

### Using cURL

```bash
curl -X POST http://localhost:8000/api/v1/test/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "event": "payment.success",
    "timestamp": 1705315870,
    "data": {
      "payment": {
        "id": "pay_test_123"
      }
    }
  }'
```

## Webhook Configuration

Configure your webhook URL and secret in the dashboard:

- **Webhook URL**: `https://yourdomain.com/webhook`
- **Webhook Secret**: Automatically generated, displayed in dashboard

Update these settings anytime. All subsequent webhooks will use the new configuration.

## Troubleshooting

### Webhooks Not Arriving

1. Check webhook URL is accessible from our servers
2. Verify webhook secret hasn't changed
3. Check firewall/security groups allow incoming connections
4. Review webhook logs in dashboard for delivery attempts

### Signature Mismatch

1. Ensure using raw request body (not parsed JSON)
2. Verify webhook secret is correct
3. Check for whitespace changes in JSON payload
4. Use `JSON.stringify()` for exact payload matching

### Timeout Issues

1. Webhook timeout is 5 seconds
2. Acknowledge quickly and process asynchronously
3. Return 2xx status code immediately

## Support

For webhook-related issues:
1. Check dashboard webhook logs
2. Verify endpoint returns 200 status
3. Test with "Send Test Webhook" feature
4. Check application logs for errors
