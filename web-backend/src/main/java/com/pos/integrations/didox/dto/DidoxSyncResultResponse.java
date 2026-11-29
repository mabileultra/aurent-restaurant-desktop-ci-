package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxSyncResultResponse(
    UUID syncId,
    String status,
    int fetchedCount,
    int upsertedCount,
    String errorMessage
) {}
