package com.gateway.workers;

import com.gateway.entities.Payment;
import com.gateway.repositories.PaymentRepository;
import com.gateway.services.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PaymentWorker {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Transactional
    public void processPaymentJob(String paymentId) {
        try {
            paymentService.processPayment(paymentId);
        } catch (Exception e) {
            System.err.println("Error processing payment: " + paymentId);
            e.printStackTrace();
        }
    }
}
