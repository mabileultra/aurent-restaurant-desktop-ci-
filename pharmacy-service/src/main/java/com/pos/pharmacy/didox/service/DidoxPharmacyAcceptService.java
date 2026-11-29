package com.pos.pharmacy.didox.service;

import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptRequest;
import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptResponse;

public interface DidoxPharmacyAcceptService {

    DidoxPharmacyAcceptResponse accept(DidoxPharmacyAcceptRequest request);
}
