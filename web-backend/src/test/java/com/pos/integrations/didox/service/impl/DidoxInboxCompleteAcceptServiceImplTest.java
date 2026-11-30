package com.pos.integrations.didox.service.impl;

import com.pos.entity.Company;
import com.pos.entity.Store;
import com.pos.entity.User;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxReceiptVertical;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.dto.DidoxCompleteAcceptRequest;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.support.DidoxAcceptStoreGuard;
import com.pos.integrations.didox.support.DidoxCompleteAcceptReceiptResolver;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.CatalogIsolationSupport;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxCompleteAcceptServiceImplTest {

    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private DidoxDocumentReceiptRepository receiptLinkRepository;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private DidoxAcceptStoreGuard storeGuard;
    @Mock
    private DidoxCompleteAcceptReceiptResolver receiptResolver;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private DidoxInboxCompleteAcceptServiceImpl service;
    private final CatalogIsolationSupport isolation = new CatalogIsolationSupport();

    @BeforeEach
    void setUp() {
        service = new DidoxInboxCompleteAcceptServiceImpl(
            inboxRepository,
            receiptLinkRepository,
            tenantAccess,
            storeGuard,
            isolation,
            receiptResolver,
            currentUserProvider
        );
    }

    @Test
    void pharmacyCompleteMarksAcceptedOnExistingLink() {
        UUID inboxId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("D")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .rawJson("{}")
            .build();
        DidoxDocumentReceipt link = DidoxDocumentReceipt.builder()
            .id(UUID.randomUUID())
            .companyId(10)
            .inboxDocumentId(inboxId)
            .storeId(7)
            .vertical(DidoxReceiptVertical.PHARMACY)
            .receiptId(receiptId)
            .receiptNumber("PH-1")
            .receiptStatus("DRAFT")
            .build();

        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.of(link));
        when(receiptLinkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxAcceptResponse resp = service.complete(
            10, inboxId, new DidoxCompleteAcceptRequest(7, receiptId, null)
        );

        assertFalse(resp.alreadyAccepted());
        assertEquals(DidoxInboxAurentStatus.ACCEPTED, doc.getAurentStatus());
        verify(inboxRepository).save(doc);
    }

    @Test
    void groceryCompleteCreatesLink() {
        UUID inboxId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        Company company = new Company();
        company.setId(10);
        Store store = new Store();
        store.setId(5);
        store.setBusinessType("RETAIL");
        store.setCompany(company);
        store.setActive(true);
        User user = new User();
        user.setId(UUID.randomUUID());

        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("G1")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .rawJson("{}")
            .build();

        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.empty());
        when(storeGuard.requireStore(10, 5)).thenReturn(store);
        when(currentUserProvider.requireCurrentUser()).thenReturn(user);
        when(receiptResolver.resolve(eq(10), eq(5), any()))
            .thenReturn(new DidoxCompleteAcceptReceiptResolver.Resolved(receiptId, "REC-1", "POSTED"));
        when(receiptLinkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxAcceptResponse resp = service.complete(
            10, inboxId, new DidoxCompleteAcceptRequest(5, null, "REC-1")
        );

        assertEquals(DidoxReceiptVertical.GROCERY, resp.vertical());
        assertEquals("REC-1", resp.receiptNumber());
        assertEquals(DidoxInboxAurentStatus.ACCEPTED, doc.getAurentStatus());
        assertTrue(!resp.alreadyAccepted());
    }
}
