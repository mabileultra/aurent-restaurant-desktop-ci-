package com.pos.integrations.didox.client;

import com.pos.exception.BadRequestException;
import com.pos.exception.PosExceptions;
import com.pos.shared.log.LogUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDate;
import java.util.UUID;

/** Calls pharmacy-service internal Didox accept. */
@Component
public class DidoxPharmacyAcceptClient {

    private final RestClient pharmacyRestClient;

    public DidoxPharmacyAcceptClient(@Qualifier("pharmacyRestClient") RestClient pharmacyRestClient) {
        this.pharmacyRestClient = pharmacyRestClient;
    }

    public record Request(
        Integer companyId,
        UUID userId,
        Integer storeId,
        String rawJson,
        String didoxDocId,
        String invoiceNumber,
        LocalDate invoiceDate,
        String contractNumber,
        String notes
    ) {}

    public record Response(
        UUID receiptId,
        String receiptNumber,
        String receiptStatus,
        int linesAdded
    ) {}

    public Response accept(Request request) {
        try {
            Response body = pharmacyRestClient.post()
                .uri(uri -> uri.pathSegment("internal", "pharmacy", "didox", "accept").build())
                .body(request)
                .retrieve()
                .body(Response.class);
            if (body == null || body.receiptId() == null) {
                throw PosExceptions.badRequest("Pharmacy Didox accept returned empty response");
            }
            return body;
        } catch (RestClientResponseException ex) {
            LogUtil.warn(DidoxPharmacyAcceptClient.class,
                "Pharmacy Didox accept failed status=" + ex.getStatusCode().value(), ex);
            String msg = ex.getResponseBodyAsString();
            if (msg != null && msg.length() > 400) {
                msg = msg.substring(0, 400);
            }
            throw PosExceptions.badRequest(
                "Pharmacy accept failed: " + (msg != null && !msg.isBlank() ? msg : ex.getMessage())
            );
        } catch (BadRequestException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            LogUtil.error(DidoxPharmacyAcceptClient.class, "Pharmacy Didox accept error", ex);
            throw PosExceptions.badRequest(
                "Pharmacy accept unavailable: "
                    + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName())
            );
        }
    }
}
