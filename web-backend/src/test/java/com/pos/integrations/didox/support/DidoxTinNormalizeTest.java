package com.pos.integrations.didox.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DidoxTinNormalizeTest {

    @Test
    void stripsNonDigits() {
        assertEquals("207119963", DidoxTinNormalize.normalize(" 207 119 963 "));
        assertNull(DidoxTinNormalize.normalize(" "));
        assertNull(DidoxTinNormalize.normalize(null));
    }

    @Test
    void acceptsTinOrPinflLength() {
        assertTrue(DidoxTinNormalize.isValid("207119963"));
        assertTrue(DidoxTinNormalize.isValid("32610793225581"));
        assertFalse(DidoxTinNormalize.isValid("123"));
        assertFalse(DidoxTinNormalize.isValid(null));
    }
}
