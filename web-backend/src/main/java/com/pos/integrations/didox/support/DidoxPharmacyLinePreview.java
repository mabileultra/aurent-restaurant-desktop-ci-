package com.pos.integrations.didox.support;

import com.pos.integrations.didox.domain.DidoxPreviewMatchStatus;
import com.pos.integrations.didox.dto.DidoxInboxLinePreview;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * Pharmacy catalog lives in pharmacy-service — phase 3 only exposes lines;
 * real match/create runs on accept (phase 4) in the pharmacy path.
 */
@Component
public class DidoxPharmacyLinePreview {

    public DidoxInboxLinePreview toLine(int rowNum, Map<String, String> row) {
        String name = text(row, "name", "product_name");
        String barcode = text(row, "barcode", "bar_code");
        String ikpu = text(row, "ikpu", "mxik", "catalog_code");
        String qty = text(row, "stock_quantity", "quantity", "qty");
        String price = text(row, "selling_price", "price", "unit_price");
        String lineTotal = text(row, "total_with_vat", "line_total_with_vat");
        String vat = text(row, "tax_rate_percent_nds", "vat", "vat_percent");
        String unit = text(row, "unit_of_measure", "unit");
        String status = StringUtils.hasText(name) || StringUtils.hasText(barcode) || StringUtils.hasText(ikpu)
            ? DidoxPreviewMatchStatus.PENDING_PHARMACY
            : DidoxPreviewMatchStatus.INVALID;
        return new DidoxInboxLinePreview(
            rowNum, name, barcode, ikpu, qty, price, lineTotal, vat, unit,
            status, null, null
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
        }
        return null;
    }
}
