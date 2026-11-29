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
@Table(name = "didox_document_receipts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DidoxDocumentReceipt {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private Integer companyId;

    @Column(name = "inbox_document_id", nullable = false)
    private UUID inboxDocumentId;

    @Column(name = "store_id", nullable = false)
    private Integer storeId;

    @Column(name = "vertical", nullable = false, length = 32)
    private String vertical;

    @Column(name = "receipt_id", nullable = false)
    private UUID receiptId;

    @Column(name = "receipt_number", length = 64)
    private String receiptNumber;

    @Column(name = "receipt_status", nullable = false, length = 32)
    private String receiptStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by_user_id")
    private UUID createdByUserId;
}
