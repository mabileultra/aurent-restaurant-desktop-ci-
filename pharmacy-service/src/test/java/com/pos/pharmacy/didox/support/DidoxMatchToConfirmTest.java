package com.pos.pharmacy.didox.support;

import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportConfirmItem;
import com.pos.pharmacy.warehouse.dto.importing.PharmacyImportMatchItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DidoxMatchToConfirmTest {

    @Test
    void matchedProductDoesNotCreate() {
        UUID productId = UUID.randomUUID();
        PharmacyImportMatchItem matched = new PharmacyImportMatchItem(
            0, "A", null, null, "MATCHED", null, productId, "A",
            BigDecimal.ONE, BigDecimal.TEN, null, new BigDecimal("12"),
            new BigDecimal("12"), null, null, "460", null, null, List.of(),
            false, null, null, null
        );
        List<PharmacyImportConfirmItem> items = DidoxMatchToConfirm.fromMatches(List.of(matched));
        assertEquals(1, items.size());
        assertFalse(items.get(0).createIfMissing());
        assertEquals(productId, items.get(0).productId());
    }

    @Test
    void newProductCreates() {
        PharmacyImportMatchItem neu = new PharmacyImportMatchItem(
            1, "B", null, null, "NEW", null, null, null,
            BigDecimal.TEN, BigDecimal.ONE, null, new BigDecimal("12"),
            new BigDecimal("2"), null, null, null, null, null, List.of(),
            false, null, null, null
        );
        List<PharmacyImportConfirmItem> items = DidoxMatchToConfirm.fromMatches(List.of(neu));
        assertEquals(1, items.size());
        assertTrue(items.get(0).createIfMissing());
    }

    @Test
    void skipsZeroQtyAndDuplicates() {
        PharmacyImportMatchItem zero = new PharmacyImportMatchItem(
            0, "Z", null, null, "NEW", null, null, null,
            BigDecimal.ZERO, BigDecimal.ONE, null, null, null, null, null, null, null, null, List.of(),
            false, null, null, null
        );
        PharmacyImportMatchItem dup = new PharmacyImportMatchItem(
            1, "D", null, null, "DUPLICATE", "x", UUID.randomUUID(), "D",
            BigDecimal.ONE, BigDecimal.ONE, null, null, null, null, null, null, null, null, List.of(),
            false, null, null, null
        );
        assertTrue(DidoxMatchToConfirm.fromMatches(List.of(zero, dup)).isEmpty());
    }
}
