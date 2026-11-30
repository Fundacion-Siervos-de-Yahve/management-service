package org.fundacionsiervos.management.common.code;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Picks the number of a new code. A requested number is respected when it is free (even if it falls in a
 * gap); otherwise the first free number is used, so gaps left by edits are reused.
 */
@Component
public class CodeGenerator {
    private static final int FIRST_NUMBER = 1;

    public String generate(String requestedCode, Set<Integer> usedNumbers, CodeFormatter formatter) {
        if (requestedCode != null) {
            int requestedNumber = formatter.extractNumericPart(requestedCode);
            if (requestedNumber >= FIRST_NUMBER && !usedNumbers.contains(requestedNumber)) {
                return formatter.format(requestedNumber);
            }
        }
        return formatter.format(firstFreeNumber(usedNumbers));
    }

    public int firstFreeNumber(Set<Integer> usedNumbers) {
        int candidate = FIRST_NUMBER;
        while (usedNumbers.contains(candidate)) {
            candidate++;
        }
        return candidate;
    }

    /** Numbers of the existing codes; a code that does not follow the format is ignored. */
    public Set<Integer> usedNumbers(Collection<String> codes, CodeFormatter formatter) {
        Set<Integer> numbers = new HashSet<>();
        for (String code : codes) {
            try {
                numbers.add(formatter.extractNumericPart(code));
            } catch (IllegalArgumentException ignored) {
                // codes outside the standard format never block a number
            }
        }
        return numbers;
    }
}
