#!/bin/bash

# Payment Gateway Testing Script
# Run this to test all endpoints

API_KEY="key_test_abc123"
API_SECRET="secret_test_xyz789"
API_URL="http://localhost:8000"

echo "=== Payment Gateway API Testing ==="
echo ""

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Test 1: Create Payment
echo -e "${YELLOW}Test 1: Creating payment...${NC}"
PAYMENT_RESPONSE=$(curl -s -X POST "$API_URL/api/v1/payments" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_test_'$(date +%s)'",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 50000
  }')

PAYMENT_ID=$(echo $PAYMENT_RESPONSE | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo $PAYMENT_RESPONSE | jq .
echo -e "${GREEN}Payment ID: $PAYMENT_ID${NC}"
echo ""

# Wait for async processing
echo -e "${YELLOW}Waiting for payment processing (5 seconds)...${NC}"
sleep 5
echo ""

# Test 2: Get Job Status
echo -e "${YELLOW}Test 2: Checking job queue status...${NC}"
curl -s "$API_URL/api/v1/test/jobs/status" | jq .
echo ""

# Test 3: Create Refund
echo -e "${YELLOW}Test 3: Creating refund...${NC}"
REFUND_RESPONSE=$(curl -s -X POST "$API_URL/api/v1/payments/$PAYMENT_ID/refunds" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 25000,
    "reason": "Partial refund"
  }')

REFUND_ID=$(echo $REFUND_RESPONSE | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo $REFUND_RESPONSE | jq .
echo -e "${GREEN}Refund ID: $REFUND_ID${NC}"
echo ""

# Test 4: Get Refund Status
echo -e "${YELLOW}Test 4: Getting refund details...${NC}"
curl -s -X GET "$API_URL/api/v1/refunds/$REFUND_ID" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" | jq .
echo ""

# Test 5: List Webhook Logs
echo -e "${YELLOW}Test 5: Listing webhook logs...${NC}"
curl -s -X GET "$API_URL/api/v1/webhooks?limit=5&offset=0" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" | jq .
echo ""

# Test 6: Idempotency
echo -e "${YELLOW}Test 6: Testing idempotency...${NC}"
IDEMPOTENCY_KEY="test_key_$(date +%s)"
echo "Creating payment with idempotency key: $IDEMPOTENCY_KEY"

IDEMPOTENT_PAYMENT=$(curl -s -X POST "$API_URL/api/v1/payments" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" \
  -H "Idempotency-Key: $IDEMPOTENCY_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_idempotent_'$(date +%s)'",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 30000
  }')

IDEMPOTENT_ID=$(echo $IDEMPOTENT_PAYMENT | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo -e "${GREEN}First request - Payment ID: $IDEMPOTENT_ID${NC}"

# Make same request again
echo "Sending same request with same idempotency key..."
IDEMPOTENT_PAYMENT_RETRY=$(curl -s -X POST "$API_URL/api/v1/payments" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Secret: $API_SECRET" \
  -H "Idempotency-Key: $IDEMPOTENCY_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "order_id": "order_idempotent_'$(date +%s)'",
    "method": "upi",
    "vpa": "test@paytm",
    "amount": 30000
  }')

IDEMPOTENT_ID_2=$(echo $IDEMPOTENT_PAYMENT_RETRY | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo -e "${GREEN}Second request - Payment ID: $IDEMPOTENT_ID_2${NC}"

if [ "$IDEMPOTENT_ID" = "$IDEMPOTENT_ID_2" ]; then
  echo -e "${GREEN}✓ Idempotency working correctly (same payment ID returned)${NC}"
else
  echo -e "${RED}✗ Idempotency failed (different payment IDs)${NC}"
fi
echo ""

echo -e "${GREEN}=== Testing Complete ===${NC}"
