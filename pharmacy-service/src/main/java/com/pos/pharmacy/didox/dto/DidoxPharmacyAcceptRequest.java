package com.pos.pharmacy.didox.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record DidoxPharmacyAcceptRequest(
    @NotNull Integer companyId,
    UUID userId,
    @NotNull Integer storeId,
    @NotBlank String rawJson,
    String didoxDocId,
    String invoiceNumber,
    LocalDate invoiceDate,
    String contractNumber,
    String notes
) {}
