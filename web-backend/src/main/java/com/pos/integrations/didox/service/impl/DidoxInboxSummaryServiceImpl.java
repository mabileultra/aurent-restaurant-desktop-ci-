package com.pos.integrations.didox.service.impl;

import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.dto.DidoxInboxSummaryResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.service.DidoxInboxSummaryService;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DidoxInboxSummaryServiceImpl implements DidoxInboxSummaryService {

    private final DidoxInboxDocumentRepository inboxRepository;
    private final DidoxConnectionRepository connectionRepository;
    private final TenantAccessSupport tenantAccess;

    @Override
    public DidoxInboxSummaryResponse summary(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        long newCount = inboxRepository.countByCompanyIdAndAurentStatus(
            companyId, DidoxInboxAurentStatus.NEW
        );
        DidoxConnection row = connectionRepository.findByCompanyId(companyId).orElse(null);
        if (row == null || DidoxConnectionStatus.DISABLED.equals(row.getStatus())) {
            return new DidoxInboxSummaryResponse(newCount, false, null, false);
        }
        boolean needsReauth = DidoxConnectionStatus.NEEDS_REAUTH.equals(row.getStatus());
        boolean connected = DidoxConnectionStatus.ACTIVE.equals(row.getStatus()) || needsReauth;
        return new DidoxInboxSummaryResponse(newCount, needsReauth, row.getStatus(), connected);
    }
}
