package com.pos.integrations.didox.domain;

public final class DidoxInboxAurentStatus {

    public static final String NEW = "NEW";
    public static final String REVIEW = "REVIEW";
    public static final String ACCEPTED = "ACCEPTED";
    /** Legal accept signed in Didox (warehouse Accept may still be separate). */
    public static final String SIGNED = "SIGNED";
    public static final String REJECTED = "REJECTED";
    public static final String FAILED = "FAILED";

    private DidoxInboxAurentStatus() {}
}
