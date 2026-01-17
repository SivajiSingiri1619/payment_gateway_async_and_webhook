package com.gateway.repositories;

import com.gateway.entities.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefundRepository extends JpaRepository<Refund, String> {
    List<Refund> findByPaymentId(String paymentId);
    Optional<Refund> findByIdAndMerchantId(String id, UUID merchantId);
    List<Refund> findByMerchantId(UUID merchantId);
    
    @Query("SELECT SUM(r.amount) FROM Refund r WHERE r.paymentId = :paymentId AND r.status IN ('pending', 'processed')")
    Long getTotalRefundedAmount(@Param("paymentId") String paymentId);
}
