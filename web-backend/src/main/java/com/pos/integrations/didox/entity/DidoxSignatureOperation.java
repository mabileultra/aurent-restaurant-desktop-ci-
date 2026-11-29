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
@Table(name = "didox_signature_operations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DidoxSignatureOperation {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private Integer companyId;

    @Column(name = "inbox_document_id", nullable = false)
    private UUID inboxDocumentId;

    @Column(name = "didox_doc_id", nullable = false, length = 64)
    private String didoxDocId;

    @Column(name = "operation", nullable = false, length = 16)
    private String operation;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "comment", length = 1000)
    private String comment;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by_user_id")
    private UUID createdByUserId;
}
