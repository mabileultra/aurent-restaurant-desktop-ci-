package com.pos.integrations.didox.support;

import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxResponseFactoryTest {

    @Mock
    private DidoxDocumentReceiptRepository receiptLinkRepository;

    @Test
    void attachesLinkedReceipt() {
        UUID inboxId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(1)
            .didoxDocId("D1")
            .aurentStatus(DidoxInboxAurentStatus.ACCEPTED)
            .rawJson("{}")
            .build();
        DidoxDocumentReceipt link = DidoxDocumentReceipt.builder()
            .id(UUID.randomUUID())
            .companyId(1)
            .inboxDocumentId(inboxId)
            .storeId(7)
            .vertical("PHARMACY")
            .receiptId(receiptId)
            .receiptNumber("PH-12")
            .receiptStatus("DRAFT")
            .build();
        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.of(link));

        DidoxInboxDocumentResponse resp = new DidoxInboxResponseFactory(receiptLinkRepository).of(doc);

        assertEquals(DidoxInboxAurentStatus.ACCEPTED, resp.aurentStatus());
        assertEquals("PH-12", resp.receiptNumber());
        assertEquals("DRAFT", resp.receiptStatus());
        assertEquals(receiptId, resp.receiptId());
        assertEquals(7, resp.receiptStoreId());
    }

    @Test
    void withoutLinkLeavesReceiptNull() {
        UUID inboxId = UUID.randomUUID();
        DidoxInboxDocument doc = DidoxInboxDocument.builder()
            .id(inboxId)
            .companyId(1)
            .didoxDocId("D2")
            .aurentStatus(DidoxInboxAurentStatus.NEW)
            .rawJson("{}")
            .build();
        when(receiptLinkRepository.findByInboxDocumentId(inboxId)).thenReturn(Optional.empty());

        DidoxInboxDocumentResponse resp = new DidoxInboxResponseFactory(receiptLinkRepository).of(doc);

        assertNull(resp.receiptNumber());
        assertEquals(DidoxInboxAurentStatus.NEW, resp.aurentStatus());
    }
}
