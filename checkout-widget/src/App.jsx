import React from 'react';
import CheckoutForm from './pages/CheckoutForm';

function App() {
  const params = new URLSearchParams(window.location.search);
  const orderId = params.get('order_id') || 'order_default_123';
  const apiKey = params.get('key') || 'key_test_abc123';
  const embedded = params.get('embedded') === 'true';

  return (
    <div style={{ 
      fontFamily: 'Arial, sans-serif',
      backgroundColor: embedded ? 'transparent' : '#f5f5f5',
      minHeight: '100vh',
      padding: embedded ? '0' : '20px'
    }}>
      <CheckoutForm orderId={orderId} apiKey={apiKey} />
    </div>
  );
}

export default App;
