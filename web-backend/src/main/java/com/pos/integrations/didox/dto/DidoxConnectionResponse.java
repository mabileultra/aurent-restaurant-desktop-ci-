package com.pos.integrations.didox.dto;

import java.time.Instant;

public record DidoxConnectionResponse(
    boolean connected,
    String status,
    String tin,
    String userKeyMasked,
    Instant tokenExpiresAt,
    Instant connectedAt,
    boolean needsReauth
) {
    public static DidoxConnectionResponse disconnected() {
        return new DidoxConnectionResponse(false, null, null, null, null, null, false);
    }
}
