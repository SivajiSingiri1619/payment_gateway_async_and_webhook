import React, { useState } from 'react';
import WebhookConfig from './pages/WebhookConfig';
import ApiDocs from './pages/ApiDocs';

function App() {
  const [currentPage, setCurrentPage] = useState('webhooks');

  return (
    <div style={{ fontFamily: 'Arial, sans-serif', minHeight: '100vh', backgroundColor: '#f5f5f5' }}>
      {/* Header */}
      <div style={{ backgroundColor: '#2c3e50', color: 'white', padding: '20px' }}>
        <h1 style={{ margin: '0' }}>Payment Gateway Dashboard</h1>
        <p style={{ margin: '10px 0 0 0', fontSize: '14px' }}>Merchant Management Portal</p>
      </div>

      {/* Navigation */}
      <div style={{ backgroundColor: '#34495e', padding: '0' }}>
        <button
          onClick={() => setCurrentPage('webhooks')}
          style={{
            padding: '15px 20px',
            backgroundColor: currentPage === 'webhooks' ? '#3498db' : '#34495e',
            color: 'white',
            border: 'none',
            cursor: 'pointer',
            fontSize: '14px',
            borderBottom: currentPage === 'webhooks' ? '3px solid #3498db' : 'none',
            marginRight: '10px'
          }}
        >
          Webhook Configuration
        </button>
        <button
          onClick={() => setCurrentPage('docs')}
          style={{
            padding: '15px 20px',
            backgroundColor: currentPage === 'docs' ? '#3498db' : '#34495e',
            color: 'white',
            border: 'none',
            cursor: 'pointer',
            fontSize: '14px',
            borderBottom: currentPage === 'docs' ? '3px solid #3498db' : 'none'
          }}
        >
          API Documentation
        </button>
      </div>

      {/* Content */}
      <div style={{ padding: '20px' }}>
        {currentPage === 'webhooks' && <WebhookConfig />}
        {currentPage === 'docs' && <ApiDocs />}
      </div>

      {/* Footer */}
      <div style={{ 
        backgroundColor: '#2c3e50', 
        color: '#ecf0f1', 
        padding: '20px',
        textAlign: 'center',
        marginTop: '40px'
      }}>
        <p>Payment Gateway v2.0 - Asynchronous Processing & Webhooks</p>
        <p style={{ fontSize: '12px', margin: '5px 0' }}>© 2024 All rights reserved</p>
      </div>
    </div>
  );
}

export default App;
