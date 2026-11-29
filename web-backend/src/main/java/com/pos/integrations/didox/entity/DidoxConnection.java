package com.pos.integrations.didox.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "didox_connections")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DidoxConnection {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false, unique = true)
    private Integer companyId;

    @Column(nullable = false, length = 20)
    private String tin;

    @Column(name = "user_key", nullable = false, columnDefinition = "TEXT")
    private String userKey;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;

    @Column(name = "connected_at")
    private Instant connectedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "connected_by_user_id")
    private UUID connectedByUserId;
}
