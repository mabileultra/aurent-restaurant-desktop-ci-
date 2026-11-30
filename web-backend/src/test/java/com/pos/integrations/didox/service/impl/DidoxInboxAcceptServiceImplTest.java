package com.pos.integrations.didox.service.impl;

import com.pos.entity.Company;
import com.pos.entity.Store;
import com.pos.entity.User;
import com.pos.exception.BadRequestException;
import com.pos.integrations.didox.client.DidoxPharmacyAcceptClient;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxReceiptVertical;
import com.pos.integrations.didox.dto.DidoxAcceptRequest;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.support.DidoxAcceptStoreGuard;
import com.pos.security.CurrentUserProvider;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.service.support.TenantAccessSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxAcceptServiceImplTest {

    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private DidoxDocumentReceiptRepository receiptLinkRepository;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private DidoxAcceptStoreGuard storeGuard;
    @Mock
    private DidoxPharmacyAcceptClient pharmacyClient;
    @Mock
    private CurrentUserProvider currentUserProvider;

    private DidoxInboxAcceptServiceImpl service;
    private final CatalogIsolationSupport isolation = new CatalogIsolationSupport();

    @BeforeEach
    void setUp() {
        service = new DidoxInboxAcceptServiceImpl(
            inboxRepository,
            receiptLinkRepository,
            tenantAccess,
            storeGuard,
            isolation,
            pharmacyClient,
            currentUserProvider
        );
    }

    @Test
    void groceryAcceptRejectedInFavorOfImport() {
        UUID inboxId = UUID.randomUUID();
        Company company = new Company();
        company.setId(10);
        Store store = new Store();
        store.setId(5);
        store.setName("Shop");
        store.setBusinessType("RETAIL");
        store.setCompany(company);
        store.setActive(true);

        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("D1")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .rawJson("{\"items\":[]}")
            .build();

        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.empty());
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(storeGuard.requireStore(10, 5)).thenReturn(store);

        assertThrows(BadRequestException.class,
            () -> service.accept(10, inboxId, new DidoxAcceptRequest(5)));
    }

    @Test
    void pharmacyPrepareCreatesDraftLinkWithoutAccepted() {
        UUID inboxId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        Company company = new Company();
        company.setId(10);
        Store store = new Store();
        store.setId(7);
        store.setName("Apteka");
        store.setBusinessType("PHARMACY");
        store.setCompany(company);
        store.setActive(true);

        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("D2")
            .docNumber("INV-2")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .rawJson("{\"items\":[{\"name\":\"A\",\"quantity\":\"1\",\"price\":\"100\"}]}")
            .build();

        User user = new User();
        user.setId(UUID.randomUUID());

        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.empty());
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));
        when(storeGuard.requireStore(10, 7)).thenReturn(store);
        when(currentUserProvider.requireCurrentUser()).thenReturn(user);
        when(pharmacyClient.accept(any())).thenReturn(
            new DidoxPharmacyAcceptClient.Response(receiptId, "PH-1", "DRAFT", 0)
        );
        when(receiptLinkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxAcceptResponse resp = service.accept(10, inboxId, new DidoxAcceptRequest(7));

        assertEquals(DidoxReceiptVertical.PHARMACY, resp.vertical());
        assertEquals("DRAFT", resp.receiptStatus());
        assertEquals(receiptId, resp.receiptId());
        assertFalse(resp.alreadyAccepted());
        assertEquals(DidoxInboxAurentStatus.NEW, doc.getAurentStatus());
        verify(pharmacyClient).accept(any());

        ArgumentCaptor<DidoxDocumentReceipt> cap = ArgumentCaptor.forClass(DidoxDocumentReceipt.class);
        verify(receiptLinkRepository).save(cap.capture());
        assertEquals(inboxId, cap.getValue().getInboxDocumentId());
    }

    @Test
    void alreadyLinkedIsIdempotent() {
        UUID inboxId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        DidoxDocumentReceipt link = DidoxDocumentReceipt.builder()
            .id(UUID.randomUUID())
            .companyId(10)
            .inboxDocumentId(inboxId)
            .storeId(7)
            .vertical(DidoxReceiptVertical.PHARMACY)
            .receiptId(receiptId)
            .receiptNumber("PH-9")
            .receiptStatus("DRAFT")
            .build();
        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.of(link));
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(
            DidoxInboxDocument.builder()
                .id(inboxId)
                .companyId(10)
                .didoxDocId("D")
                .aurentStatus(DidoxInboxAurentStatus.NEW)
                .rawJson("{}")
                .build()
        ));

        DidoxAcceptResponse resp = service.accept(10, inboxId, new DidoxAcceptRequest(7));

        assertFalse(resp.alreadyAccepted());
        assertEquals(receiptId, resp.receiptId());
        assertTrue(DidoxReceiptVertical.PHARMACY.equals(resp.vertical()));
    }
}
