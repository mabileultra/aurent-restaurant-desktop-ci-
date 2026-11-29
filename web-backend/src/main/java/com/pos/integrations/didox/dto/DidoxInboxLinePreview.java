package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxInboxLinePreview(
    int rowNum,
    String name,
    String barcode,
    String ikpu,
    String quantity,
    String unitPrice,
    String lineTotalWithVat,
    String vatPercent,
    String unit,
    String matchStatus,
    UUID matchedProductId,
    String matchedProductName
) {}
