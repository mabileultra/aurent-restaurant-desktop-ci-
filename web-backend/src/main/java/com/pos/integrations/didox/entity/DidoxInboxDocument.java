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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "didox_inbox_documents")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DidoxInboxDocument {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private Integer companyId;

    @Column(name = "didox_doc_id", nullable = false, length = 64)
    private String didoxDocId;

    @Column(name = "doc_number", length = 128)
    private String docNumber;

    @Column(name = "doc_date")
    private LocalDate docDate;

    @Column(name = "doc_type", length = 16)
    private String docType;

    @Column(name = "didox_status")
    private Integer didoxStatus;

    @Column(name = "partner_tin", length = 20)
    private String partnerTin;

    @Column(name = "partner_name", length = 255)
    private String partnerName;

    @Column(name = "contract_number", length = 128)
    private String contractNumber;

    @Column(name = "total_with_vat", precision = 18, scale = 2)
    private BigDecimal totalWithVat;

    @Column(name = "aurent_status", nullable = false, length = 32)
    private String aurentStatus;

    @Column(name = "raw_json", nullable = false, columnDefinition = "TEXT")
    private String rawJson;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
