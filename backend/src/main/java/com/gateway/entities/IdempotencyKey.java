package com.gateway.entities;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "idempotency_keys")
@org.hibernate.annotations.Index(name = "idx_idempotency_keys_expires_at", columnNames = "expires_at")
public class IdempotencyKey {
    @Id
    @Column(length = 255)
    private String key;

    @Column(nullable = false, columnDefinition = "UUID")
    private UUID merchantId;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String response;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (expiresAt == null) {
            expiresAt = createdAt.plusHours(24);
        }
    }

    @IdClass(IdempotencyKeyId.class)
    public static class IdempotencyKeyId implements java.io.Serializable {
        public String key;
        public UUID merchantId;
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public UUID getMerchantId() { return merchantId; }
    public void setMerchantId(UUID merchantId) { this.merchantId = merchantId; }
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
