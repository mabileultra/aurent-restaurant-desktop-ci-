package com.pos.integrations.didox.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.didox")
public class DidoxProperties {

    private boolean enabled = false;
    private String baseUrl = "https://testapi3.didox.uz";
    private String partnerToken = "";
    private int connectTimeoutMs = 8000;
    private int readTimeoutMs = 20000;
    private int userKeyTtlMinutes = 360;
    /** Background inbox poll for ACTIVE connections. */
    private boolean autosyncEnabled = false;
    private String autosyncCron = "0 */15 * * * *";
    private int autosyncMaxCompanies = 50;
}
