package org.fundacionsiervos.management.common.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameNormalizerTest {
    @Test
    void ignoresCapitalsAccentsAndExtraSpaces() {
        assertEquals("cruz procesional", NameNormalizer.comparable("  Crúz   PROCESIÓNAL "));
        assertEquals("nino", NameNormalizer.comparable("Niño"));
    }

    @Test
    void nullBecomesEmpty() {
        assertEquals("", NameNormalizer.comparable(null));
        assertEquals("", NameNormalizer.comparable("   "));
    }
}
