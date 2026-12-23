package org.fundacionsiervos.management.inventory.service;

import org.fundacionsiervos.management.inventory.entity.DocumentSequence;
import org.fundacionsiervos.management.inventory.repository.DocumentSequenceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Codes such as {@code IMC 26-010}: separate sequences for entries and exits, restarting every year. */
@Service
public class DocumentNumberService {
    public static final String ENTRY_PREFIX = "IMC";
    public static final String EXIT_PREFIX = "EMC";
    private static final int TWO_DIGIT_YEAR = 100;
    private static final int FIRST_NUMBER = 1;

    private final DocumentSequenceRepository repository;
    private final int startYear;
    private final int firstEntry;
    private final int firstExit;

    public DocumentNumberService(DocumentSequenceRepository repository,
                                 @Value("${app.inventory.numbering.year:0}") int startYear,
                                 @Value("${app.inventory.numbering.first-entry:1}") int firstEntry,
                                 @Value("${app.inventory.numbering.first-exit:1}") int firstExit) {
        this.repository = repository;
        this.startYear = startYear;
        this.firstEntry = firstEntry;
        this.firstExit = firstExit;
    }

    @Transactional
    public String next(String prefix, LocalDate date) {
        var key = new DocumentSequence.Key(prefix, date.getYear());
        DocumentSequence sequence = repository.findById(key)
                .orElseGet(() -> repository.save(new DocumentSequence(key, firstNumber(prefix, date.getYear()) - 1)));
        return "%s %02d-%03d".formatted(prefix, date.getYear() % TWO_DIGIT_YEAR, sequence.advance());
    }

    private int firstNumber(String prefix, int year) {
        if (year != startYear) {
            return FIRST_NUMBER;
        }
        return ENTRY_PREFIX.equals(prefix) ? firstEntry : firstExit;
    }
}
