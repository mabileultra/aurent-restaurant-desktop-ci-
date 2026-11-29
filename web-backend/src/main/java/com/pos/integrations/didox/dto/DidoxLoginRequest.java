package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotBlank;

public record DidoxLoginRequest(
    @NotBlank String tin,
    @NotBlank String signature
) {}
