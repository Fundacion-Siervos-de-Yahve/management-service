package org.fundacionsiervos.management.common.code;

import org.springframework.stereotype.Component;

import java.util.function.Predicate;

@Component
public class CodeGenerator {

    public String generate(
            String requestedCode,
            int nextAvailableNumber,
            Predicate<String> codeExists,
            CodeFormatter formatter
    ) {
        int finalNumber = nextAvailableNumber;

        if (requestedCode != null) {
            int requestedNumber = formatter.extractNumericPart(requestedCode);
            boolean exists = codeExists.test(requestedCode);

            if (requestedNumber >= nextAvailableNumber && !exists) {
                finalNumber = requestedNumber;
            }
        }

        return formatter.format(finalNumber);
    }
}
