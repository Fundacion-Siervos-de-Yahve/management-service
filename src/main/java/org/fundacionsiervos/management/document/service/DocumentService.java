package org.fundacionsiervos.management.document.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.document.engine.PdfWriter;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.document.engine.XlsxWriter;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.sale.entity.BankAccount;
import org.fundacionsiervos.management.sale.exception.ProformaNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleNotFoundException;
import org.fundacionsiervos.management.sale.repository.BankAccountRepository;
import org.fundacionsiervos.management.sale.repository.ProformaRepository;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentService {
    private final SaleRepository saleRepository;
    private final ProformaRepository proformaRepository;
    private final BankAccountRepository bankAccountRepository;
    private final InventoryMovementRepository movementRepository;
    private final XlsxWriter xlsxWriter;
    private final PdfWriter pdfWriter;

    public DocumentFile saleNote(Long id, DocumentFormat format) {
        var sale = saleRepository.findById(id).orElseThrow(() -> new SaleNotFoundException(id));
        return file("Nota de venta " + sale.getNumber(), format, List.of(SaleNoteDocument.build(sale, accounts())));
    }

    public DocumentFile proforma(Long id, DocumentFormat format) {
        var proforma = proformaRepository.findById(id).orElseThrow(() -> new ProformaNotFoundException(id));
        Sheet sheet = ProformaDocument.build(proforma, accounts());
        return file(sheet.name(), format, List.of(sheet));
    }

    public DocumentFile movement(String documentCode, DocumentFormat format) {
        List<InventoryMovement> movements = movementRepository.findByDocumentCodeOrderById(documentCode);
        if (movements.isEmpty()) {
            throw new DocumentNotFoundException(documentCode);
        }
        return file(documentCode, format, List.of(MovementDocument.build(movements)));
    }

    private List<BankAccount> accounts() {
        return bankAccountRepository.findAll(Sort.by("id"));
    }

    private DocumentFile file(String name, DocumentFormat format, List<Sheet> sheets) {
        byte[] content = format == DocumentFormat.PDF ? pdfWriter.write(sheets) : xlsxWriter.write(sheets);
        return new DocumentFile(name + "." + format.extension(), format.contentType(), content);
    }
}
