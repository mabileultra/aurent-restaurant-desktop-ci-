package com.pos.integrations.didox.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.exception.PosException;
import com.pos.exception.PosExceptions;
import com.pos.exception.ServiceUnavailableException;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.shared.log.LogUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/** Didox Partner API: documentBase64, tosign, join, sign, reject. */
@Component
public class DidoxPartnerDocumentActions {

    private static final String PARTNER_HEADER = "Partner-Authorization";
    private static final String USER_KEY_HEADER = "user-key";

    private final RestClient restClient;
    private final DidoxProperties properties;
    private final ObjectMapper objectMapper;

    public DidoxPartnerDocumentActions(
        @Qualifier("didoxRestClient") RestClient restClient,
        DidoxProperties properties,
        ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String fetchDocumentBase64(String userKey, String docId) {
        requirePartnerToken();
        requireUserKey(userKey);
        requireDocId(docId);
        try {
            JsonNode body = restClient.get()
                .uri("/v1/documents/{id}/documentBase64", docId.trim())
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .retrieve()
                .body(JsonNode.class);
            String b64 = firstText(body, "documentBase64", "data", "base64", "document");
            if (!StringUtils.hasText(b64) && body != null && body.isTextual()) {
                b64 = body.asText();
            }
            if (!StringUtils.hasText(b64)) {
                throw PosExceptions.badRequest("Didox did not return documentBase64");
            }
            return b64.trim();
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox documentBase64 failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox documentBase64 failed", ex);
        }
    }

    public String fetchToSign(String userKey, String docId) {
        requirePartnerToken();
        requireUserKey(userKey);
        requireDocId(docId);
        try {
            JsonNode body = restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/v1/documents/{id}")
                    .queryParam("owner", 0)
                    .build(docId.trim()))
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .retrieve()
                .body(JsonNode.class);
            String toSign = extractToSign(body);
            if (!StringUtils.hasText(toSign)) {
                throw PosExceptions.badRequest("Didox document has no toSign payload");
            }
            return toSign.trim();
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox fetch toSign failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox fetch toSign failed", ex);
        }
    }

    public String toSignAction(String userKey, String docId, String action, String comment) {
        requirePartnerToken();
        requireUserKey(userKey);
        requireDocId(docId);
        if (!StringUtils.hasText(action)) {
            throw PosExceptions.badRequest("Didox tosign action is required");
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("action", action.trim());
            if (StringUtils.hasText(comment)) {
                payload.put("comment", comment.trim());
            }
            JsonNode body = restClient.post()
                .uri("/v1/documents/{id}/tosign", docId.trim())
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
            return encodeToSignData(body);
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox tosign failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox tosign failed", ex);
        }
    }

    public String joinSignatures(String signature1, String signature2) {
        requirePartnerToken();
        if (!StringUtils.hasText(signature1) || !StringUtils.hasText(signature2)) {
            throw PosExceptions.badRequest("Both signatures are required for join");
        }
        try {
            JsonNode body = restClient.post()
                .uri("/v1/dsvs/signature/join")
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                    "signature1", signature1.trim(),
                    "signature2", signature2.trim()
                ))
                .retrieve()
                .body(JsonNode.class);
            String joined = firstText(body, "pkcs7B64", "pkcs7", "signature", "data");
            if (!StringUtils.hasText(joined)) {
                throw PosExceptions.badRequest("Didox join did not return pkcs7B64");
            }
            return joined.trim();
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox signature join failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox signature join failed", ex);
        }
    }

    public void signDocument(String userKey, String docId, String signature) {
        requirePartnerToken();
        requireUserKey(userKey);
        requireDocId(docId);
        if (!StringUtils.hasText(signature)) {
            throw PosExceptions.badRequest("Didox sign signature is required");
        }
        try {
            restClient.post()
                .uri("/v1/documents/{id}/sign", docId.trim())
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("signature", signature.trim()))
                .retrieve()
                .toBodilessEntity();
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox sign failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox sign failed", ex);
        }
    }

    public void rejectDocument(String userKey, String docId, String signature, String comment) {
        requirePartnerToken();
        requireUserKey(userKey);
        requireDocId(docId);
        if (!StringUtils.hasText(signature)) {
            throw PosExceptions.badRequest("Didox reject signature is required");
        }
        if (!StringUtils.hasText(comment)) {
            throw PosExceptions.badRequest("Didox reject comment is required");
        }
        try {
            restClient.post()
                .uri("/v1/documents/{id}/reject", docId.trim())
                .header(PARTNER_HEADER, properties.getPartnerToken())
                .header(USER_KEY_HEADER, userKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                    "signature", signature.trim(),
                    "comment", comment.trim()
                ))
                .retrieve()
                .toBodilessEntity();
        } catch (PosException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw mapHttp(ex, "Didox reject failed");
        } catch (RuntimeException ex) {
            throw unavailable("Didox reject failed", ex);
        }
    }

    private String encodeToSignData(JsonNode body) {
        JsonNode data = body == null ? null : body.path("data");
        if (data == null || data.isMissingNode() || data.isNull()) {
            data = body;
        }
        if (data == null || data.isMissingNode() || data.isNull()) {
            throw PosExceptions.badRequest("Didox tosign returned empty data");
        }
        if (data.isTextual()) {
            String text = data.asText();
            if (!StringUtils.hasText(text)) {
                throw PosExceptions.badRequest("Didox tosign returned empty data");
            }
            // Already base64-looking payloads stay as-is; otherwise encode.
            if (looksLikeBase64(text)) {
                return text.trim();
            }
            return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
        }
        try {
            byte[] json = objectMapper.writeValueAsBytes(data);
            return Base64.getEncoder().encodeToString(json);
        } catch (Exception ex) {
            throw PosExceptions.badRequest("Didox tosign data encode failed");
        }
    }

    private static String extractToSign(JsonNode body) {
        if (body == null) {
            return null;
        }
        String direct = firstText(body, "toSign", "tosign", "ToSign");
        if (StringUtils.hasText(direct)) {
            return direct;
        }
        JsonNode data = body.path("data");
        direct = firstText(data, "toSign", "tosign", "ToSign");
        if (StringUtils.hasText(direct)) {
            return direct;
        }
        return firstText(body.path("json"), "toSign", "tosign");
    }

    private static boolean looksLikeBase64(String text) {
        String t = text.trim();
        if (t.length() < 16) {
            return false;
        }
        return t.matches("^[A-Za-z0-9+/=\\r\\n]+$");
    }

    private RuntimeException mapHttp(RestClientResponseException ex, String prefix) {
        int code = ex.getStatusCode().value();
        LogUtil.warn(DidoxPartnerDocumentActions.class, prefix + " HTTP " + code + ": " + ex.getResponseBodyAsString());
        if (code == 401 || code == 403) {
            return PosExceptions.badRequest(prefix + ": session expired, reconnect Didox", "httpStatus", code);
        }
        String body = ex.getResponseBodyAsString();
        if (body != null && body.length() > 300) {
            body = body.substring(0, 300);
        }
        return PosExceptions.badRequest(prefix + (StringUtils.hasText(body) ? ": " + body : ""));
    }

    private static ServiceUnavailableException unavailable(String prefix, RuntimeException ex) {
        LogUtil.warn(DidoxPartnerDocumentActions.class, prefix + ": " + ex.getMessage());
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

    private static void requireDocId(String docId) {
        if (!StringUtils.hasText(docId)) {
            throw PosExceptions.badRequest("Didox document id is required");
        }
    }

    private static String firstText(JsonNode node, String... fields) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        for (String f : fields) {
            JsonNode n = node.path(f);
            if (!n.isMissingNode() && !n.isNull() && n.isTextual() && StringUtils.hasText(n.asText())) {
                return n.asText().trim();
            }
        }
        return null;
    }
}
