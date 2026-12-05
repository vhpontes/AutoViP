package io.github.vhpontes.autovip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

class CodeGeneratorTest {

    private final CodeGenerator generator = new CodeGenerator();

    @Test
    void codesHaveTheExpectedFormat() {
        for (int i = 0; i < 200; i++) {
            String code = generator.next();
            assertTrue(code.matches("[" + CodeGenerator.ALPHABET + "]{4}(-[" + CodeGenerator.ALPHABET + "]{4}){2}"), code);
        }
    }

    @Test
    void batchCodesAreDistinct() {
        Set<String> codes = generator.next(100);
        assertEquals(100, codes.size());
    }

    @Test
    void normalizeAcceptsLowerCaseAndMissingDashes() {
        assertEquals("ABCD-EFGH-JKLM", CodeGenerator.normalize(" abcdefghjklm "));
        assertEquals("ABCD-EFGH-JKLM", CodeGenerator.normalize("abcd-efgh-jklm"));
    }

    @Test
    void normalizeKeepsUnexpectedInputAsTyped() {
        assertEquals("' OR '1'='1", CodeGenerator.normalize("' or '1'='1"));
    }
}
