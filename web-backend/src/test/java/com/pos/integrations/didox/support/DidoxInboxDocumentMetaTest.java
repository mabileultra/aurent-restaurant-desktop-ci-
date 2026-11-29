package com.pos.integrations.didox.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DidoxInboxDocumentMetaTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void readsLowercaseDidoxPartnerPayload() throws Exception {
        var root = mapper.readTree("""
            {
              "data": {
                "json": {
                  "sellertin": "310529901",
                  "seller": { "name": "DIDOX TECH MCHJ", "tin": "310529901" },
                  "facturadoc": { "facturano": "SF-9", "facturadate": "2025-09-08" },
                  "contractdoc": { "contractno": "C-1", "contractdate": "2025-09-01" },
                  "productlist": { "deliverysumwithvat": 4424.00 }
                },
                "document": { "doctype": "002", "doc_status": 1, "name": "SF-9" },
                "toSign": null
              }
            }
            """);
        DidoxInboxDocumentMeta meta = DidoxInboxDocumentMeta.from(root, null);
        assertEquals("SF-9", meta.docNumber());
        assertEquals("2025-09-08", meta.docDate().toString());
        assertEquals("002", meta.docType());
        assertEquals(1, meta.didoxStatus());
        assertEquals("310529901", meta.partnerTin());
        assertEquals("DIDOX TECH MCHJ", meta.partnerName());
        assertEquals("C-1", meta.contractNumber());
        assertEquals(0, new BigDecimal("4424.00").compareTo(meta.totalWithVat()));
        assertNotNull(meta);
    }

    @Test
    void fallsBackToListPartnerCompany() throws Exception {
        var root = mapper.readTree("{\"data\":{\"json\":{}}}");
        DidoxIncomingDocRef list = new DidoxIncomingDocRef(
            "D1", "70", "2024-12-18", 1, "002", "302936161", "VENKON", "1"
        );
        DidoxInboxDocumentMeta meta = DidoxInboxDocumentMeta.from(root, list);
        assertEquals("VENKON", meta.partnerName());
        assertEquals("302936161", meta.partnerTin());
    }
}
