package com.pos.integrations.didox.support;

import org.springframework.util.StringUtils;

public final class DidoxTinNormalize {

    private DidoxTinNormalize() {}

    public static String normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String digits = raw.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }

    public static boolean isValid(String tin) {
        if (tin == null) {
            return false;
        }
        int n = tin.length();
        return n == 9 || n == 14;
    }
}
