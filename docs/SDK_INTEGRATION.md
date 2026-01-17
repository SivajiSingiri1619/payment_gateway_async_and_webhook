# SDK Integration Guide

## Overview

The Payment Gateway SDK allows merchants to embed payment forms on their websites using a simple JavaScript interface.

## Installation

Include the SDK script in your HTML:

```html
<script src="https://yourgateway.com/checkout.js"></script>
```

For local development:

```html
<script src="http://localhost:3001/checkout.js"></script>
```

## Basic Usage

### Create a Payment Button

```html
<button id="pay-button">Pay Now</button>

<script>
document.getElementById('pay-button').addEventListener('click', function() {
  const checkout = new PaymentGateway({
    key: 'key_test_abc123',
    orderId: 'order_xyz_123',
    onSuccess: function(response) {
      console.log('Payment successful!');
      console.log('Payment ID:', response.id);
      console.log('Status:', response.status);
    },
    onFailure: function(error) {
      console.error('Payment failed:', error);
    }
  });
  
  checkout.open();
});
</script>
```

## API Reference

### Constructor

```javascript
const checkout = new PaymentGateway(options);
```

#### Options

| Option | Type | Required | Description |
|--------|------|----------|-------------|
| key | string | Yes | Your API key |
| orderId | string | Yes | Unique order identifier |
| onSuccess | function | No | Callback on successful payment |
| onFailure | function | No | Callback on failed payment |
| onClose | function | No | Callback when modal is closed |

### Methods

#### open()

Opens the payment modal dialog.

```javascript
checkout.open();
```

#### close()

Closes the payment modal dialog.

```javascript
checkout.close();
```

## Callbacks

### onSuccess(response)

Called when payment is successful.

**Parameters:**
```javascript
{
  id: "pay_H8sK3jD9s2L1pQr",
  order_id: "order_xyz_123",
  amount: 50000,
  status: "success",
  created_at: "2024-01-15T10:31:00Z"
}
```

**Example:**
```javascript
onSuccess: function(response) {
  // Update your backend with payment ID
  fetch('/api/payment-success', {
    method: 'POST',
    body: JSON.stringify({ paymentId: response.id })
  });
}
```

### onFailure(error)

Called when payment fails.

**Parameters:**
```javascript
{
  error: "Payment failed",
  code: "PAYMENT_FAILED"
}
```

**Example:**
```javascript
onFailure: function(error) {
  alert('Payment failed: ' + error);
  // Retry or handle error
}
```

### onClose()

Called when the user closes the modal without completing payment.

**Example:**
```javascript
onClose: function() {
  console.log('Payment modal closed');
}
```

## Advanced Examples

### Dynamic Order ID

```javascript
const orderId = generateOrderId(); // Your function
const checkout = new PaymentGateway({
  key: 'key_test_abc123',
  orderId: orderId,
  onSuccess: handlePaymentSuccess
});
```

### Handle Payment in Your Backend

```javascript
function handlePaymentSuccess(response) {
  // Verify payment on your backend
  fetch('/api/verify-payment', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      paymentId: response.id,
      orderId: response.order_id
    })
  })
  .then(res => res.json())
  .then(data => {
    if (data.verified) {
      // Show success message
      showMessage('Payment successful!');
      // Redirect to confirmation
      window.location.href = '/success?id=' + response.id;
    }
  });
}
```

### Multi-Step Checkout

```javascript
function startCheckout() {
  // Step 1: Create order
  const orderId = 'order_' + Date.now();
  
  // Step 2: Open payment SDK
  const checkout = new PaymentGateway({
    key: 'key_test_abc123',
    orderId: orderId,
    onSuccess: confirmPayment,
    onFailure: handleError,
    onClose: cancelPayment
  });
  
  checkout.open();
}

function confirmPayment(response) {
  // Step 3: Verify and process
  updateOrder(response.id, 'paid');
  showSuccessPage();
}
```

## Styling and Customization

The SDK provides a default modal with responsive design. For custom styling:

```css
/* Target the modal */
#payment-gateway-modal {
  z-index: 10000;
}

/* Target the modal content */
.modal-content {
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(0,0,0,0.2);
}

/* Target close button */
.close-button {
  position: absolute;
  top: 10px;
  right: 10px;
  font-size: 28px;
  cursor: pointer;
}
```

## Testing

### Test Credentials

```
API Key: key_test_abc123
API Secret: secret_test_xyz789
```

### Test Payment Outcomes

In test mode, payment outcomes are randomized:
- UPI: 90% success rate
- Card: 95% success rate

To force specific outcomes, use test environment variables:

```bash
TEST_MODE=true
TEST_PAYMENT_SUCCESS=true  # Force all payments to succeed
TEST_PROCESSING_DELAY=1000 # 1 second processing
```

### Test Webhook Retries

Use test retry intervals for faster testing:

```bash
WEBHOOK_RETRY_INTERVALS_TEST=true
# Intervals: 0s, 5s, 10s, 15s, 20s (instead of 0s, 1min, 5min, 30min, 2hr)
```

## Browser Compatibility

The SDK works on all modern browsers:
- Chrome 60+
- Firefox 55+
- Safari 12+
- Edge 79+
- Mobile browsers (iOS Safari 12+, Chrome Mobile)

## Security

### XSS Protection

- SDK sanitizes all user inputs
- Modal uses iframe for isolation
- No sensitive data stored in localStorage

### CORS

In production, the SDK automatically handles CORS. For local development, ensure your API server includes CORS headers:

```javascript
res.header('Access-Control-Allow-Origin', 'https://yourgateway.com');
res.header('Access-Control-Allow-Methods', 'POST, GET, OPTIONS');
```

### Rate Limiting

SDK implements client-side rate limiting:
- Maximum 10 payment attempts per minute per customer
- Automatic backoff on failed requests

## Troubleshooting

### SDK Not Loading

1. Verify script tag is correct
2. Check browser console for errors
3. Ensure API server is accessible
4. Verify CORS headers are set

### Modal Not Opening

1. Check that `key` and `orderId` are provided
2. Verify API key is valid
3. Check browser console for JavaScript errors

### Payment Stuck on Processing

1. Check `/api/v1/test/jobs/status` endpoint
2. Verify worker service is running
3. Check Redis connectivity

### Cross-Origin Issues

The SDK uses `postMessage` for iframe communication. In production, validate origins:

```javascript
window.addEventListener('message', (event) => {
  if (event.origin !== 'https://yourgateway.com') {
    return; // Reject untrusted origin
  }
  // Process message
});
```

## Performance

- Minimal footprint: ~15KB gzipped
- No external dependencies
- Lazy loading of iframe on demand
- Automatic cleanup of DOM elements

## Support

For SDK issues:
1. Check browser console for errors
2. Test in different browsers
3. Verify network requests in DevTools
4. Check dashboard for webhook delivery
