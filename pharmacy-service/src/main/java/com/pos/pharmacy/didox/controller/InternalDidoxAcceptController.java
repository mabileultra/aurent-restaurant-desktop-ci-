package com.pos.pharmacy.didox.controller;

import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptRequest;
import com.pos.pharmacy.didox.dto.DidoxPharmacyAcceptResponse;
import com.pos.pharmacy.didox.service.DidoxPharmacyAcceptService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/internal/pharmacy/didox")
@RequiredArgsConstructor
public class InternalDidoxAcceptController {

    private final DidoxPharmacyAcceptService didoxPharmacyAcceptService;

    @PostMapping("/accept")
    @ResponseStatus(HttpStatus.OK)
    public DidoxPharmacyAcceptResponse accept(@Valid @RequestBody DidoxPharmacyAcceptRequest request) {
        return didoxPharmacyAcceptService.accept(request);
    }
}
