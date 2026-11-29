package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxInboxDetailResponse;
import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface DidoxInboxService {

    DidoxSyncResultResponse syncIncoming(Integer companyId);

    Page<DidoxInboxDocumentResponse> list(Integer companyId, Pageable pageable);

    DidoxInboxDetailResponse get(Integer companyId, UUID inboxId);
}
