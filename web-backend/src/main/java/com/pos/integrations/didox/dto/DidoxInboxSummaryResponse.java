package com.pos.integrations.didox.dto;

public record DidoxInboxSummaryResponse(
    long newCount,
    boolean needsReauth,
    String connectionStatus,
    boolean connected
) {}
