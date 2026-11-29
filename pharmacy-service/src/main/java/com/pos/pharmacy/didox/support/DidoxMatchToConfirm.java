package com.pos.pharmacy.didox.support;

import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportConfirmItem;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportMatchItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class DidoxMatchToConfirm {

    private DidoxMatchToConfirm() {}

    public static List<PharmacyImportConfirmItem> fromMatches(List<PharmacyImportMatchItem> items) {
        List<PharmacyImportConfirmItem> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (PharmacyImportMatchItem item : items) {
            if (item == null) {
                continue;
            }
            if (item.quantity() == null || item.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if ("DUPLICATE".equalsIgnoreCase(item.status())) {
                continue;
            }
            boolean create = item.productId() == null;
            out.add(new PharmacyImportConfirmItem(
                item.rowIndex(),
                item.productId(),
                create,
                item.excelName(),
                item.manufacturer(),
                item.country(),
                item.quantity(),
                item.purchasePrice(),
                item.purchasePriceWithVat(),
                item.vatPercent(),
                item.retailPrice(),
                item.batchNumber(),
                item.expiryDate(),
                item.barcode(),
                item.ikpu(),
                item.unitsInPack(),
                item.markCodes(),
                item.markedProduct(),
                item.prescriptionRequired(),
                item.packageCode(),
                item.ikpuStatus()
            ));
        }
        return out;
    }
}
