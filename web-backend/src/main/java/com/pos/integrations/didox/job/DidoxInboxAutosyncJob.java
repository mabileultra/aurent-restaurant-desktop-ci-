package com.pos.integrations.didox.job;

import com.pos.integrations.didox.service.DidoxInboxAutosyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DidoxInboxAutosyncJob {

    private final DidoxInboxAutosyncService autosyncService;

    @Scheduled(cron = "${app.didox.autosync-cron:0 */15 * * * *}")
    public void run() {
        autosyncService.syncActiveCompanies();
    }
}
