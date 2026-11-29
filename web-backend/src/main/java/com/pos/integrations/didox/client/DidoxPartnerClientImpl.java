package com.pos.integrations.didox.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.pos.exception.PosException;
import com.pos.exception.PosExceptions;
import com.pos.exception.ServiceUnavailableException;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.support.DidoxIncomingListRead;
import com.pos.shared.log.LogUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Component
public class DidoxPartnerClientImpl implements DidoxPartnerClient {

    private static final String PARTNER_HEADER = "Partner-Authorization";
    private static final String USER_KEY_HEADER = "user-key";

    private final RestClient restClient;
    private final DidoxProperties properties;

    public DidoxPartnerClientImpl(
        @Qualifier("didoxRestClient") RestClient restClient,
        DidoxProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public String attachTimestamp(String pkcs7, String signatureHex) {
        requirePartnerToken();
        try {
            JsonNode body = restClient.post()
                .uri("/v1/dsvs/timestamp")
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                    "pkcs7", pkcs7,
                    "signatureHex", signatureHex
                ))
                .retrieve()
                .body(JsonNode.class);
            String token = text(body, "timeStampTokenB64");
            if (!StringUtils.hasText(token)) {
                throw PosExceptions.badRequest("Didox did not return timestamp token");
            }
            return token;
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            LogUtil.warn(
                DidoxPartnerClientImpl.class,
                "didox timestamp HTTP {}: {}",
                ex.getStatusCode().value(),
                ex.getResponseBodyAsString()
            );
            throw new ServiceUnavailableException("Didox timestamp failed: " + ex.getMessage());
        } catch (RuntimeException ex) {
            LogUtil.warn(DidoxPartnerClientImpl.class, "didox timestamp failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Didox timestamp failed: " + ex.getMessage());
        }
    }

    @Override
    public String exchangeAuthToken(String tin, String timeStampTokenB64) {
        requirePartnerToken();
        try {
            JsonNode body = restClient.post()
                .uri("/v1/auth/{tin}/token/ru", tin)
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("signature", timeStampTokenB64))
                .retrieve()
                .body(JsonNode.class);
            String token = text(body, "token");
            if (!StringUtils.hasText(token)) {
                throw PosExceptions.badRequest("Didox did not return user token");
            }
            return token;
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            LogUtil.warn(
                DidoxPartnerClientImpl.class,
                "didox auth HTTP {}: {}",
                ex.getStatusCode().value(),
                ex.getResponseBodyAsString()
            );
            throw new ServiceUnavailableException("Didox auth failed: " + ex.getMessage());
        } catch (RuntimeException ex) {
            LogUtil.warn(DidoxPartnerClientImpl.class, "didox auth failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Didox auth failed: " + ex.getMessage());
        }
    }

    @Override
    public List<DidoxIncomingDocRef> listIncoming(String userKey, int page, int limit) {
        requirePartnerToken();
        requireUserKey(userKey);
        try {
            JsonNode body = restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/v2/documents")
                    .queryParam("page", Math.max(page, 1))
                    .queryParam("limit", Math.min(Math.max(limit, 1), 100))
                    .queryParam("owner", 0)
                    .build())
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .retrieve()
                .body(JsonNode.class);
            return DidoxIncomingListRead.fromListResponse(body);
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            LogUtil.warn(
                DidoxPartnerClientImpl.class,
                "didox list incoming HTTP {}: {}",
                ex.getStatusCode().value(),
                ex.getResponseBodyAsString()
            );
            throw mapUserKeyError(ex, "Didox list incoming failed");
        } catch (RuntimeException ex) {
            LogUtil.warn(DidoxPartnerClientImpl.class, "didox list incoming failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Didox list incoming failed: " + ex.getMessage());
        }
    }

    @Override
    public JsonNode fetchDocument(String userKey, String docId) {
        requirePartnerToken();
        requireUserKey(userKey);
        if (!StringUtils.hasText(docId)) {
            throw PosExceptions.badRequest("Didox document id is required");
        }
        try {
            return restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/v1/documents/{id}")
                    .queryParam("owner", 0)
                    .build(docId.trim()))
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .retrieve()
                .body(JsonNode.class);
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            LogUtil.warn(
                DidoxPartnerClientImpl.class,
                "didox fetch document HTTP {}: {}",
                ex.getStatusCode().value(),
                ex.getResponseBodyAsString()
            );
            throw mapUserKeyError(ex, "Didox fetch document failed");
        } catch (RuntimeException ex) {
            LogUtil.warn(DidoxPartnerClientImpl.class, "didox fetch document failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Didox fetch document failed: " + ex.getMessage());
        }
    }

    private RuntimeException mapUserKeyError(RestClientResponseException ex, String prefix) {
        int code = ex.getStatusCode().value();
        if (code == 401 || code == 403) {
            return PosExceptions.badRequest(prefix + ": session expired, reconnect Didox", "httpStatus", code);
        }
        return new ServiceUnavailableException(prefix + ": " + ex.getMessage());
    }

    private void requirePartnerToken() {
        if (!StringUtils.hasText(properties.getPartnerToken())) {
            throw new ServiceUnavailableException("Didox partner token is not configured");
        }
    }

    private static void requireUserKey(String userKey) {
        if (!StringUtils.hasText(userKey)) {
            throw PosExceptions.badRequest("Didox user-key is required");
        }
    }

    private static String text(JsonNode body, String field) {
        if (body == null || body.path(field).isMissingNode() || body.path(field).isNull()) {
            return null;
        }
        String v = body.path(field).asText(null);
        return StringUtils.hasText(v) ? v.trim() : null;
    }
}
