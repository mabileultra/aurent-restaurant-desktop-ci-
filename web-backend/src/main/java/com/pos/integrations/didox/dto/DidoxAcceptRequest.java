package com.pos.integrations.didox.dto;

import jakarta.validation.constraints.NotNull;

public record DidoxAcceptRequest(
    @NotNull Integer storeId
) {}
