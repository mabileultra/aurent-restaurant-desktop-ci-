package com.pos.integrations.didox.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DidoxInboxDocumentResponse(
    UUID id,
    String didoxDocId,
    String docNumber,
    LocalDate docDate,
    String docType,
    Integer didoxStatus,
    String partnerTin,
    String partnerName,
    String contractNumber,
    BigDecimal totalWithVat,
    String aurentStatus,
    Instant fetchedAt,
    UUID receiptId,
    String receiptNumber,
    String receiptStatus,
    Integer receiptStoreId
) {}
