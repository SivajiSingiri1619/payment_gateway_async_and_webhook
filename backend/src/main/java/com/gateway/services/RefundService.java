package com.gateway.services;

import com.gateway.entities.Payment;
import com.gateway.entities.Refund;
import com.gateway.repositories.PaymentRepository;
import com.gateway.repositories.RefundRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

@Service
public class RefundService {

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private WebhookService webhookService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String REFUND_ID_PREFIX = "rfnd_";
    private static final int REFUND_ID_SUFFIX_LENGTH = 16;

    @Transactional
    public Refund createRefund(String paymentId, UUID merchantId, Integer amount, String reason) {
        // Validate payment
        Optional<Payment> paymentOpt = paymentRepository.findById(paymentId);
        if (paymentOpt.isEmpty()) {
            throw new IllegalArgumentException("Payment not found");
        }

        Payment payment = paymentOpt.get();
        if (!payment.getMerchantId().equals(merchantId)) {
            throw new IllegalArgumentException("Payment does not belong to merchant");
        }

        if (!"success".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException("Payment is not in refundable state");
        }

        // Calculate total refunded amount
        Long totalRefunded = refundRepository.getTotalRefundedAmount(paymentId);
        if (totalRefunded == null) {
            totalRefunded = 0L;
        }

        int availableAmount = payment.getAmount() - totalRefunded.intValue();
        if (amount > availableAmount) {
            throw new IllegalArgumentException("Refund amount exceeds available amount");
        }

        // Generate refund ID
        String refundId = generateRefundId();
        
        Refund refund = new Refund();
        refund.setId(refundId);
        refund.setPaymentId(paymentId);
        refund.setMerchantId(merchantId);
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setStatus("pending");

        refundRepository.save(refund);

        // Enqueue processing job
        enqueueRefundProcessing(refundId);

        return refund;
    }

    @Transactional
    public void enqueueRefundProcessing(String refundId) {
        Map<String, Object> job = new HashMap<>();
        job.put("type", "PROCESS_REFUND");
        job.put("refundId", refundId);

        String jobKey = "job:refund:" + refundId;
        redisTemplate.opsForValue().set(jobKey, objectMapper.valueToTree(job).toString());
    }

    @Transactional
    public void processRefund(String refundId) {
        try {
            Optional<Refund> refundOpt = refundRepository.findById(refundId);
            if (refundOpt.isEmpty()) {
                return;
            }

            Refund refund = refundOpt.get();

            // Simulate refund processing delay
            long delay = (long) (Math.random() * 2000 + 3000); // 3-5 seconds
            Thread.sleep(delay);

            refund.setStatus("processed");
            refund.setProcessedAt(java.time.LocalDateTime.now());
            refundRepository.save(refund);

            // Emit webhook
            webhookService.enqueueWebhook(refund.getMerchantId(), "refund.processed", 
                createRefundPayload(refund));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Refund processing interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("Refund processing failed", e);
        }
    }

    private Map<String, Object> createRefundPayload(Refund refund) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("event", "refund.processed");
        payload.put("timestamp", System.currentTimeMillis() / 1000);
        
        Map<String, Object> data = new HashMap<>();
        Map<String, Object> refundData = new HashMap<>();
        refundData.put("id", refund.getId());
        refundData.put("payment_id", refund.getPaymentId());
        refundData.put("amount", refund.getAmount());
        refundData.put("reason", refund.getReason());
        refundData.put("status", refund.getStatus());

        data.put("refund", refundData);
        payload.put("data", data);

        return payload;
    }

    private String generateRefundId() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder suffix = new StringBuilder();

        for (int i = 0; i < REFUND_ID_SUFFIX_LENGTH; i++) {
            suffix.append(chars.charAt(random.nextInt(chars.length())));
        }

        return REFUND_ID_PREFIX + suffix.toString();
    }

    public Refund getRefund(String refundId, UUID merchantId) {
        return refundRepository.findByIdAndMerchantId(refundId, merchantId)
            .orElseThrow(() -> new IllegalArgumentException("Refund not found"));
    }
}
