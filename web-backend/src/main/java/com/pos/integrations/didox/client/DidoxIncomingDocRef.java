package com.pos.integrations.didox.client;

/** Lightweight row from Didox document list (incoming). */
public record DidoxIncomingDocRef(
    String docId,
    String name,
    String docDate,
    Integer docStatus,
    String docType,
    String partnerTin,
    String partnerName,
    String contractNumber
) {}
