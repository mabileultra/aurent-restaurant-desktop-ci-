package com.pos.integrations.didox.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DidoxIncomingListReadTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void readsIncomingRows() throws Exception {
        var root = mapper.readTree("""
            {
              "data": [
                {
                  "doc_id": "ABC123",
                  "name": "70",
                  "doc_date": "2024-12-18",
                  "doc_status": 2,
                  "doctype": "002",
                  "partnerTin": "302936161",
                  "partnerCompany": "Supplier LLC",
                  "contract_number": "1"
                }
              ]
            }
            """);
        List<DidoxIncomingDocRef> rows = DidoxIncomingListRead.fromListResponse(root);
        assertEquals(1, rows.size());
        assertEquals("ABC123", rows.get(0).docId());
        assertEquals("70", rows.get(0).name());
        assertEquals(2, rows.get(0).docStatus());
    }
}
