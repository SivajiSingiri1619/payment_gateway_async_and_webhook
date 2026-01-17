import React, { useState } from 'react';
import axios from 'axios';

export default function CheckoutForm({ orderId, apiKey }) {
  const [paymentMethod, setPaymentMethod] = useState('upi');
  const [vpa, setVpa] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');

    try {
      // Create payment
      const response = await axios.post(
        'http://localhost:8000/api/v1/payments',
        {
          order_id: orderId,
          method: paymentMethod,
          vpa: paymentMethod === 'upi' ? vpa : undefined,
          amount: 50000
        },
        {
          headers: {
            'X-Api-Key': apiKey,
            'X-Api-Secret': 'secret_test_xyz789'
          }
        }
      );

      // Wait for async processing
      setTimeout(() => {
        const payment = response.data;
        if (payment.status === 'success') {
          window.parent.postMessage({
            type: 'payment_success',
            data: payment
          }, '*');
        } else if (payment.status === 'failed') {
          window.parent.postMessage({
            type: 'payment_failed',
            data: { error: 'Payment failed' }
          }, '*');
        }
      }, 2000);
    } catch (err) {
      setError(err.response?.data?.error?.description || 'Payment failed');
      window.parent.postMessage({
        type: 'payment_failed',
        data: { error: err.message }
      }, '*');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ maxWidth: '400px', margin: '20px auto', padding: '20px' }}>
      <h2>Payment Checkout</h2>
      <form onSubmit={handleSubmit}>
        <div style={{ marginBottom: '15px' }}>
          <label>Payment Method</label>
          <select
            value={paymentMethod}
            onChange={(e) => setPaymentMethod(e.target.value)}
            style={{ width: '100%', padding: '8px', marginTop: '5px' }}
          >
            <option value="upi">UPI</option>
            <option value="card">Card</option>
          </select>
        </div>

        {paymentMethod === 'upi' && (
          <div style={{ marginBottom: '15px' }}>
            <label>UPI VPA</label>
            <input
              type="text"
              value={vpa}
              onChange={(e) => setVpa(e.target.value)}
              placeholder="user@paytm"
              required
              style={{ width: '100%', padding: '8px', marginTop: '5px' }}
            />
          </div>
        )}

        {error && <div style={{ color: 'red', marginBottom: '15px' }}>{error}</div>}

        <button
          type="submit"
          disabled={loading}
          style={{
            width: '100%',
            padding: '10px',
            backgroundColor: '#4CAF50',
            color: 'white',
            border: 'none',
            borderRadius: '4px',
            cursor: loading ? 'not-allowed' : 'pointer'
          }}
        >
          {loading ? 'Processing...' : `Pay ₹500`}
        </button>
      </form>
    </div>
  );
}
