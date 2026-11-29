package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotBlank;

public record DidoxRejectChallengeRequest(
    @NotBlank String comment
) {}
