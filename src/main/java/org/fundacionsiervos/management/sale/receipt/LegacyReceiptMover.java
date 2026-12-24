package org.fundacionsiervos.management.sale.receipt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.sale.entity.PaymentReceipt;
import org.fundacionsiervos.management.sale.entity.SalePayment;
import org.fundacionsiervos.management.sale.repository.PaymentReceiptRepository;
import org.fundacionsiervos.management.sale.repository.SalePaymentRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.List;

/**
 * Moves the receipts that were kept inside the database to the folder, exactly as they were. A receipt leaves
 * the database only after its file was written and read back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyReceiptMover implements ApplicationRunner {
    private static final String UNKNOWN_EXTENSION = "bin";

    private final PaymentReceiptRepository receiptRepository;
    private final SalePaymentRepository paymentRepository;
    private final ReceiptStorage storage;
    private final TransactionTemplate transaction;

    @Override
    public void run(ApplicationArguments args) {
        List<Long> ids = receiptRepository.findAllIds();
        // One at a time, so only one file is in memory.
        ids.forEach(id -> transaction.executeWithoutResult(status -> move(id)));
        if (!ids.isEmpty()) {
            log.info("Moved {} receipts from the database to the folder", ids.size());
        }
    }

    private void move(Long paymentId) {
        PaymentReceipt stored = receiptRepository.findById(paymentId).orElseThrow();
        SalePayment payment = paymentRepository.findById(paymentId).orElseThrow();
        String extension = ReceiptType.of(stored.getContent()).map(ReceiptType::extension).orElse(UNKNOWN_EXTENSION);
        String file = storage.save(new ReceiptContent(stored.getContent(), payment.getReceiptType(), extension));
        if (!storage.read(file).map(written -> Arrays.equals(written, stored.getContent())).orElse(false)) {
            throw new IllegalStateException("The receipt of payment " + paymentId + " was not written correctly");
        }
        payment.setReceiptFile(file);
        receiptRepository.delete(stored);
    }
}
