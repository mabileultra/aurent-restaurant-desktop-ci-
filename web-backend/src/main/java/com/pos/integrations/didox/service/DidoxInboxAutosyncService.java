package com.pos.integrations.didox.service;

public interface DidoxInboxAutosyncService {

    /** Sync all ACTIVE Didox connections. Returns number of companies attempted. */
    int syncActiveCompanies();
}
