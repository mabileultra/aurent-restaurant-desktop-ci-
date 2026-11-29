package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotBlank;

public record DidoxRejectRequest(
    @NotBlank String signature,
    @NotBlank String comment
) {}
