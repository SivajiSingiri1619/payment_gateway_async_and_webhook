package com.gateway.scheduler;

import com.gateway.workers.WebhookWorker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WebhookRetryScheduler {

    @Autowired
    private WebhookWorker webhookWorker;

    @Scheduled(fixedDelay = 30000) // Run every 30 seconds
    public void processWebhookRetries() {
        try {
            webhookWorker.processRetries();
        } catch (Exception e) {
            System.err.println("Error in webhook retry scheduler: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
