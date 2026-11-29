package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxSignatureResponse(
    UUID inboxId,
    String operation,
    String status,
    String aurentStatus,
    boolean alreadyDone
) {}
