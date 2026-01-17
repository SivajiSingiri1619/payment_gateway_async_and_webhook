package com.gateway.controllers;

import com.gateway.entities.*;
import com.gateway.repositories.*;
import com.gateway.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RefundService refundService;

    @Autowired
    private WebhookService webhookService;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // Helper method to get authenticated merchant
    private Merchant getAuthenticatedMerchant(String apiKey, String apiSecret) throws Exception {
        Optional<Merchant> merchant = merchantRepository.findByApiKey(apiKey);
        if (merchant.isEmpty() || !merchant.get().getApiSecret().equals(apiSecret)) {
            throw new Exception("Invalid credentials");
        }
        return merchant.get();
    }

    @PostMapping("/payments")
    public ResponseEntity<?> createPayment(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody Map<String, Object> request) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            // Check idempotency
            if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
                Optional<IdempotencyKey> existingKey = 
                    idempotencyKeyRepository.findByKeyAndMerchantId(idempotencyKey, merchant.getId());
                
                if (existingKey.isPresent()) {
                    IdempotencyKey key = existingKey.get();
                    if (key.getExpiresAt().isAfter(LocalDateTime.now())) {
                        // Return cached response
                        return ResponseEntity.status(HttpStatus.CREATED)
                            .body(key.getResponse());
                    } else {
                        // Delete expired key
                        idempotencyKeyRepository.delete(key);
                    }
                }
            }

            String orderId = (String) request.get("order_id");
            String method = (String) request.get("method");
            Integer amount = (Integer) request.get("amount");
            
            if (orderId == null || method == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", Map.of("code", "BAD_REQUEST_ERROR", 
                        "description", "Missing required fields")));
            }

            // Create payment
            String paymentId = generatePaymentId();
            Payment payment = new Payment();
            payment.setId(paymentId);
            payment.setOrderId(orderId);
            payment.setMerchantId(merchant.getId());
            payment.setMethod(method);
            payment.setStatus("pending");
            payment.setAmount(amount != null ? amount : 50000);
            payment.setCurrency("INR");

            if ("upi".equalsIgnoreCase(method)) {
                payment.setVpa((String) request.get("vpa"));
            } else if ("card".equalsIgnoreCase(method)) {
                payment.setCardNumber((String) request.get("card_number"));
                payment.setCardHolder((String) request.get("card_holder"));
                payment.setExpiry((String) request.get("expiry"));
                payment.setCvv((String) request.get("cvv"));
            }

            paymentRepository.save(payment);

            // Enqueue payment processing
            paymentService.enqueuePaymentProcessing(paymentId);

            // Emit payment.created webhook
            webhookService.enqueueWebhook(merchant.getId(), "payment.created", 
                createPaymentResponse(payment));

            // Store idempotency key
            if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
                IdempotencyKey key = new IdempotencyKey();
                key.setKey(idempotencyKey);
                key.setMerchantId(merchant.getId());
                key.setResponse(payment.toString());
                key.setExpiresAt(LocalDateTime.now().plusHours(24));
                idempotencyKeyRepository.save(key);
            }

            return ResponseEntity.status(HttpStatus.CREATED)
                .body(createPaymentResponse(payment));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", Map.of("code", "UNAUTHORIZED", 
                    "description", e.getMessage())));
        }
    }

    @PostMapping("/payments/{payment_id}/capture")
    public ResponseEntity<?> capturePayment(
            @RequestHeader("X-Api-Key") String apiKey,
            @RequestHeader("X-Api-Secret") String apiSecret,
            @PathVariable("payment_id") String paymentId,
            @RequestBody Map<String, Object> request) {
        try {
            Merchant merchant = getAuthenticatedMerchant(apiKey, apiSecret);

            Optional<Payment> paymentOpt = paymentRepository.findById(paymentId);
            if (paymentOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", Map.of("code", "NOT_FOUND")));
            }

            Payment payment = paymentOpt.get();
            if (!payment.getMerchantId().equals(merchant.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            if (!"success".equalsIgnoreCase(payment.getStatus())) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", Map.of("code", "BAD_REQUEST_ERROR", 
                        "description", "Payment not in capturable state")));
            }

            payment.setCaptured(true);
            payment.setUpdatedAt(LocalDateTime.now());
            paymentRepository.save(payment);

            return ResponseEntity.ok(createPaymentResponse(payment));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    private Map<String, Object> createPaymentResponse(Payment payment) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", payment.getId());
        response.put("order_id", payment.getOrderId());
        response.put("amount", payment.getAmount());
        response.put("currency", payment.getCurrency());
        response.put("method", payment.getMethod());
        response.put("status", payment.getStatus());
        response.put("captured", payment.getCaptured());
        response.put("created_at", payment.getCreatedAt());
        response.put("updated_at", payment.getUpdatedAt());
        
        if ("upi".equalsIgnoreCase(payment.getMethod())) {
            response.put("vpa", payment.getVpa());
        }
        
        return response;
    }

    private String generatePaymentId() {
        return "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
