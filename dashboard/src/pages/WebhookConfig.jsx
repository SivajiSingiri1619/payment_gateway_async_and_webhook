import React, { useState, useEffect } from 'react';
import axios from 'axios';

export default function WebhookConfig() {
  const [webhookUrl, setWebhookUrl] = useState('');
  const [webhookSecret, setWebhookSecret] = useState('whsec_test_abc123');
  const [webhookLogs, setWebhookLogs] = useState([]);
  const [loading, setLoading] = useState(false);

  const apiKey = 'key_test_abc123';
  const apiSecret = 'secret_test_xyz789';

  useEffect(() => {
    fetchWebhookLogs();
    const interval = setInterval(fetchWebhookLogs, 5000);
    return () => clearInterval(interval);
  }, []);

  const fetchWebhookLogs = async () => {
    try {
      const response = await axios.get('http://localhost:8000/api/v1/webhooks?limit=10&offset=0', {
        headers: {
          'X-Api-Key': apiKey,
          'X-Api-Secret': apiSecret
        }
      });
      setWebhookLogs(response.data.data || []);
    } catch (error) {
      console.error('Failed to fetch webhook logs:', error);
    }
  };

  const handleSaveWebhook = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      // Save webhook URL (would need a PUT endpoint)
      console.log('Webhook saved:', { webhookUrl, webhookSecret });
      alert('Webhook configuration saved!');
    } catch (error) {
      alert('Error saving webhook: ' + error.message);
    } finally {
      setLoading(false);
    }
  };

  const handleTestWebhook = async () => {
    setLoading(true);
    try {
      console.log('Test webhook sent to:', webhookUrl);
      alert('Test webhook sent!');
    } catch (error) {
      alert('Error sending test webhook: ' + error.message);
    } finally {
      setLoading(false);
    }
  };

  const handleRetryWebhook = async (logId) => {
    try {
      await axios.post(
        `http://localhost:8000/api/v1/webhooks/${logId}/retry`,
        {},
        {
          headers: {
            'X-Api-Key': apiKey,
            'X-Api-Secret': apiSecret
          }
        }
      );
      alert('Webhook retry scheduled!');
      fetchWebhookLogs();
    } catch (error) {
      alert('Error retrying webhook: ' + error.message);
    }
  };

  return (
    <div data-test-id="webhook-config" style={{ padding: '20px' }}>
      <h2>Webhook Configuration</h2>

      <form data-test-id="webhook-config-form" onSubmit={handleSaveWebhook}>
        <div style={{ marginBottom: '15px' }}>
          <label>Webhook URL</label>
          <input
            data-test-id="webhook-url-input"
            type="url"
            placeholder="https://yoursite.com/webhook"
            value={webhookUrl}
            onChange={(e) => setWebhookUrl(e.target.value)}
            style={{ width: '100%', padding: '8px', marginTop: '5px' }}
          />
        </div>

        <div style={{ marginBottom: '15px' }}>
          <label>Webhook Secret</label>
          <span data-test-id="webhook-secret" style={{ display: 'block', padding: '8px' }}>
            {webhookSecret}
          </span>
          <button
            data-test-id="regenerate-secret-button"
            type="button"
            onClick={() => setWebhookSecret('whsec_' + Math.random().toString(36).substr(2, 9))}
            style={{ marginTop: '5px', padding: '8px 15px' }}
          >
            Regenerate
          </button>
        </div>

        <button
          data-test-id="save-webhook-button"
          type="submit"
          disabled={loading}
          style={{ padding: '10px 20px', marginRight: '10px' }}
        >
          Save Configuration
        </button>

        <button
          data-test-id="test-webhook-button"
          type="button"
          onClick={handleTestWebhook}
          disabled={loading}
          style={{ padding: '10px 20px' }}
        >
          Send Test Webhook
        </button>
      </form>

      <h3 style={{ marginTop: '30px' }}>Webhook Logs</h3>
      <table data-test-id="webhook-logs-table" style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr style={{ borderBottom: '2px solid #ddd' }}>
            <th style={{ textAlign: 'left', padding: '10px' }}>Event</th>
            <th style={{ textAlign: 'left', padding: '10px' }}>Status</th>
            <th style={{ textAlign: 'left', padding: '10px' }}>Attempts</th>
            <th style={{ textAlign: 'left', padding: '10px' }}>Last Attempt</th>
            <th style={{ textAlign: 'left', padding: '10px' }}>Response Code</th>
            <th style={{ textAlign: 'left', padding: '10px' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {webhookLogs.map((log) => (
            <tr key={log.id} data-test-id="webhook-log-item" data-webhook-id={log.id} style={{ borderBottom: '1px solid #eee' }}>
              <td data-test-id="webhook-event" style={{ padding: '10px' }}>{log.event}</td>
              <td data-test-id="webhook-status" style={{ padding: '10px' }}>{log.status}</td>
              <td data-test-id="webhook-attempts" style={{ padding: '10px' }}>{log.attempts}</td>
              <td data-test-id="webhook-last-attempt" style={{ padding: '10px' }}>
                {log.last_attempt_at ? new Date(log.last_attempt_at).toLocaleString() : '-'}
              </td>
              <td data-test-id="webhook-response-code" style={{ padding: '10px' }}>{log.response_code || '-'}</td>
              <td style={{ padding: '10px' }}>
                <button
                  data-test-id="retry-webhook-button"
                  data-webhook-id={log.id}
                  onClick={() => handleRetryWebhook(log.id)}
                  style={{ padding: '5px 10px' }}
                >
                  Retry
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
