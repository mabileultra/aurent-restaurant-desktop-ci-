package com.pos.integrations.didox.service.impl;

import com.pos.entity.Store;
import com.pos.entity.User;
import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.client.DidoxPharmacyAcceptClient;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxReceiptVertical;
import com.pos.integrations.didox.dto.DidoxAcceptRequest;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.service.DidoxInboxAcceptService;
import com.pos.integrations.didox.support.DidoxAcceptStoreGuard;
import com.pos.integrations.didox.support.DidoxGroceryAcceptWriter;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DidoxInboxAcceptServiceImpl implements DidoxInboxAcceptService {

    private static final Set<String> ACCEPTABLE = Set.of(
        DidoxInboxAurentStatus.NEW,
        DidoxInboxAurentStatus.REVIEW
    );

    private final DidoxInboxDocumentRepository inboxRepository;
    private final DidoxDocumentReceiptRepository receiptLinkRepository;
    private final TenantAccessSupport tenantAccess;
    private final DidoxAcceptStoreGuard storeGuard;
    private final CatalogIsolationSupport catalogIsolation;
    private final DidoxGroceryAcceptWriter groceryWriter;
    private final DidoxPharmacyAcceptClient pharmacyClient;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional
    public DidoxAcceptResponse accept(Integer companyId, UUID inboxId, DidoxAcceptRequest request) {
        Integer cid = requireCompany(companyId);
        if (inboxId == null) {
            throw PosExceptions.badRequest("inboxId is required");
        }
        if (request == null || request.storeId() == null) {
            throw PosExceptions.badRequest("storeId is required");
        }

        Optional<DidoxDocumentReceipt> existing = receiptLinkRepository.findByInboxDocumentId(inboxId);
        if (existing.isPresent()) {
            DidoxDocumentReceipt link = existing.get();
            if (!cid.equals(link.getCompanyId())) {
                throw PosExceptions.notFound("DidoxInboxDocument", inboxId);
            }
            return toResponse(link, true);
        }

        DidoxInboxDocument doc = inboxRepository.findByIdAndCompanyId(inboxId, cid)
            .orElseThrow(() -> PosExceptions.notFound("DidoxInboxDocument", inboxId));
        if (DidoxInboxAurentStatus.ACCEPTED.equals(doc.getAurentStatus())) {
            throw PosExceptions.conflict("Document already accepted without receipt link");
        }
        if (!ACCEPTABLE.contains(doc.getAurentStatus())) {
            throw PosExceptions.badRequest("Document status does not allow accept: " + doc.getAurentStatus());
        }

        Store store = storeGuard.requireStore(cid, request.storeId());
        User user = currentUserProvider.requireCurrentUser();
        boolean pharmacy = catalogIsolation.isPharmacyStore(store);

        UUID receiptId;
        String receiptNumber;
        String receiptStatus;
        String vertical;
        if (pharmacy) {
            vertical = DidoxReceiptVertical.PHARMACY;
            DidoxPharmacyAcceptClient.Response ph = pharmacyClient.accept(new DidoxPharmacyAcceptClient.Request(
                cid,
                user.getId(),
                store.getId(),
                doc.getRawJson(),
                doc.getDidoxDocId(),
                StringUtils.hasText(doc.getDocNumber()) ? doc.getDocNumber() : doc.getDidoxDocId(),
                doc.getDocDate(),
                doc.getContractNumber(),
                "Didox " + doc.getDidoxDocId()
            ));
            receiptId = ph.receiptId();
            receiptNumber = ph.receiptNumber();
            receiptStatus = StringUtils.hasText(ph.receiptStatus()) ? ph.receiptStatus() : "DRAFT";
        } else {
            vertical = DidoxReceiptVertical.GROCERY;
            DidoxGroceryAcceptWriter.Result gr = groceryWriter.accept(cid, store.getId(), doc);
            receiptId = gr.receiptId();
            receiptNumber = gr.receiptNumber();
            receiptStatus = gr.receiptStatus();
        }

        Instant now = Instant.now();
        DidoxDocumentReceipt link = DidoxDocumentReceipt.builder()
            .id(UUID.randomUUID())
            .companyId(cid)
            .inboxDocumentId(doc.getId())
            .storeId(store.getId())
            .vertical(vertical)
            .receiptId(receiptId)
            .receiptNumber(receiptNumber)
            .receiptStatus(receiptStatus)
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
