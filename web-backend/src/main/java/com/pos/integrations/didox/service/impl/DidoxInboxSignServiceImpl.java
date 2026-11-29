package com.pos.integrations.didox.service.impl;

import com.pos.entity.User;
import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.client.DidoxPartnerDocumentActions;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxSignatureOpStatus;
import com.pos.integrations.didox.domain.DidoxSignatureOperationType;
import com.pos.integrations.didox.dto.DidoxRejectChallengeRequest;
import com.pos.integrations.didox.dto.DidoxRejectChallengeResponse;
import com.pos.integrations.didox.dto.DidoxRejectRequest;
import com.pos.integrations.didox.dto.DidoxSignChallengeResponse;
import com.pos.integrations.didox.dto.DidoxSignRequest;
import com.pos.integrations.didox.dto.DidoxSignatureResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.repository.DidoxSignatureOperationRepository;
import com.pos.integrations.didox.service.DidoxInboxSignService;
import com.pos.integrations.didox.support.DidoxActiveConnection;
import com.pos.integrations.didox.support.DidoxSignatureOpWriter;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DidoxInboxSignServiceImpl implements DidoxInboxSignService {

    private static final Set<String> BLOCKED_FOR_SIGN = Set.of(
        DidoxInboxAurentStatus.REJECTED
    );

    private final DidoxInboxDocumentRepository inboxRepository;
    private final DidoxSignatureOperationRepository signatureRepository;
    private final TenantAccessSupport tenantAccess;
    private final DidoxActiveConnection activeConnection;
    private final DidoxPartnerDocumentActions documentActions;
    private final DidoxSignatureOpWriter opWriter;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional(readOnly = true)
    public DidoxSignChallengeResponse signChallenge(Integer companyId, UUID inboxId) {
        Integer cid = requireCompany(companyId);
        DidoxInboxDocument doc = requireDoc(cid, inboxId);
        assertNotRejected(doc);
        DidoxConnection conn = activeConnection.requireActive(cid);
        String base64 = documentActions.fetchDocumentBase64(conn.getUserKey(), doc.getDidoxDocId());
        String toSign = documentActions.fetchToSign(conn.getUserKey(), doc.getDidoxDocId());
        return new DidoxSignChallengeResponse(doc.getId(), doc.getDidoxDocId(), base64, toSign);
    }

    @Override
    @Transactional
    public DidoxSignatureResponse sign(Integer companyId, UUID inboxId, DidoxSignRequest request) {
        Integer cid = requireCompany(companyId);
        if (request == null || !StringUtils.hasText(request.signature())) {
            throw PosExceptions.badRequest("signature is required");
        }
        DidoxInboxDocument doc = requireDoc(cid, inboxId);
        assertNotRejected(doc);

        var existing = signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            doc.getId(), DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS
        );
        if (existing.isPresent()) {
            return new DidoxSignatureResponse(
                doc.getId(), DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS,
                doc.getAurentStatus(), true
            );
        }

        User user = currentUserProvider.requireCurrentUser();
        DidoxConnection conn = activeConnection.requireActive(cid);
        try {
            String toSign = documentActions.fetchToSign(conn.getUserKey(), doc.getDidoxDocId());
            String joined = documentActions.joinSignatures(toSign, request.signature().trim());
            documentActions.signDocument(conn.getUserKey(), doc.getDidoxDocId(), joined);
            opWriter.write(
                cid, doc.getId(), doc.getDidoxDocId(),
                DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS,
                null, null, user.getId()
            );
            if (!DidoxInboxAurentStatus.ACCEPTED.equals(doc.getAurentStatus())) {
                doc.setAurentStatus(DidoxInboxAurentStatus.SIGNED);
                doc.setUpdatedAt(Instant.now());
                inboxRepository.save(doc);
            }
            return new DidoxSignatureResponse(
                doc.getId(), DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS,
                doc.getAurentStatus(), false
            );
        } catch (RuntimeException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            opWriter.write(
                cid, doc.getId(), doc.getDidoxDocId(),
                DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.FAILED,
                null, msg, user.getId()
            );
            if (msg.contains("session expired")) {
                activeConnection.markNeedsReauth(conn);
            }
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DidoxRejectChallengeResponse rejectChallenge(
        Integer companyId,
        UUID inboxId,
        DidoxRejectChallengeRequest request
    ) {
        Integer cid = requireCompany(companyId);
        if (request == null || !StringUtils.hasText(request.comment())) {
            throw PosExceptions.badRequest("comment is required");
        }
        DidoxInboxDocument doc = requireDoc(cid, inboxId);
        DidoxConnection conn = activeConnection.requireActive(cid);
        String dataToSign = documentActions.toSignAction(
            conn.getUserKey(), doc.getDidoxDocId(), "reject", request.comment().trim()
        );
        return new DidoxRejectChallengeResponse(
            doc.getId(), doc.getDidoxDocId(), dataToSign, request.comment().trim()
        );
    }

    @Override
    @Transactional
    public DidoxSignatureResponse reject(Integer companyId, UUID inboxId, DidoxRejectRequest request) {
        Integer cid = requireCompany(companyId);
        if (request == null || !StringUtils.hasText(request.signature()) || !StringUtils.hasText(request.comment())) {
            throw PosExceptions.badRequest("signature and comment are required");
        }
        DidoxInboxDocument doc = requireDoc(cid, inboxId);

        var existing = signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            doc.getId(), DidoxSignatureOperationType.REJECT, DidoxSignatureOpStatus.SUCCESS
        );
        if (existing.isPresent() || DidoxInboxAurentStatus.REJECTED.equals(doc.getAurentStatus())) {
            return new DidoxSignatureResponse(
                doc.getId(), DidoxSignatureOperationType.REJECT, DidoxSignatureOpStatus.SUCCESS,
                DidoxInboxAurentStatus.REJECTED, true
            );
        }

        User user = currentUserProvider.requireCurrentUser();
        DidoxConnection conn = activeConnection.requireActive(cid);
        String comment = request.comment().trim();
        try {
            documentActions.rejectDocument(
                conn.getUserKey(), doc.getDidoxDocId(), request.signature().trim(), comment
            );
            opWriter.write(
                cid, doc.getId(), doc.getDidoxDocId(),
                DidoxSignatureOperationType.REJECT, DidoxSignatureOpStatus.SUCCESS,
                comment, null, user.getId()
            );
            doc.setAurentStatus(DidoxInboxAurentStatus.REJECTED);
            doc.setUpdatedAt(Instant.now());
            inboxRepository.save(doc);
            return new DidoxSignatureResponse(
                doc.getId(), DidoxSignatureOperationType.REJECT, DidoxSignatureOpStatus.SUCCESS,
                doc.getAurentStatus(), false
            );
        } catch (RuntimeException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            opWriter.write(
                cid, doc.getId(), doc.getDidoxDocId(),
                DidoxSignatureOperationType.REJECT, DidoxSignatureOpStatus.FAILED,
                comment, msg, user.getId()
            );
            if (msg.contains("session expired")) {
                activeConnection.markNeedsReauth(conn);
            }
            throw ex;
        }
    }

    private void assertNotRejected(DidoxInboxDocument doc) {
        if (BLOCKED_FOR_SIGN.contains(doc.getAurentStatus())) {
            throw PosExceptions.badRequest("Document is rejected and cannot be signed");
        }
    }

    private DidoxInboxDocument requireDoc(Integer companyId, UUID inboxId) {
        if (inboxId == null) {
            throw PosExceptions.badRequest("inboxId is required");
        }
        return inboxRepository.findByIdAndCompanyId(inboxId, companyId)
            .orElseThrow(() -> PosExceptions.notFound("DidoxInboxDocument", inboxId));
    }

    private Integer requireCompany(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        return companyId;
    }
}
