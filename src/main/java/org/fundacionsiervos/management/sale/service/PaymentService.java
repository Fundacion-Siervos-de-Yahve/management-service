package org.fundacionsiervos.management.sale.service;

import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.sale.dto.BankAccountDTO;
import org.fundacionsiervos.management.sale.dto.PaymentRequestDTO;
import org.fundacionsiervos.management.sale.entity.*;
import org.fundacionsiervos.management.sale.exception.SaleNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.BankAccountRepository;
import org.fundacionsiervos.management.sale.receipt.ReceiptContent;
import org.fundacionsiervos.management.sale.receipt.ReceiptProcessor;
import org.fundacionsiervos.management.sale.receipt.ReceiptStorage;
import org.fundacionsiervos.management.sale.repository.SalePaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private static final int RECEIPT_NAME_MAX = 150;

    private final BankAccountRepository bankAccountRepository;
    private final SalePaymentRepository paymentRepository;
    private final ReceiptProcessor receiptProcessor;
    private final ReceiptStorage receiptStorage;
    private final Clock clock;
    private final ChangeLogger changeLogger;

    @Transactional(readOnly = true)
    public List<BankAccountDTO> bankAccounts() {
        return bankAccountRepository.findAll().stream().map(BankAccountDTO::from).toList();
    }

    /** Adds a payment to a sale that the caller already loaded; it never exceeds the balance. */
    @Transactional
    public void register(Sale sale, PaymentRequestDTO request, LocalDate defaultDate) {
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new SaleRuleException("La nota de venta está anulada");
        }
        LocalDate date = request.date() != null ? request.date() : defaultDate;
        if (date.isAfter(LocalDate.now(clock))) {
            throw new SaleRuleException("La fecha del pago no puede ser futura");
        }
        if (request.amount().compareTo(sale.getBalance()) > 0) {
            throw new SaleRuleException("El pago supera el saldo de $" + sale.getBalance());
        }
        SalePayment payment = new SalePayment();
        payment.setSale(sale);
        payment.setDate(date);
        payment.setMethod(request.method());
        payment.setAmount(request.amount());
        if (request.method() == PaymentMethod.TRANSFER) {
            if (request.bankAccountId() == null) {
                throw new SaleRuleException("Elija la cuenta que recibió la transferencia");
            }
            payment.setBankAccount(bankAccountRepository.findById(request.bankAccountId())
                    .orElseThrow(() -> new SaleRuleException("La cuenta bancaria no existe")));
            String reference = request.referenceNumber();
            payment.setReferenceNumber(reference == null || reference.isBlank() ? null : reference.trim());
        }
        payment.setCreatedAt(LocalDateTime.now(clock));
        sale.getPayments().add(paymentRepository.save(payment));
        log.info("Payment registered: sale number={}, method={}, amount={}", sale.getNumber(), request.method(),
                request.amount());
    }

    /** The account money leaves from when it is given back by transfer; null for cash. */
    public BankAccount refundAccount(PaymentMethod method, Long bankAccountId) {
        if (method == null) {
            throw new SaleRuleException("Indique cómo se devolvió el dinero");
        }
        if (method == PaymentMethod.CASH) {
            return null;
        }
        if (bankAccountId == null) {
            throw new SaleRuleException("Elija la cuenta desde la que se devolvió el dinero");
        }
        return bankAccountRepository.findById(bankAccountId)
                .orElseThrow(() -> new SaleRuleException("La cuenta bancaria no existe"));
    }

    /** A new file replaces the one shown; the previous one stays in the folder. */
    @Transactional
    public void attachReceipt(Long paymentId, MultipartFile file) {
        SalePayment payment = get(paymentId);
        ReceiptContent content;
        try {
            content = receiptProcessor.process(file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        changeLogger.action(ChangedEntity.RECEIPT, paymentId, "Nota de venta " + payment.getSale().getNumber(),
                payment.getReceiptFile() == null ? "Comprobante adjuntado" : "Comprobante reemplazado");
        payment.setReceiptFile(receiptStorage.save(content));
        payment.setReceiptName(receiptName(file.getOriginalFilename(), content.extension()));
        payment.setReceiptType(content.type());
        log.info("Receipt attached: paymentId={}, uploaded={}, stored={}", paymentId, file.getSize(), content.bytes().length);
    }

    /** The name the person knows, with the extension of what was really stored. */
    private static String receiptName(String uploaded, String extension) {
        String name = uploaded == null || uploaded.isBlank() ? "comprobante" : uploaded;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        int room = RECEIPT_NAME_MAX - extension.length() - 1;
        return (base.length() > room ? base.substring(base.length() - room) : base) + "." + extension;
    }

    public record Receipt(String name, String type, byte[] content) {}

    @Transactional(readOnly = true)
    public Receipt receipt(Long paymentId) {
        SalePayment payment = get(paymentId);
        if (payment.getReceiptFile() == null) {
            throw new SaleNotFoundException("El pago no tiene comprobante");
        }
        byte[] content = receiptStorage.read(payment.getReceiptFile())
                .orElseThrow(() -> new SaleNotFoundException("No se encontró el archivo del comprobante"));
        return new Receipt(payment.getReceiptName(), payment.getReceiptType(), content);
    }

    private SalePayment get(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new SaleNotFoundException("El pago no existe"));
    }
}
