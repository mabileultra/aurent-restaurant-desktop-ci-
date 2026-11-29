package com.pos.integrations.didox.support;

import com.pos.catalog.dto.product.CreateProductRequest;
import com.pos.catalog.dto.product.ProductStorePriceRequest;
import com.pos.catalog.entity.Product;
import com.pos.catalog.service.product.ProductCommandService;
import com.pos.catalog.service.product.ProductTypeSupport;
import com.pos.catalog.service.product.support.ProductByScanVariantsFinder;
import com.pos.domain.ProductQuantityRules;
import com.pos.domain.ProductType;
import com.pos.domain.SaleType;
import com.pos.domain.UnitCode;
import com.pos.exception.PosExceptions;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.util.ProductImportParseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Match or create grocery catalog product for one Didox line. */
@Component
@RequiredArgsConstructor
public class DidoxGroceryProductResolver {

    private final ProductByScanVariantsFinder byScan;
    private final CatalogIsolationSupport catalogIsolation;
    private final ProductCommandService productCommandService;

    public UUID resolve(
        Integer companyId,
        Integer storeId,
        String invoiceDocId,
        int rowNum,
        Map<String, String> row
    ) {
        String barcode = cell(row, "barcode", "bar_code");
        String ikpu = cell(row, "ikpu", "mxik", "catalog_code");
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
            return hit.get().getId();
        }
        return create(companyId, storeId, invoiceDocId, rowNum, row, barcode, ikpu);
    }

    private UUID create(
        Integer companyId,
        Integer storeId,
        String invoiceDocId,
        int rowNum,
        Map<String, String> row,
        String barcode,
        String ikpu
    ) {
        String name = cell(row, "name", "product_name");
        if (!StringUtils.hasText(name)) {
            throw PosExceptions.badRequest("Didox line " + rowNum + ": name is required to create product");
        }
        BigDecimal selling = ProductImportParseUtil.parseDecimalOpt(cell(row, "selling_price", "price", "unit_price"))
            .orElse(null);
        if (selling == null || selling.compareTo(new BigDecimal("0.01")) < 0) {
            throw PosExceptions.badRequest("Didox line " + rowNum + ": invalid selling price");
        }
        BigDecimal cost = ProductImportParseUtil.parseDecimalOpt(cell(row, "cost_price"))
            .orElse(selling);
        if (cost.signum() < 0) {
            cost = BigDecimal.ZERO;
        }
        BigDecimal tax = ProductImportParseUtil.normalizeTaxRatePercent(
            ProductImportParseUtil.parseDecimalOpt(cell(row, "tax_rate_percent_nds", "vat", "vat_percent"))
                .orElse(null)
        );
        String sku = StringUtils.hasText(cell(row, "sku"))
            ? cell(row, "sku")
            : ProductImportParseUtil.resolveUzInvoiceSku(
                StringUtils.hasText(invoiceDocId) ? invoiceDocId : "DIDOX",
                rowNum
            );
        ProductQuantityRules rules = ProductQuantityRules.pieceDefault();
        ProductType productType = ProductTypeSupport.resolve(null, SaleType.PIECE);
        String unitLabel = cell(row, "unit_of_measure", "unit");
        if (!StringUtils.hasText(unitLabel)) {
            unitLabel = rules.displayUnitLabel();
        }
        CreateProductRequest req = new CreateProductRequest(
            sku.toUpperCase(Locale.ROOT),
            name.trim(),
            null,
            null,
            cost,
            selling,
            BigDecimal.ZERO,
            tax,
            productType,
            SaleType.PIECE,
            UnitCode.PCS,
            0,
            false,
            BigDecimal.ZERO,
            10,
            StringUtils.hasText(barcode) ? barcode.trim() : null,
            null,
            null,
            null,
            StringUtils.hasText(ikpu) ? ikpu.trim() : null,
            null,
            unitLabel,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            StringUtils.hasText(invoiceDocId) ? invoiceDocId.trim().toUpperCase(Locale.ROOT) : null,
            storeId != null ? List.of(new ProductStorePriceRequest(storeId, selling)) : null,
            null,
            null,
            null,
            null,
            null
        );
        return productCommandService.createProduct(req).id();
    }

    private static String cell(Map<String, String> row, String... keys) {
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
}
