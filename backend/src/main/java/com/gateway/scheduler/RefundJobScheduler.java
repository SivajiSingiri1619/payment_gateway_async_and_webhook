package com.gateway.scheduler;

import com.gateway.workers.RefundWorker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;

@Component
public class RefundJobScheduler {

    @Autowired
    private RefundWorker refundWorker;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedDelay = 5000) // Run every 5 seconds
    public void processRefundJobs() {
        try {
            // Get all refund job keys
            Set<String> keys = redisTemplate.keys("job:refund:*");
            if (keys != null && !keys.isEmpty()) {
                for (String key : keys) {
                    try {
                        String jobData = (String) redisTemplate.opsForValue().get(key);
                        if (jobData != null) {
                            // Parse job data
                            var jobNode = objectMapper.readTree(jobData);
                            String type = jobNode.get("type").asText();
                            String refundId = jobNode.get("refundId").asText();

                            if ("PROCESS_REFUND".equals(type)) {
                                // Process the job
                                refundWorker.processRefundJob(refundId);

                                // Remove the job after processing
                                redisTemplate.delete(key);
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error processing refund job: " + key);
                        e.printStackTrace();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error in refund job scheduler: " + e.getMessage());
            e.printStackTrace();
        }
    }
}