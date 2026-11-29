package com.pos.integrations.didox.support;

import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.domain.DidoxReceiptVertical;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.inventory.dto.warehouse.CreateStockReceiptRequest;
import com.pos.inventory.dto.warehouse.StockReceiptLineRequest;
import com.pos.inventory.dto.warehouse.StockReceiptResponse;
import com.pos.inventory.service.stock.StockReceiptService;
import com.pos.util.ProductImportParseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Grocery Didox accept: products + POSTED stock receipt. */
@Component
@RequiredArgsConstructor
public class DidoxGroceryAcceptWriter {

    private final DidoxInboxLineParser lineParser;
    private final DidoxGroceryProductResolver productResolver;
    private final StockReceiptService stockReceiptService;

    public record Result(UUID receiptId, String receiptNumber, String receiptStatus) {}

    public Result accept(Integer companyId, Integer storeId, DidoxInboxDocument doc) {
        List<Map<String, String>> rows = lineParser.parseRows(doc.getRawJson());
        if (rows.isEmpty()) {
            throw PosExceptions.badRequest("Didox document has no product lines");
        }
        String invoiceId = StringUtils.hasText(doc.getDocNumber())
            ? doc.getDocNumber().trim()
            : doc.getDidoxDocId();
        List<StockReceiptLineRequest> lines = new ArrayList<>();
        int rowNum = 0;
        for (Map<String, String> row : rows) {
            rowNum++;
            BigDecimal qty = ProductImportParseUtil.parseDecimalOpt(
                text(row, "stock_quantity", "quantity", "qty")
            ).orElse(BigDecimal.ZERO);
            if (qty.compareTo(new BigDecimal("0.001")) < 0) {
                continue;
            }
            UUID productId = productResolver.resolve(companyId, storeId, invoiceId, rowNum, row);
            BigDecimal purchase = ProductImportParseUtil.parseDecimalOpt(
                text(row, "cost_price", "selling_price", "price", "unit_price")
            ).orElse(BigDecimal.ZERO);
            if (purchase.signum() < 0) {
                purchase = BigDecimal.ZERO;
            }
            BigDecimal selling = ProductImportParseUtil.parseDecimalOpt(
                text(row, "selling_price", "price", "unit_price")
            ).orElse(purchase);
            if (selling.compareTo(new BigDecimal("0.01")) < 0) {
                selling = purchase.compareTo(new BigDecimal("0.01")) >= 0 ? purchase : new BigDecimal("0.01");
            }
            Integer vat = ProductImportParseUtil.parseDecimalOpt(
                text(row, "tax_rate_percent_nds", "vat", "vat_percent")
            ).map(v -> ProductImportParseUtil.normalizeTaxRatePercent(v).intValue()).orElse(null);
            lines.add(new StockReceiptLineRequest(
                productId, qty, purchase, selling, vat, null, null
            ));
        }
        if (lines.isEmpty()) {
            throw PosExceptions.badRequest("Didox document has no lines with quantity");
        }
        String notes = "Didox " + (StringUtils.hasText(doc.getDidoxDocId()) ? doc.getDidoxDocId() : invoiceId);
        StockReceiptResponse receipt = stockReceiptService.create(new CreateStockReceiptRequest(
            null,
            storeId,
            notes,
            "CASH",
            invoiceId,
            doc.getDocDate(),
            doc.getContractNumber(),
            lines
        ));
        return new Result(receipt.id(), receipt.receiptNumber(), "POSTED");
    }

    public String vertical() {
        return DidoxReceiptVertical.GROCERY;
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
