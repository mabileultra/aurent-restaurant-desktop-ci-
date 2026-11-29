package com.pos.integrations.didox.dto;

public record DidoxInboxDetailResponse(
    DidoxInboxDocumentResponse document,
    String rawJson
) {}
