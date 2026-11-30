package com.pos.integrations.didox.support;

import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.dto.DidoxCompleteAcceptRequest;
import com.pos.inventory.entity.StockReceipt;
import com.pos.inventory.repository.StockReceiptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DidoxCompleteAcceptReceiptResolver {

    private final StockReceiptRepository stockReceiptRepository;

    public record Resolved(UUID receiptId, String receiptNumber, String receiptStatus) {}

    public Resolved resolve(Integer companyId, Integer storeId, DidoxCompleteAcceptRequest request) {
        if (request == null) {
            throw PosExceptions.badRequest("complete-accept body is required");
        }
        if (request.receiptId() != null) {
            StockReceipt receipt = stockReceiptRepository.findHeaderById(request.receiptId())
                .orElseThrow(() -> PosExceptions.notFound("StockReceipt", request.receiptId()));
            assertStoreCompany(receipt, companyId, storeId);
            return toResolved(receipt);
        }
        if (!StringUtils.hasText(request.receiptNumber())) {
            throw PosExceptions.badRequest("receiptId or receiptNumber is required");
        }
        StockReceipt receipt = stockReceiptRepository
            .findByStore_IdAndReceiptNumber(storeId, request.receiptNumber().trim())
            .orElseThrow(() -> PosExceptions.notFound("StockReceipt", request.receiptNumber()));
        assertStoreCompany(receipt, companyId, storeId);
        return toResolved(receipt);
    }

    private static void assertStoreCompany(StockReceipt receipt, Integer companyId, Integer storeId) {
        if (receipt.getStore() == null || receipt.getStore().getId() == null) {
            throw PosExceptions.badRequest("Receipt has no store");
        }
        if (!storeId.equals(receipt.getStore().getId())) {
            throw PosExceptions.badRequest("Receipt store does not match");
        }
        if (receipt.getStore().getCompany() == null
            || !companyId.equals(receipt.getStore().getCompany().getId())) {
            throw PosExceptions.notFound("StockReceipt", receipt.getId());
        }
    }

    private static Resolved toResolved(StockReceipt receipt) {
        String status = StringUtils.hasText(receipt.getStatus()) ? receipt.getStatus() : "POSTED";
        return new Resolved(receipt.getId(), receipt.getReceiptNumber(), status);
    }
}
