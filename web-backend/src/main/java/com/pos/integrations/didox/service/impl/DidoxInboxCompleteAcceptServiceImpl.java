package com.pos.integrations.didox.service.impl;

import com.pos.entity.Store;
import com.pos.entity.User;
import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxReceiptVertical;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.dto.DidoxCompleteAcceptRequest;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.service.DidoxInboxCompleteAcceptService;
import com.pos.integrations.didox.support.DidoxAcceptStoreGuard;
import com.pos.integrations.didox.support.DidoxCompleteAcceptReceiptResolver;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DidoxInboxCompleteAcceptServiceImpl implements DidoxInboxCompleteAcceptService {

    private static final Set<String> COMPLETABLE = Set.of(
        DidoxInboxAurentStatus.NEW,
        DidoxInboxAurentStatus.REVIEW,
        DidoxInboxAurentStatus.SIGNED
    );

    private final DidoxInboxDocumentRepository inboxRepository;
    private final DidoxDocumentReceiptRepository receiptLinkRepository;
    private final TenantAccessSupport tenantAccess;
    private final DidoxAcceptStoreGuard storeGuard;
    private final CatalogIsolationSupport catalogIsolation;
    private final DidoxCompleteAcceptReceiptResolver receiptResolver;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional
    public DidoxAcceptResponse complete(Integer companyId, UUID inboxId, DidoxCompleteAcceptRequest request) {
        Integer cid = requireCompany(companyId);
        if (inboxId == null) {
            throw PosExceptions.badRequest("inboxId is required");
        }
        if (request == null || request.storeId() == null) {
            throw PosExceptions.badRequest("storeId is required");
        }

        DidoxInboxDocument doc = inboxRepository.findByIdAndCompanyId(inboxId, cid)
            .orElseThrow(() -> PosExceptions.notFound("DidoxInboxDocument", inboxId));

        Optional<DidoxDocumentReceipt> existing = receiptLinkRepository.findByInboxDocumentId(inboxId);
        if (existing.isPresent()) {
            DidoxDocumentReceipt link = existing.get();
            if (!cid.equals(link.getCompanyId())) {
                throw PosExceptions.notFound("DidoxInboxDocument", inboxId);
            }
            if (DidoxInboxAurentStatus.ACCEPTED.equals(doc.getAurentStatus())) {
                return toResponse(link, true);
            }
            Instant now = Instant.now();
            if (request.receiptId() != null && !request.receiptId().equals(link.getReceiptId())) {
                DidoxCompleteAcceptReceiptResolver.Resolved resolved =
                    receiptResolver.resolve(cid, request.storeId(), request);
                link.setReceiptId(resolved.receiptId());
                link.setReceiptNumber(resolved.receiptNumber());
                link.setReceiptStatus(resolved.receiptStatus());
                link.setStoreId(request.storeId());
            }
            doc.setAurentStatus(DidoxInboxAurentStatus.ACCEPTED);
            doc.setUpdatedAt(now);
            inboxRepository.save(doc);
            receiptLinkRepository.save(link);
            return toResponse(link, false);
        }

        if (DidoxInboxAurentStatus.ACCEPTED.equals(doc.getAurentStatus())) {
            throw PosExceptions.conflict("Document already accepted without receipt link");
        }
        if (!COMPLETABLE.contains(doc.getAurentStatus())) {
            throw PosExceptions.badRequest("Document status does not allow accept: " + doc.getAurentStatus());
        }

        Store store = storeGuard.requireStore(cid, request.storeId());
        User user = currentUserProvider.requireCurrentUser();
        boolean pharmacy = catalogIsolation.isPharmacyStore(store);
        DidoxCompleteAcceptReceiptResolver.Resolved resolved =
            receiptResolver.resolve(cid, store.getId(), request);

        Instant now = Instant.now();
        DidoxDocumentReceipt link = DidoxDocumentReceipt.builder()
            .id(UUID.randomUUID())
            .companyId(cid)
            .inboxDocumentId(doc.getId())
            .storeId(store.getId())
            .vertical(pharmacy ? DidoxReceiptVertical.PHARMACY : DidoxReceiptVertical.GROCERY)
            .receiptId(resolved.receiptId())
            .receiptNumber(resolved.receiptNumber())
            .receiptStatus(resolved.receiptStatus())
            .createdAt(now)
            .createdByUserId(user.getId())
            .build();
        receiptLinkRepository.save(link);

        doc.setAurentStatus(DidoxInboxAurentStatus.ACCEPTED);
        doc.setUpdatedAt(now);
        inboxRepository.save(doc);

        return toResponse(link, false);
    }

    private DidoxAcceptResponse toResponse(DidoxDocumentReceipt link, boolean alreadyAccepted) {
        return new DidoxAcceptResponse(
            link.getInboxDocumentId(),
            link.getStoreId(),
            link.getVertical(),
            link.getReceiptId(),
            link.getReceiptNumber(),
            link.getReceiptStatus(),
            alreadyAccepted
        );
    }

    private Integer requireCompany(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        return companyId;
    }
}
