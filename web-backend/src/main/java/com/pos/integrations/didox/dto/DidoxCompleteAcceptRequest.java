package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Link inbox → receipt after import UI confirm (grocery) or prepare+import (pharmacy). */
public record DidoxCompleteAcceptRequest(
    @NotNull Integer storeId,
    UUID receiptId,
    String receiptNumber
) {}
