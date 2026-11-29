package com.pos.integrations.didox.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class DidoxIncomingListRead {

    private DidoxIncomingListRead() {}

    public static List<DidoxIncomingDocRef> fromListResponse(JsonNode root) {
        List<DidoxIncomingDocRef> out = new ArrayList<>();
        if (root == null) {
            return out;
        }
        JsonNode data = root.path("data");
        if (!data.isArray()) {
            return out;
        }
        for (JsonNode row : data) {
            String docId = firstText(row, "doc_id", "docId", "_id", "id");
            if (!StringUtils.hasText(docId)) {
                continue;
            }
            Integer status = row.path("doc_status").isMissingNode()
                ? (row.path("status").isNumber() ? row.path("status").asInt() : null)
                : row.path("doc_status").asInt();
            out.add(new DidoxIncomingDocRef(
                docId.trim(),
                firstText(row, "name", "doc_name", "number"),
                firstText(row, "doc_date", "docDate", "date"),
                status,
                firstText(row, "doctype", "doc_type", "docType"),
                firstText(row, "partnerTin", "partner_tin", "sellerTin"),
                firstText(row, "partnerCompany", "partnerName", "partner_name", "sellerName"),
                firstText(row, "contract_number", "contractNumber")
            ));
        }
        return out;
    }

    private static String firstText(JsonNode row, String... fields) {
        for (String f : fields) {
            JsonNode n = row.path(f);
            if (!n.isMissingNode() && !n.isNull()) {
                String v = n.asText(null);
                if (StringUtils.hasText(v)) {
                    return v.trim();
                }
            }
        }
        return null;
    }
}
