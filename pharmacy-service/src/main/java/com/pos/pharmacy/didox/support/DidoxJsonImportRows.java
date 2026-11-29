package com.pos.pharmacy.didox.support;

import com.pos.pharmacy.importing.spreadsheet.parser.UzInvoiceJsonParser;
import com.pos.pharmacy.warehouse.support.PharmacyImportRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Map catalog-shaped Didox JSON rows → Excel-like cells + roles for {@code PharmacyImportRowMapper}.
 * Unit price goes into PURCHASE (not line-total PURCHASE_WITH_VAT).
 */
@Component
@RequiredArgsConstructor
public class DidoxJsonImportRows {

    private final UzInvoiceJsonParser jsonParser;

    public record Grid(List<List<String>> rows, Map<String, Integer> roles) {}

    public Grid parse(String rawJson) {
        List<Map<String, String>> maps = jsonParser.parse(rawJson.getBytes(StandardCharsets.UTF_8));
        List<List<String>> rows = new ArrayList<>(maps.size());
        for (Map<String, String> map : maps) {
            rows.add(toCells(map));
        }
        Map<String, Integer> roles = new LinkedHashMap<>();
        roles.put(PharmacyImportRoles.NAME, 0);
        roles.put(PharmacyImportRoles.BARCODE, 1);
        roles.put(PharmacyImportRoles.IKPU, 2);
        roles.put(PharmacyImportRoles.QTY, 3);
        roles.put(PharmacyImportRoles.PURCHASE, 4);
        roles.put(PharmacyImportRoles.VAT_RATE, 5);
        roles.put(PharmacyImportRoles.RETAIL, 6);
        return new Grid(rows, roles);
    }

    private static List<String> toCells(Map<String, String> row) {
        String name = text(row, "name", "product_name");
        String barcode = text(row, "barcode", "bar_code");
        String ikpu = text(row, "ikpu", "mxik", "catalog_code");
        String qty = text(row, "stock_quantity", "quantity", "qty");
        String unitPrice = text(row, "cost_price", "selling_price", "price", "unit_price");
        String vat = text(row, "tax_rate_percent_nds", "vat", "vat_percent");
        String retail = text(row, "selling_price", "price", "unit_price");
        // If only with-VAT unit price is known, strip % for PURCHASE when vat present.
        String purchase = unitPrice;
        if (StringUtils.hasText(unitPrice) && StringUtils.hasText(vat)) {
            try {
                BigDecimal gross = new BigDecimal(unitPrice.replace(',', '.').trim());
                BigDecimal vatPct = new BigDecimal(vat.replace("%", "").replace(',', '.').trim());
                if (vatPct.signum() > 0 && gross.signum() > 0) {
                    BigDecimal factor = BigDecimal.ONE.add(vatPct.movePointLeft(2));
                    purchase = gross.divide(factor, 2, java.math.RoundingMode.HALF_UP).toPlainString();
                }
            } catch (NumberFormatException ignored) {
                // keep unitPrice as purchase
            }
        }
        return List.of(
            nullToEmpty(name),
            nullToEmpty(barcode),
            nullToEmpty(ikpu),
            nullToEmpty(qty),
            nullToEmpty(purchase),
            nullToEmpty(vat),
            nullToEmpty(retail)
        );
    }

    private static String text(Map<String, String> row, String... keys) {
        if (row == null) {
            return null;
        }
        for (String k : keys) {
            String v = row.get(k);
            if (StringUtils.hasText(v)) {
                return v.trim();
            }
            String lower = row.get(k.toLowerCase(Locale.ROOT));
            if (StringUtils.hasText(lower)) {
                return lower.trim();
            }
        }
        return null;
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v;
    }
}
