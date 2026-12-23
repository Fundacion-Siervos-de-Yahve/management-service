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
import org.fundacionsiervos.management.sale.repository.PaymentReceiptRepository;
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
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private static final Set<String> RECEIPT_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
    private static final int RECEIPT_NAME_MAX = 150;

    private final BankAccountRepository bankAccountRepository;
    private final SalePaymentRepository paymentRepository;
    private final PaymentReceiptRepository receiptRepository;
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

    @Transactional
    public void attachReceipt(Long paymentId, MultipartFile file) {
        SalePayment payment = get(paymentId);
        if (file.isEmpty() || !RECEIPT_TYPES.contains(file.getContentType())) {
            throw new SaleRuleException("El comprobante debe ser una imagen (JPG, PNG o WEBP) o un PDF");
        }
        try {
            receiptRepository.save(new PaymentReceipt(paymentId, file.getBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        changeLogger.action(ChangedEntity.RECEIPT, paymentId, "Nota de venta " + payment.getSale().getNumber(),
                payment.getReceiptName() == null ? "Comprobante adjuntado" : "Comprobante reemplazado");
        String name = file.getOriginalFilename() == null ? "comprobante" : file.getOriginalFilename();
        payment.setReceiptName(name.length() > RECEIPT_NAME_MAX ? name.substring(name.length() - RECEIPT_NAME_MAX) : name);
        payment.setReceiptType(file.getContentType());
        log.info("Receipt attached: paymentId={}, bytes={}", paymentId, file.getSize());
    }

    public record Receipt(String name, String type, byte[] content) {}

    @Transactional(readOnly = true)
    public Receipt receipt(Long paymentId) {
        SalePayment payment = get(paymentId);
        PaymentReceipt stored = receiptRepository.findById(paymentId)
                .orElseThrow(() -> new SaleNotFoundException("El pago no tiene comprobante"));
        return new Receipt(payment.getReceiptName(), payment.getReceiptType(), stored.getContent());
    }

    private SalePayment get(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new SaleNotFoundException("El pago no existe"));
    }
}
