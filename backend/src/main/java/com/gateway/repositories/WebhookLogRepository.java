package com.gateway.repositories;

import com.gateway.entities.WebhookLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WebhookLogRepository extends JpaRepository<WebhookLog, UUID> {
    Page<WebhookLog> findByMerchantId(UUID merchantId, Pageable pageable);
    List<WebhookLog> findByStatusAndNextRetryAtLessThanEqual(String status, LocalDateTime nextRetryAt);
    
    @Query("SELECT w FROM WebhookLog w WHERE w.merchantId = :merchantId ORDER BY w.createdAt DESC")
    Page<WebhookLog> findByMerchantIdOrderByCreatedAtDesc(@Param("merchantId") UUID merchantId, Pageable pageable);
}
