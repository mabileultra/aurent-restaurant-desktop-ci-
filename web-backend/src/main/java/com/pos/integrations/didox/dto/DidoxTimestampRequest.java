package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotBlank;

public record DidoxTimestampRequest(
    @NotBlank String pkcs7,
    @NotBlank String signatureHex
) {}
