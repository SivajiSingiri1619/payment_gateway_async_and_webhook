package com.gateway.workers;

import com.gateway.entities.WebhookLog;
import com.gateway.repositories.WebhookLogRepository;
import com.gateway.services.WebhookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

@Component
public class WebhookWorker {

    @Autowired
    private WebhookLogRepository webhookLogRepository;

    @Autowired
    private WebhookService webhookService;

    @Transactional
    public void deliverWebhookJob(UUID merchantId, String event, String payload, String logId) {
        try {
            webhookService.deliverWebhook(merchantId, event, payload, logId);
        } catch (Exception e) {
            System.err.println("Error delivering webhook: " + logId);
            e.printStackTrace();
        }
    }

    @Transactional
    public void processRetries() {
        try {
            webhookService.getPendingRetries().forEach(log -> {
                try {
                    webhookService.deliverWebhook(
                        log.getMerchantId(),
                        log.getEvent(),
                        log.getPayload(),
                        log.getId().toString()
                    );
                } catch (Exception e) {
                    System.err.println("Error retrying webhook: " + log.getId());
                }
            });
        } catch (Exception e) {
            System.err.println("Error processing webhook retries");
            e.printStackTrace();
        }
    }
}
