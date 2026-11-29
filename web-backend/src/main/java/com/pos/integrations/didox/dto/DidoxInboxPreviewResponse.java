package com.pos.integrations.didox.dto;

import java.util.List;

public record DidoxInboxPreviewResponse(
    DidoxInboxDocumentResponse document,
    Integer storeId,
    String storeName,
    String storeBusinessType,
    String catalogVertical,
    List<DidoxInboxLinePreview> lines
) {}
