package com.gateway.jobs;

import java.io.Serializable;

public class ProcessRefundJob implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String refundId;
    private String type = "PROCESS_REFUND";

    public ProcessRefundJob() {}

    public ProcessRefundJob(String refundId) {
        this.refundId = refundId;
    }

    public String getRefundId() {
        return refundId;
    }

    public void setRefundId(String refundId) {
        this.refundId = refundId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
