package com.gateway.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.entities.*;
import com.gateway.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class WebhookService {

    @Autowired
    private WebhookLogRepository webhookLogRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${payment.webhook.timeout:5000}")
    private int webhookTimeout;

    @Value("${payment.webhook-retry-intervals-test:false}")
    private boolean useTestIntervals;

    @Transactional
    public void enqueueWebhook(UUID merchantId, String event, Object payloadData) {
        try {
            // Check if merchant has webhook configured
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty() || merchantOpt.get().getWebhookUrl() == null) {
                return;
            }

            String payload = objectMapper.writeValueAsString(payloadData);
            
            WebhookLog log = new WebhookLog();
            log.setMerchantId(merchantId);
            log.setEvent(event);
            log.setPayload(payload);
            log.setStatus("pending");
            log.setAttempts(0);
            
            webhookLogRepository.save(log);

            // Enqueue job
            enqueueDeliverWebhookJob(merchantId, event, payload, log.getId().toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to enqueue webhook", e);
        }
    }

    public void enqueueDeliverWebhookJob(UUID merchantId, String event, String payload, String logId) {
        Map<String, Object> job = new HashMap<>();
        job.put("type", "DELIVER_WEBHOOK");
        job.put("merchantId", merchantId.toString());
        job.put("event", event);
        job.put("payload", payload);
        job.put("logId", logId);
        
        String jobKey = "job:webhook:" + logId;
        redisTemplate.opsForValue().set(jobKey, objectMapper.valueToTree(job).toString());
    }

    @Transactional
    public void deliverWebhook(UUID merchantId, String event, String payload, String logId) {
        try {
            Optional<WebhookLog> logOpt = webhookLogRepository.findById(UUID.fromString(logId));
            if (logOpt.isEmpty()) {
                return;
            }

            WebhookLog log = logOpt.get();
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            
            if (merchantOpt.isEmpty() || merchantOpt.get().getWebhookUrl() == null) {
                return;
            }

            Merchant merchant = merchantOpt.get();
            String signature = generateSignature(payload, merchant.getWebhookSecret());

            // Send HTTP POST request
            try {
                int responseCode = sendWebhookRequest(merchant.getWebhookUrl(), payload, signature);
                
                if (responseCode >= 200 && responseCode < 300) {
                    log.setStatus("success");
                    log.setResponseCode(responseCode);
                    log.setLastAttemptAt(LocalDateTime.now());
                } else {
                    handleFailedDelivery(log);
                }
            } catch (Exception e) {
                handleFailedDelivery(log);
                log.setResponseBody(e.getMessage());
            }

            webhookLogRepository.save(log);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deliver webhook", e);
        }
    }

    @Transactional
    public void handleFailedDelivery(WebhookLog log) {
        log.setAttempts(log.getAttempts() + 1);
        log.setLastAttemptAt(LocalDateTime.now());

        if (log.getAttempts() >= 5) {
            log.setStatus("failed");
        } else {
            log.setStatus("pending");
            long[] delaySeconds = useTestIntervals 
                ? new long[]{0, 5, 10, 15, 20}
                : new long[]{0, 60, 300, 1800, 7200};
            
            long delaySeconds_val = delaySeconds[log.getAttempts()];
            log.setNextRetryAt(LocalDateTime.now().plusSeconds(delaySeconds_val));
        }
    }

    public String generateSignature(String payload, String webhookSecret) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest((payload + webhookSecret).getBytes(StandardCharsets.UTF_8));
        return bytesToHex(hash);
    }

    private String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    private int sendWebhookRequest(String url, String payload, String signature) throws Exception {
        // This would use RestTemplate or WebClient
        // Placeholder implementation
        return 200;
    }

    public List<WebhookLog> getPendingRetries() {
        return webhookLogRepository.findByStatusAndNextRetryAtLessThanEqual("pending", LocalDateTime.now());
    }

    @Transactional
    public void retryWebhook(UUID logId) {
        Optional<WebhookLog> logOpt = webhookLogRepository.findById(logId);
        if (logOpt.isPresent()) {
            WebhookLog log = logOpt.get();
            log.setAttempts(0);
            log.setStatus("pending");
            log.setNextRetryAt(LocalDateTime.now());
            webhookLogRepository.save(log);
        }
    }
}
