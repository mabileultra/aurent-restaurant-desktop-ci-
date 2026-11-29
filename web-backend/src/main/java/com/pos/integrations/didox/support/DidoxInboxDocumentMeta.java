package com.pos.integrations.didox.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Locale;

/**
 * Header fields from Didox document JSON (best-effort).
 * Real Partner API uses lowercase keys ({@code seller}, {@code facturadoc}, {@code productlist}).
 */
public record DidoxInboxDocumentMeta(
    String docNumber,
    LocalDate docDate,
    String docType,
    Integer didoxStatus,
    String partnerTin,
    String partnerName,
    String contractNumber,
    BigDecimal totalWithVat
) {
    public static DidoxInboxDocumentMeta from(JsonNode root, DidoxIncomingDocRef listRef) {
        JsonNode data = root == null ? null : (hasIgnoreCase(root, "data") ? child(root, "data") : root);
        JsonNode json = data != null && hasIgnoreCase(data, "json") ? child(data, "json") : data;
        if (json == null) {
            json = root;
        }
        JsonNode document = data != null ? child(data, "document") : null;
        JsonNode seller = json != null ? child(json, "seller") : null;
        JsonNode facturaDoc = json != null ? child(json, "facturadoc") : null;
        JsonNode contractDoc = json != null ? child(json, "contractdoc") : null;
        JsonNode productList = json != null ? child(json, "productlist") : null;

        String number = firstText(facturaDoc, "facturano", "FacturaNo", "number");
        if (!StringUtils.hasText(number)) {
            number = firstText(json, "FacturaNo", "DocumentName", "name", "facturaid");
        }
        if (!StringUtils.hasText(number)) {
            number = firstText(document, "name", "doc_name");
        }
        if (!StringUtils.hasText(number)) {
            number = firstText(data, "name", "doc_name");
        }
        if (!StringUtils.hasText(number) && listRef != null) {
            number = listRef.name();
        }

        LocalDate date = parseDate(firstText(facturaDoc, "facturadate", "FacturaDate"));
        if (date == null) {
            date = parseDate(firstText(json, "FacturaDate", "doc_date", "DocumentDate"));
        }
        if (date == null && listRef != null) {
            date = parseDate(listRef.docDate());
        }

        String type = firstText(document, "doctype", "doc_type");
        if (!StringUtils.hasText(type)) {
            type = firstText(data, "doctype", "doc_type");
        }
        if (!StringUtils.hasText(type) && listRef != null) {
            type = listRef.docType();
        }

        Integer status = intOrNull(document, "doc_status", "status");
        if (status == null) {
            status = intOrNull(data, "doc_status", "status");
        }
        if (status == null && listRef != null) {
            status = listRef.docStatus();
        }

        String partnerTin = firstText(seller, "tin", "Tin", "TIN");
        if (!StringUtils.hasText(partnerTin)) {
            partnerTin = firstText(json, "sellertin", "SellerTin");
        }
        if (!StringUtils.hasText(partnerTin)) {
            partnerTin = firstText(data, "partnerTin", "partner_tin");
        }
        if (!StringUtils.hasText(partnerTin) && listRef != null) {
            partnerTin = listRef.partnerTin();
        }

        String partnerName = firstText(seller, "name", "Name", "CompanyName");
        if (!StringUtils.hasText(partnerName)) {
            partnerName = firstText(data, "partnerCompany", "partnerName", "partner_name");
        }
        if (!StringUtils.hasText(partnerName) && listRef != null) {
            partnerName = listRef.partnerName();
        }

        String contract = firstText(contractDoc, "contractno", "ContractNo", "ContractName");
        if (!StringUtils.hasText(contract) && listRef != null) {
            contract = listRef.contractNumber();
        }

        BigDecimal total = decimalOrNull(productList, "deliverysumwithvat", "DeliverySumWithVat");
        if (total == null) {
            total = decimalOrNull(json, "deliverysumwithvat", "DeliverySumWithVat", "total", "sum");
        }
        if (total == null) {
            total = decimalOrNull(data, "total_delivery_sum_with_vat", "totalDeliverySumWithVat");
        }

        return new DidoxInboxDocumentMeta(
            number, date, type, status, partnerTin, partnerName, contract, total
        );
    }

    private static boolean hasIgnoreCase(JsonNode node, String key) {
        return child(node, key) != null;
    }

    private static JsonNode child(JsonNode node, String key) {
        if (node == null || !node.isObject() || key == null) {
            return null;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        Iterator<String> names = node.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            if (name != null && name.toLowerCase(Locale.ROOT).equals(lower)) {
                JsonNode v = node.get(name);
                return v == null || v.isNull() || v.isMissingNode() ? null : v;
            }
        }
        return null;
    }

    private static String firstText(JsonNode node, String... fields) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        for (String f : fields) {
            JsonNode n = child(node, f);
            if (n == null) {
                continue;
            }
            if (n.isValueNode()) {
                String v = n.asText(null);
                if (StringUtils.hasText(v)) {
                    return v.trim();
                }
            }
        }
        return null;
    }

    private static Integer intOrNull(JsonNode node, String... fields) {
        if (node == null) {
            return null;
        }
        for (String f : fields) {
            JsonNode n = child(node, f);
            if (n == null) {
                continue;
            }
            if (n.isNumber()) {
                return n.asInt();
            }
            if (n.isTextual()) {
                try {
                    return Integer.parseInt(n.asText().trim());
                } catch (NumberFormatException ignored) {
                    // continue
                }
            }
        }
        return null;
    }

    private static BigDecimal decimalOrNull(JsonNode node, String... fields) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        for (String f : fields) {
            JsonNode n = child(node, f);
            if (n == null) {
                continue;
            }
            if (n.isNumber()) {
                return n.decimalValue();
            }
            if (n.isTextual() && StringUtils.hasText(n.asText())) {
                try {
                    return new BigDecimal(n.asText().trim().replace(',', '.'));
                } catch (NumberFormatException ignored) {
                    // continue
                }
            }
        }
        return null;
    }

    private static LocalDate parseDate(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String v = raw.trim();
        try {
            if (v.length() >= 10 && v.charAt(4) == '-') {
                return LocalDate.parse(v.substring(0, 10));
            }
            if (v.length() >= 10 && v.charAt(2) == '.') {
                String[] p = v.substring(0, 10).split("\\.");
                return LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
            }
        } catch (DateTimeParseException | NumberFormatException | ArrayIndexOutOfBoundsException ignored) {
            return null;
        }
        return null;
    }
}
