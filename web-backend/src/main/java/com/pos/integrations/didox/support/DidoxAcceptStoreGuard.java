package com.pos.integrations.didox.support;

import com.pos.entity.Store;
import com.pos.exception.PosExceptions;
import com.pos.repository.StoreRepository;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DidoxAcceptStoreGuard {

    private final StoreRepository storeRepository;
    private final TenantAccessSupport tenantAccess;

    public Store requireStore(Integer companyId, Integer storeId) {
        if (storeId == null) {
            throw PosExceptions.badRequest("storeId is required");
        }
        Store store = storeRepository.findByIdWithCompany(storeId)
            .orElseThrow(() -> PosExceptions.notFound("Store", storeId));
        tenantAccess.assertCanAccessStore(store);
        if (store.getCompany() == null || !companyId.equals(store.getCompany().getId())) {
            throw PosExceptions.badRequest("Store does not belong to this company");
        }
        if (!store.isActive()) {
            throw PosExceptions.badRequest("Store is inactive");
        }
        return store;
    }
}
