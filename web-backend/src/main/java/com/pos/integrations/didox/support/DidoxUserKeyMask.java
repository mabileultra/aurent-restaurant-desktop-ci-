package com.pos.integrations.didox.support;

import org.springframework.util.StringUtils;

public final class DidoxUserKeyMask {

    private DidoxUserKeyMask() {}

    public static String mask(String userKey) {
        if (!StringUtils.hasText(userKey)) {
            return null;
        }
        String v = userKey.trim();
        if (v.length() <= 8) {
            return "****";
        }
        return v.substring(0, 4) + "…" + v.substring(v.length() - 4);
    }
}
