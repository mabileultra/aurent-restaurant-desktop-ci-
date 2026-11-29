package com.pos.pharmacy.didox.dto;

import java.util.UUID;

public record DidoxPharmacyAcceptResponse(
    UUID receiptId,
    String receiptNumber,
    String receiptStatus,
    int linesAdded
) {}
