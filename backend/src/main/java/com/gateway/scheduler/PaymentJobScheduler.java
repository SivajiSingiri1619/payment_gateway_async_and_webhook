package com.gateway.scheduler;

import com.gateway.workers.PaymentWorker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;

@Component
public class PaymentJobScheduler {

    @Autowired
    private PaymentWorker paymentWorker;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedDelay = 5000) // Run every 5 seconds
    public void processPaymentJobs() {
        try {
            // Get all payment job keys
            Set<String> keys = redisTemplate.keys("job:payment:*");
            if (keys != null && !keys.isEmpty()) {
                for (String key : keys) {
                    try {
                        String jobData = (String) redisTemplate.opsForValue().get(key);
                        if (jobData != null) {
                            // Parse job data
                            var jobNode = objectMapper.readTree(jobData);
                            String type = jobNode.get("type").asText();
                            String paymentId = jobNode.get("paymentId").asText();

                            if ("PROCESS_PAYMENT".equals(type)) {
                                // Process the job
                                paymentWorker.processPaymentJob(paymentId);

                                // Remove the job after processing
                                redisTemplate.delete(key);
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error processing payment job: " + key);
                        e.printStackTrace();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error in payment job scheduler: " + e.getMessage());
            e.printStackTrace();
        }
    }
}