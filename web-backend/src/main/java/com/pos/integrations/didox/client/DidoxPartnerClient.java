package com.pos.integrations.didox.client;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface DidoxPartnerClient {

    String attachTimestamp(String pkcs7, String signatureHex);

    String exchangeAuthToken(String tin, String timeStampTokenB64);

    List<DidoxIncomingDocRef> listIncoming(String userKey, int page, int limit);

    JsonNode fetchDocument(String userKey, String docId);
}
