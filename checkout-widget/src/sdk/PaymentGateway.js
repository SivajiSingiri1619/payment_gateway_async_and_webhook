class PaymentGateway {
  constructor(options) {
    if (!options || !options.key || !options.orderId) {
      throw new Error('PaymentGateway requires options: key and orderId');
    }

    this.options = options;
    this.key = options.key;
    this.orderId = options.orderId;
    this.onSuccess = options.onSuccess || (() => {});
    this.onFailure = options.onFailure || (() => {});
    this.onClose = options.onClose || (() => {});

    this.modalElement = null;
    this.iframeElement = null;
    this.setupMessageListener();
  }

  open() {
    // Create modal overlay
    this.modalElement = document.createElement('div');
    this.modalElement.id = 'payment-gateway-modal';
    this.modalElement.setAttribute('data-test-id', 'payment-modal');
    this.modalElement.style.cssText = `
      position: fixed;
      top: 0;
      left: 0;
      width: 100%;
      height: 100%;
      background-color: rgba(0, 0, 0, 0.5);
      display: flex;
      justify-content: center;
      align-items: center;
      z-index: 10000;
    `;

    // Create modal content
    const modalContent = document.createElement('div');
    modalContent.className = 'modal-content';
    modalContent.style.cssText = `
      background: white;
      border-radius: 8px;
      width: 90%;
      max-width: 500px;
      height: 600px;
      box-shadow: 0 2px 10px rgba(0, 0, 0, 0.2);
      position: relative;
      overflow: hidden;
    `;

    // Create close button
    const closeButton = document.createElement('button');
    closeButton.setAttribute('data-test-id', 'close-modal-button');
    closeButton.className = 'close-button';
    closeButton.innerHTML = '×';
    closeButton.style.cssText = `
      position: absolute;
      top: 10px;
      right: 10px;
      background: none;
      border: none;
      font-size: 28px;
      cursor: pointer;
      color: #666;
      z-index: 10001;
      width: 40px;
      height: 40px;
      display: flex;
      align-items: center;
      justify-content: center;
    `;
    closeButton.onclick = () => this.close();

    // Create iframe
    this.iframeElement = document.createElement('iframe');
    this.iframeElement.setAttribute('data-test-id', 'payment-iframe');
    this.iframeElement.src = `http://localhost:3001/checkout?order_id=${this.orderId}&key=${this.key}&embedded=true`;
    this.iframeElement.style.cssText = `
      width: 100%;
      height: 100%;
      border: none;
    `;

    modalContent.appendChild(this.iframeElement);
    modalContent.appendChild(closeButton);
    this.modalElement.appendChild(modalContent);
    document.body.appendChild(this.modalElement);
  }

  close() {
    if (this.modalElement && this.modalElement.parentNode) {
      this.modalElement.parentNode.removeChild(this.modalElement);
    }
    this.onClose();
  }

  setupMessageListener() {
    window.addEventListener('message', (event) => {
      // In production, validate event.origin
      if (event.data.type === 'payment_success') {
        this.onSuccess(event.data.data);
        this.close();
      } else if (event.data.type === 'payment_failed') {
        this.onFailure(event.data.data);
      }
    });
  }
}

// Expose globally
window.PaymentGateway = PaymentGateway;

// For module systems
if (typeof module !== 'undefined' && module.exports) {
  module.exports = PaymentGateway;
}
