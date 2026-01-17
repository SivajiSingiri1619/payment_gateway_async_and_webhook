package com.gateway.services;

import com.gateway.entities.Payment;
import com.gateway.repositories.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private WebhookService webhookService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${payment.processing-delay-min:5000}")
    private int processingDelayMin;

    @Value("${payment.processing-delay-max:10000}")
    private int processingDelayMax;

    @Value("${payment.test-mode:false}")
    private boolean testMode;

    @Value("${payment.test-processing-delay:1000}")
    private int testProcessingDelay;

    @Value("${payment.test-payment-success:true}")
    private boolean testPaymentSuccess;

    @Transactional
    public void enqueuePaymentProcessing(String paymentId) {
        Map<String, Object> job = new HashMap<>();
        job.put("type", "PROCESS_PAYMENT");
        job.put("paymentId", paymentId);

        String jobKey = "job:payment:" + paymentId;
        redisTemplate.opsForValue().set(jobKey, objectMapper.valueToTree(job).toString());
    }

    @Transactional
    public void processPayment(String paymentId) {
        try {
            Optional<Payment> paymentOpt = paymentRepository.findById(paymentId);
            if (paymentOpt.isEmpty()) {
                return;
            }

            Payment payment = paymentOpt.get();

            // Simulate processing delay
            if (testMode) {
                Thread.sleep(testProcessingDelay);
            } else {
                long delay = (long) (Math.random() * (processingDelayMax - processingDelayMin) + processingDelayMin);
                Thread.sleep(delay);
            }

            // Determine payment outcome
            boolean success;
            if (testMode) {
                success = testPaymentSuccess;
            } else {
                double successRate = "upi".equalsIgnoreCase(payment.getMethod()) ? 0.9 : 0.95;
                success = Math.random() < successRate;
            }

            if (success) {
                payment.setStatus("success");
                webhookService.enqueueWebhook(payment.getMerchantId(), "payment.success", 
                    createPaymentPayload(payment));
            } else {
                payment.setStatus("failed");
                payment.setErrorCode("PAYMENT_FAILED");
                payment.setErrorDescription("Payment processing failed");
                webhookService.enqueueWebhook(payment.getMerchantId(), "payment.failed", 
                    createPaymentPayload(payment));
            }

            paymentRepository.save(payment);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Payment processing interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("Payment processing failed", e);
        }
    }

    private Map<String, Object> createPaymentPayload(Payment payment) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("event", payment.getStatus().equals("success") ? "payment.success" : "payment.failed");
        payload.put("timestamp", System.currentTimeMillis() / 1000);
        
        Map<String, Object> data = new HashMap<>();
        Map<String, Object> paymentData = new HashMap<>();
        paymentData.put("id", payment.getId());
        paymentData.put("order_id", payment.getOrderId());
        paymentData.put("amount", payment.getAmount());
        paymentData.put("currency", payment.getCurrency());
        paymentData.put("method", payment.getMethod());
        paymentData.put("status", payment.getStatus());
        
        if ("upi".equalsIgnoreCase(payment.getMethod())) {
            paymentData.put("vpa", payment.getVpa());
        }

        data.put("payment", paymentData);
        payload.put("data", data);

        return payload;
    }
}
