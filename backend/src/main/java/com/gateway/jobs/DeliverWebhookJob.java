package com.gateway.jobs;

import java.io.Serializable;

public class DeliverWebhookJob implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String merchantId;
    private String event;
    private String payload;
    private String logId;
    private String type = "DELIVER_WEBHOOK";

    public DeliverWebhookJob() {}

    public DeliverWebhookJob(String merchantId, String event, String payload, String logId) {
        this.merchantId = merchantId;
        this.event = event;
        this.payload = payload;
        this.logId = logId;
    }

    public String getMerchantId() { return merchantId; }
    public void setMerchantId(String merchantId) { this.merchantId = merchantId; }
    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public String getLogId() { return logId; }
    public void setLogId(String logId) { this.logId = logId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
