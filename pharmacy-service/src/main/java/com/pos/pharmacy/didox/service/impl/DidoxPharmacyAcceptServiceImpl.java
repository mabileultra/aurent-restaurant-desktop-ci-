package com.pos.pharmacy.didox.service.impl;

import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptRequest;
import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptResponse;
import com.pos.pharmacy.didox.service.DidoxPharmacyAcceptService;
import com.pos.pharmacy.didox.support.DidoxJsonImportRows;
import com.pos.pharmacy.didox.support.DidoxMatchToConfirm;
import com.pos.pharmacy.exception.PharmacyErrors;
import com.pos.pharmacy.exception.errorcode.PharmacyReceiptErrors;
import com.pos.pharmacy.security.PharmacyTenantContext;
import com.pos.pharmacy.util.ProductImportParseUtil;
import com.pos.pharmacy.warehouse.dto.CreatePharmacyStockReceiptRequest;
import com.pos.pharmacy.warehouse.dto.PharmacyStockReceiptResponse;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportConfirmItem;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportConfirmRequest;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportConfirmResult;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportMatchItem;
import com.pos.pharmacy.warehouse.service.PharmacyReceiptImportService;
import com.pos.pharmacy.warehouse.service.PharmacyStockReceiptService;
import com.pos.pharmacy.warehouse.support.PharmacyImportMatchSupport;
import com.pos.pharmacy.warehouse.support.PharmacyImportRowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DidoxPharmacyAcceptServiceImpl implements DidoxPharmacyAcceptService {

    private static final BigDecimal DEFAULT_MARKUP = new BigDecimal("20");

    private final DidoxJsonImportRows jsonImportRows;
    private final PharmacyImportRowMapper rowMapper;
    private final PharmacyImportMatchSupport matchSupport;
    private final PharmacyStockReceiptService stockReceiptService;
    private final PharmacyReceiptImportService importService;

    @Override
    @Transactional
    public DidoxPharmacyAcceptResponse accept(DidoxPharmacyAcceptRequest request) {
        if (request == null || request.companyId() == null || request.storeId() == null) {
            throw PharmacyErrors.of(PharmacyReceiptErrors.PHARM_IMPORT_NO_QTY_LINES);
        }
        if (!StringUtils.hasText(request.rawJson())) {
            throw PharmacyErrors.of(PharmacyReceiptErrors.PHARM_IMPORT_NO_QTY_LINES);
        }

        PharmacyTenantContext.set(request.companyId(), request.userId(), "ADMIN");
        try {
            String invoiceId = PharmacyImportMatchSupport.normalizeInvoiceId(
                StringUtils.hasText(request.invoiceNumber())
                    ? request.invoiceNumber()
                    : request.didoxDocId()
            );

            PharmacyStockReceiptResponse draft = stockReceiptService.createDraft(
                new CreatePharmacyStockReceiptRequest(
                    null,
                    request.storeId(),
                    request.invoiceDate(),
                    null,
                    DEFAULT_MARKUP,
                    invoiceId,
                    request.invoiceDate(),
                    request.contractNumber(),
                    null,
                    "CASH",
                    null,
                    StringUtils.hasText(request.notes()) ? request.notes() : "Didox accept"
                )
            );

            DidoxJsonImportRows.Grid grid = jsonImportRows.parse(request.rawJson());
            List<PharmacyImportMatchItem> matched = new ArrayList<>();
            int skuHorizon = grid.rows().size();
            var savedProducts = matchSupport.savedInvoiceProducts(
                request.companyId(), invoiceId, Math.max(skuHorizon, 1)
            );
            Set<UUID> onDraft = Set.of();
            for (int i = 0; i < grid.rows().size(); i++) {
                String sku = ProductImportParseUtil.resolveUzInvoiceSku(invoiceId, i + 1);
                var preferred = sku == null ? null : savedProducts.get(sku.toUpperCase(Locale.ROOT));
                PharmacyImportMatchItem item = rowMapper.map(
                    i,
                    grid.rows().get(i),
                    grid.roles(),
                    DEFAULT_MARKUP,
                    false,
                    invoiceId,
                    request.companyId(),
                    preferred,
                    onDraft
                );
                if (item != null) {
                    matched.add(item);
                }
            }

            List<PharmacyImportConfirmItem> confirmItems = DidoxMatchToConfirm.fromMatches(matched);
            if (confirmItems.isEmpty()) {
                throw PharmacyErrors.of(PharmacyReceiptErrors.PHARM_IMPORT_NO_QTY_LINES);
            }

            PharmacyImportConfirmResult result = importService.confirm(
                draft.id(),
                new PharmacyImportConfirmRequest(invoiceId, confirmItems)
            );

            return new DidoxPharmacyAcceptResponse(
                draft.id(),
                draft.receiptNumber(),
                draft.status() != null ? draft.status() : "DRAFT",
                result.added()
            );
        } finally {
            PharmacyTenantContext.clear();
        }
    }
}
