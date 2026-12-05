package io.github.vhpontes.autovip;

import java.security.SecureRandom;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Creates random VIP codes in the format XXXX-XXXX-XXXX. */
public final class CodeGenerator {

    /** No 0/O or 1/I, which are easy to confuse when a player types the code. */
    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int GROUPS = 3;
    private static final int GROUP_SIZE = 4;

    private final SecureRandom random;

    public CodeGenerator() {
        this(new SecureRandom());
    }

    CodeGenerator(SecureRandom random) {
        this.random = random;
    }

    public String next() {
        StringBuilder code = new StringBuilder(GROUPS * (GROUP_SIZE + 1));
        for (int group = 0; group < GROUPS; group++) {
            if (group > 0) {
                code.append('-');
            }
            for (int i = 0; i < GROUP_SIZE; i++) {
                code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
        }
        return code.toString();
    }

    /** Returns {@code count} distinct codes. */
    public Set<String> next(int count) {
        Set<String> codes = new LinkedHashSet<>();
        while (codes.size() < count) {
            codes.add(next());
        }
        return codes;
    }

    /**
     * Puts what the player typed in the stored format: upper case, and with the
     * dashes added if they were left out.
     */
    public static String normalize(String input) {
        String code = input.trim().toUpperCase(Locale.ROOT);
        String compact = code.replace("-", "");
        if (compact.length() == GROUPS * GROUP_SIZE && compact.chars().allMatch(Character::isLetterOrDigit)) {
            return compact.substring(0, 4) + "-" + compact.substring(4, 8) + "-" + compact.substring(8);
        }
        return code;
    }
}
