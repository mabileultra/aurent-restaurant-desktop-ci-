package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotBlank;

public record DidoxSignRequest(
    @NotBlank String signature
) {}
