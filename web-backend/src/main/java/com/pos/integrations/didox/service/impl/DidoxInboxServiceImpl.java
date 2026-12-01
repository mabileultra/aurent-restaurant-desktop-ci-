package com.pos.integrations.didox.service.impl;

import com.pos.entity.User;
import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.dto.DidoxInboxDetailResponse;
import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.service.DidoxInboxService;
import com.pos.integrations.didox.support.DidoxActiveConnection;
import com.pos.integrations.didox.support.DidoxInboxResponseFactory;
import com.pos.integrations.didox.support.DidoxInboxSyncRunner;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DidoxInboxServiceImpl implements DidoxInboxService {

    private final DidoxActiveConnection activeConnection;
    private final DidoxInboxDocumentRepository inboxRepository;
    private final TenantAccessSupport tenantAccess;
    private final DidoxInboxSyncRunner syncRunner;
    private final DidoxInboxResponseFactory inboxResponseFactory;

    @Override
    @Transactional
    public DidoxSyncResultResponse syncIncoming(Integer companyId) {
        Integer id = requireCompany(companyId);
        syncRunner.assertIntegrationEnabled();
        DidoxConnection connection = activeConnection.requireActive(id);
        User actor = tenantAccess.currentUser();
        return syncRunner.run(connection, actor != null ? actor.getId() : null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DidoxInboxDocumentResponse> list(Integer companyId, Pageable pageable) {
        Integer id = requireCompany(companyId);
        return inboxResponseFactory.mapPage(
            inboxRepository.findByCompanyIdOrderByDocDateDescFetchedAtDesc(id, pageable)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public DidoxInboxDetailResponse get(Integer companyId, UUID inboxId) {
        Integer id = requireCompany(companyId);
        DidoxInboxDocument row = inboxRepository.findByIdAndCompanyId(inboxId, id)
            .orElseThrow(() -> PosExceptions.notFound("DidoxInboxDocument", inboxId));
        return new DidoxInboxDetailResponse(inboxResponseFactory.of(row), row.getRawJson());
    }

    private Integer requireCompany(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        return companyId;
    }
}
