package com.pos.integrations.didox.support;

import com.pos.catalog.entity.Product;
import com.pos.catalog.service.product.support.ProductByScanVariantsFinder;
import com.pos.integrations.didox.domain.DidoxPreviewMatchStatus;
import com.pos.integrations.didox.dto.DidoxInboxLinePreview;
import com.pos.service.support.CatalogIsolationSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DidoxGroceryLineMatcher {

    private final ProductByScanVariantsFinder byScan;
    private final CatalogIsolationSupport catalogIsolation;

    public DidoxInboxLinePreview match(Integer companyId, int rowNum, Map<String, String> row) {
        String name = text(row, "name", "product_name");
        String barcode = text(row, "barcode", "bar_code");
        String ikpu = text(row, "ikpu", "mxik", "catalog_code");
        String qty = text(row, "stock_quantity", "quantity", "qty");
        String price = text(row, "selling_price", "price", "unit_price");
        String lineTotal = text(row, "total_with_vat", "line_total_with_vat");
        String vat = text(row, "tax_rate_percent_nds", "vat", "vat_percent");
        String unit = text(row, "unit_of_measure", "unit");

        if (!StringUtils.hasText(name) && !StringUtils.hasText(barcode) && !StringUtils.hasText(ikpu)) {
            return new DidoxInboxLinePreview(
                rowNum, name, barcode, ikpu, qty, price, lineTotal, vat, unit,
                DidoxPreviewMatchStatus.INVALID, null, null
            );
        }

        Optional<Product> hit = Optional.empty();
        if (StringUtils.hasText(barcode)) {
            hit = byScan.find(companyId, barcode);
        }
        if (hit.isEmpty() && StringUtils.hasText(ikpu)) {
            hit = byScan.find(companyId, ikpu);
        }
        if (hit.isPresent() && catalogIsolation.isPharmacyProduct(hit.get())) {
            hit = Optional.empty();
        }

        if (hit.isPresent()) {
            Product p = hit.get();
            return new DidoxInboxLinePreview(
                rowNum, name, barcode, ikpu, qty, price, lineTotal, vat, unit,
                DidoxPreviewMatchStatus.MATCHED, p.getId(), p.getName()
            );
        }
        return new DidoxInboxLinePreview(
            rowNum, name, barcode, ikpu, qty, price, lineTotal, vat, unit,
            DidoxPreviewMatchStatus.NEW, null, null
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
