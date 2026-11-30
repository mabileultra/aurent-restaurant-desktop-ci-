package com.pos.pharmacy.didox.service.impl;

import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptRequest;
import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptResponse;
import com.pos.pharmacy.didox.service.DidoxPharmacyAcceptService;
import com.pos.pharmacy.exception.PharmacyErrors;
import com.pos.pharmacy.exception.errorcode.PharmacyReceiptErrors;
import com.pos.pharmacy.security.PharmacyTenantContext;
import com.pos.pharmacy.warehouse.dto.CreatePharmacyStockReceiptRequest;
import com.pos.pharmacy.warehouse.dto.PharmacyStockReceiptResponse;
import com.pos.pharmacy.warehouse.service.PharmacyStockReceiptService;
import com.pos.pharmacy.warehouse.support.PharmacyImportMatchSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/**
 * Didox pharmacy prepare: empty DRAFT receipt only.
 * Lines go through the normal import wizard (parse/match/confirm); inbox ACCEPTED is set later via complete-accept.
 */
@Service
@RequiredArgsConstructor
public class DidoxPharmacyAcceptServiceImpl implements DidoxPharmacyAcceptService {

    private static final BigDecimal DEFAULT_MARKUP = new BigDecimal("20");

    private final PharmacyStockReceiptService stockReceiptService;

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

            return new DidoxPharmacyAcceptResponse(
                draft.id(),
                draft.receiptNumber(),
                draft.status() != null ? draft.status() : "DRAFT",
                0
            );
        } finally {
            PharmacyTenantContext.clear();
        }
    }
}
