package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxInboxPreviewResponse;

import java.util.UUID;

public interface DidoxInboxPreviewService {

    DidoxInboxPreviewResponse preview(Integer companyId, UUID inboxId, Integer storeId);
}
