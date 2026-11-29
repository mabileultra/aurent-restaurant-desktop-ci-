package com.pos.integrations.didox.service.impl;

import com.pos.entity.User;
import com.pos.integrations.didox.client.DidoxPartnerDocumentActions;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxSignatureOpStatus;
import com.pos.integrations.didox.domain.DidoxSignatureOperationType;
import com.pos.integrations.didox.dto.DidoxRejectChallengeRequest;
import com.pos.integrations.didox.dto.DidoxRejectRequest;
import com.pos.integrations.didox.dto.DidoxSignRequest;
import com.pos.integrations.didox.dto.DidoxSignatureResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.entity.DidoxSignatureOperation;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.repository.DidoxSignatureOperationRepository;
import com.pos.integrations.didox.support.DidoxActiveConnection;
import com.pos.integrations.didox.support.DidoxSignatureOpWriter;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.TenantAccessSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxSignServiceImplTest {

    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private DidoxSignatureOperationRepository signatureRepository;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private DidoxActiveConnection activeConnection;
    @Mock
    private DidoxPartnerDocumentActions documentActions;
    @Mock
    private DidoxSignatureOpWriter opWriter;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private DidoxInboxSignServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DidoxInboxSignServiceImpl(
            inboxRepository,
            signatureRepository,
            tenantAccess,
            activeConnection,
            documentActions,
            opWriter,
            currentUserProvider
        );
    }

    @Test
    void signJoinsAndUpdatesStatus() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("DOC1")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .build();
        DidoxConnection conn = DidoxConnection.builder().userKey("uk").build();
        User user = new User();
        user.setId(UUID.randomUUID());

        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            inboxId, DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS
        )).thenReturn(Optional.empty());
        when(currentUserProvider.requireCurrentUser()).thenReturn(user);
        when(activeConnection.requireActive(10)).thenReturn(conn);
        when(documentActions.fetchToSign("uk", "DOC1")).thenReturn("tosign-payload");
        when(documentActions.joinSignatures("tosign-payload", "tsig")).thenReturn("joined");
        when(opWriter.write(any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(DidoxSignatureOperation.builder().id(UUID.randomUUID()).build());
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxSignatureResponse resp = service.sign(10, inboxId, new DidoxSignRequest("tsig"));

        assertEquals(DidoxSignatureOperationType.SIGN, resp.operation());
        assertEquals(DidoxInboxAurentStatus.SIGNED, resp.aurentStatus());
        assertFalse(resp.alreadyDone());
        verify(documentActions).signDocument("uk", "DOC1", "joined");
        verify(opWriter).write(
            eq(10), eq(inboxId), eq("DOC1"),
            eq(DidoxSignatureOperationType.SIGN), eq(DidoxSignatureOpStatus.SUCCESS),
            isNull(), isNull(), eq(user.getId())
        );
    }

    @Test
    void signKeepsAcceptedStatus() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("DOC1")
            .aurentStatus(DidoxInboxAurentStatus.ACCEPTED)
            .build();
        DidoxConnection conn = DidoxConnection.builder().userKey("uk").build();
        User user = new User();
        user.setId(UUID.randomUUID());

        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            any(), any(), any()
        )).thenReturn(Optional.empty());
        when(currentUserProvider.requireCurrentUser()).thenReturn(user);
        when(activeConnection.requireActive(10)).thenReturn(conn);
        when(documentActions.fetchToSign("uk", "DOC1")).thenReturn("t");
        when(documentActions.joinSignatures("t", "s")).thenReturn("j");
        when(opWriter.write(any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(DidoxSignatureOperation.builder().id(UUID.randomUUID()).build());

        DidoxSignatureResponse resp = service.sign(10, inboxId, new DidoxSignRequest("s"));

        assertEquals(DidoxInboxAurentStatus.ACCEPTED, resp.aurentStatus());
    }

    @Test
    void rejectChallengeUsesTosign() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("DOC2")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .build();
        DidoxConnection conn = DidoxConnection.builder().userKey("uk").build();
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(activeConnection.requireActive(10)).thenReturn(conn);
        when(documentActions.toSignAction("uk", "DOC2", "reject", "bad")).thenReturn("b64");

        var resp = service.rejectChallenge(10, inboxId, new DidoxRejectChallengeRequest("bad"));

        assertEquals("b64", resp.dataToSign());
        assertEquals("bad", resp.comment());
    }

    @Test
    void rejectSetsRejected() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("DOC2")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .build();
        DidoxConnection conn = DidoxConnection.builder().userKey("uk").build();
        User user = new User();
        user.setId(UUID.randomUUID());

        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            any(), any(), any()
        )).thenReturn(Optional.empty());
        when(currentUserProvider.requireCurrentUser()).thenReturn(user);
        when(activeConnection.requireActive(10)).thenReturn(conn);
        when(opWriter.write(any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(DidoxSignatureOperation.builder().id(UUID.randomUUID()).build());
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxSignatureResponse resp = service.reject(10, inboxId, new DidoxRejectRequest("sig", "reason"));

        assertEquals(DidoxInboxAurentStatus.REJECTED, resp.aurentStatus());
        assertFalse(resp.alreadyDone());
        verify(documentActions).rejectDocument("uk", "DOC2", "sig", "reason");
    }

    @Test
    void alreadySignedIsIdempotent() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("DOC1")
            .aurentStatus(DidoxInboxAurentStatus.SIGNED)
            .build();
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(signatureRepository.findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
            inboxId, DidoxSignatureOperationType.SIGN, DidoxSignatureOpStatus.SUCCESS
        )).thenReturn(Optional.of(DidoxSignatureOperation.builder().id(UUID.randomUUID()).build()));

        DidoxSignatureResponse resp = service.sign(10, inboxId, new DidoxSignRequest("x"));

        assertTrue(resp.alreadyDone());
    }
}
