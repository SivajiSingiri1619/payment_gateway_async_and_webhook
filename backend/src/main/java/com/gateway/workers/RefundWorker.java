package com.gateway.workers;

import com.gateway.services.RefundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RefundWorker {

    @Autowired
    private RefundService refundService;

    @Transactional
    public void processRefundJob(String refundId) {
        try {
            refundService.processRefund(refundId);
        } catch (Exception e) {
            System.err.println("Error processing refund: " + refundId);
            e.printStackTrace();
        }
    }
}
