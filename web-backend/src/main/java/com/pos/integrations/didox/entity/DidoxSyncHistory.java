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
@Table(name = "didox_sync_history")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DidoxSyncHistory {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private Integer companyId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "fetched_count", nullable = false)
    private int fetchedCount;

    @Column(name = "upserted_count", nullable = false)
    private int upsertedCount;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "triggered_by_user_id")
    private UUID triggeredByUserId;
}
