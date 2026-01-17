package com.gateway.jobs;

import java.io.Serializable;

public class ProcessPaymentJob implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String paymentId;
    private String type = "PROCESS_PAYMENT";

    public ProcessPaymentJob() {}

    public ProcessPaymentJob(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
