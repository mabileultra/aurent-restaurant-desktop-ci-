package com.pos.integrations.didox.dto;

import java.util.UUID;

public record DidoxRejectChallengeResponse(
    UUID inboxId,
    String didoxDocId,
    String dataToSign,
    String comment
) {}
