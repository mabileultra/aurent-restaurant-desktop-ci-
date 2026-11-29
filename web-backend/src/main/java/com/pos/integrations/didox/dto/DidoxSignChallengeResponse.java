package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxSignChallengeResponse(
    UUID inboxId,
    String didoxDocId,
    String documentBase64,
    String toSign
) {}
