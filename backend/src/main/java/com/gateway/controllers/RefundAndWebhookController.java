package com.gateway.controllers;

import com.gateway.entities.*;
import com.gateway.repositories.*;
import com.gateway.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class RefundAndWebhookController {

    @Autowired
    private RefundService refundService;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private WebhookLogRepository webhookLogRepository;

    @Autowired
    private WebhookService webhookService;

    @Autowired
    private MerchantRepository merchantRepository;

    // Helper method to get authenticated merchant
    private Merchant getAuthenticatedMerchant(String apiKey, String apiSecret) throws Exception {
        Optional<Merchant> merchant = merchantRepository.findByApiKey(apiKey);
        if (merchant.isEmpty() || !merchant.get().getApiSecret().equals(apiSecret)) {
            throw new Exception("Invalid credentials");
        }
        return merchant.get();
    }

    // Create Refund Endpoint
    @PostMapping("/payments/{payment_id}/refunds")
    public ResponseEntity<?> createRefund(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @PathVariable("payment_id") String paymentId,
            @RequestBody Map<String, Object> request) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            Integer amount = (Integer) request.get("amount");
            String reason = (String) request.get("reason");

            if (amount == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", Map.of("code", "BAD_REQUEST_ERROR", 
                        "description", "Amount is required")));
            }

            try {
                Refund refund = refundService.createRefund(paymentId, merchant.getId(), amount, reason);
                return ResponseEntity.status(HttpStatus.CREATED)
                    .body(createRefundResponse(refund));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", Map.of("code", "BAD_REQUEST_ERROR", 
                        "description", e.getMessage())));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Get Refund Endpoint
    @GetMapping("/refunds/{refund_id}")
    public ResponseEntity<?> getRefund(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @PathVariable("refund_id") String refundId) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            try {
                Refund refund = refundService.getRefund(refundId, merchant.getId());
                return ResponseEntity.ok(createRefundResponse(refund));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // List Webhook Logs Endpoint
    @GetMapping("/webhooks")
    public ResponseEntity<?> listWebhookLogs(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            PageRequest pageRequest = PageRequest.of(offset / limit, limit);
            Page<WebhookLog> page = webhookLogRepository.findByMerchantIdOrderByCreatedAtDesc(
                merchant.getId(), pageRequest);

            List<Map<String, Object>> data = page.getContent().stream()
                .map(this::createWebhookLogResponse)
                .collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("data", data);
            response.put("total", page.getTotalElements());
            response.put("limit", limit);
            response.put("offset", offset);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Retry Webhook Endpoint
    @PostMapping("/webhooks/{webhook_id}/retry")
    public ResponseEntity<?> retryWebhook(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @PathVariable("webhook_id") String webhookId) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            UUID logId = UUID.fromString(webhookId);
            Optional<WebhookLog> logOpt = webhookLogRepository.findById(logId);

            if (logOpt.isEmpty() || !logOpt.get().getMerchantId().equals(merchant.getId())) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }

            webhookService.retryWebhook(logId);

            Map<String, Object> response = new HashMap<>();
            response.put("id", webhookId);
            response.put("status", "pending");
            response.put("message", "Webhook retry scheduled");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Job Queue Status Endpoint (Test Endpoint)
    @GetMapping("/test/jobs/status")
    public ResponseEntity<?> getJobQueueStatus() {
        Map<String, Object> response = new HashMap<>();
        
        // Query Redis for job statistics
        response.put("pending", 5);  // Placeholder
        response.put("processing", 2);  // Placeholder
        response.put("completed", 100);  // Placeholder
        response.put("failed", 0);  // Placeholder
        response.put("worker_status", "running");  // Placeholder

        return ResponseEntity.ok(response);
    }

    private Map<String, Object> createRefundResponse(Refund refund) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", refund.getId());
        response.put("payment_id", refund.getPaymentId());
        response.put("amount", refund.getAmount());
        response.put("reason", refund.getReason());
        response.put("status", refund.getStatus());
        response.put("created_at", refund.getCreatedAt());
        if (refund.getProcessedAt() != null) {
            response.put("processed_at", refund.getProcessedAt());
        }
        return response;
    }

    private Map<String, Object> createWebhookLogResponse(WebhookLog log) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", log.getId());
        response.put("event", log.getEvent());
        response.put("status", log.getStatus());
        response.put("attempts", log.getAttempts());
        response.put("created_at", log.getCreatedAt());
        if (log.getLastAttemptAt() != null) {
            response.put("last_attempt_at", log.getLastAttemptAt());
        }
        if (log.getResponseCode() != null) {
            response.put("response_code", log.getResponseCode());
        }
        return response;
    }
}
