package com.pos.integrations.didox.service.impl;

import com.pos.catalog.entity.Product;
import com.pos.catalog.service.product.support.ProductByScanVariantsFinder;
import com.pos.entity.Company;
import com.pos.entity.Store;
import com.pos.integrations.didox.domain.DidoxPreviewMatchStatus;
import com.pos.integrations.didox.dto.DidoxInboxPreviewResponse;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import com.pos.integrations.didox.support.DidoxGroceryLineMatcher;
import com.pos.integrations.didox.support.DidoxInboxLineParser;
import com.pos.integrations.didox.support.DidoxInboxResponseFactory;
import com.pos.integrations.didox.support.DidoxPharmacyLinePreview;
import com.pos.repository.StoreRepository;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.service.support.TenantAccessSupport;
import com.pos.spreadsheet.parser.UzInvoiceJsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxPreviewServiceImplTest {

    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private ProductByScanVariantsFinder byScan;
    @Mock
    private DidoxDocumentReceiptRepository receiptLinkRepository;

    private DidoxInboxPreviewServiceImpl service;
    private final CatalogIsolationSupport isolation = new CatalogIsolationSupport();

    @BeforeEach
    void setUp() {
        DidoxInboxLineParser parser = new DidoxInboxLineParser(new UzInvoiceJsonParser(new ObjectMapper()));
        DidoxGroceryLineMatcher grocery = new DidoxGroceryLineMatcher(byScan, isolation);
        service = new DidoxInboxPreviewServiceImpl(
            inboxRepository,
            storeRepository,
            tenantAccess,
            isolation,
            parser,
            grocery,
            new DidoxPharmacyLinePreview(),
            new DidoxInboxResponseFactory(receiptLinkRepository)
        );
    }

    @Test
    void groceryMatchesByBarcode() {
        UUID inboxId = UUID.randomUUID();
        Company company = new Company();
        company.setId(10);
        Store store = new Store();
        store.setId(5);
        store.setName("Shop");
        store.setBusinessType("RETAIL");
        store.setCompany(company);

        when(storeRepository.findByIdWithCompany(5)).thenReturn(Optional.of(store));
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("D1")
            .aurentStatus("NEW")
            .rawJson("""
                {"items":[{"name":"Milk","barcode":"460123","quantity":"2","price":"10000","vat":"12"}]}
                """)
            .build();
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));

        Product product = new Product();
        product.setId(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
        product.setName("Milk 1L");
        when(byScan.find(eq(10), anyString())).thenReturn(Optional.of(product));

        DidoxInboxPreviewResponse preview = service.preview(10, inboxId, 5);

        assertEquals("GROCERY", preview.catalogVertical());
        assertEquals(1, preview.lines().size());
        assertEquals(DidoxPreviewMatchStatus.MATCHED, preview.lines().get(0).matchStatus());
        assertEquals(product.getId(), preview.lines().get(0).matchedProductId());
    }

    @Test
    void pharmacyDoesNotUseGroceryMatcher() {
        UUID inboxId = UUID.randomUUID();
        Company company = new Company();
        company.setId(10);
        Store store = new Store();
        store.setId(7);
        store.setName("Pharm");
        store.setBusinessType("PHARMACY");
        store.setCompany(company);
        when(storeRepository.findByIdWithCompany(7)).thenReturn(Optional.of(store));

        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(10)
            .didoxDocId("D2")
            .aurentStatus("NEW")
            .rawJson("""
                {"items":[{"name":"Aspirin","barcode":"111","quantity":"1","price":"5000","vat":"12"}]}
                """)
            .build();
        when(inboxRepository.findByIdAndCompanyId(inboxId, 10)).thenReturn(Optional.of(doc));

        DidoxInboxPreviewResponse preview = service.preview(10, inboxId, 7);

        assertEquals("PHARMACY", preview.catalogVertical());
        assertEquals(DidoxPreviewMatchStatus.PENDING_PHARMACY, preview.lines().get(0).matchStatus());
    }
}
