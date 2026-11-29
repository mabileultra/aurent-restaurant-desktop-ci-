package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxAcceptResponse(
    UUID inboxId,
    Integer storeId,
    String vertical,
    UUID receiptId,
    String receiptNumber,
    String receiptStatus,
    boolean alreadyAccepted
) {}
