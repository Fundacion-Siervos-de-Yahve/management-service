package org.fundacionsiervos.management.document;

import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Set DOCUMENT_SAMPLES to a folder to keep the generated files and look at them. */
class DocumentIT extends AbstractIntegrationTest {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final float SAMPLE_DPI = 100;

    private Product product;

    @BeforeEach
    void setUp() throws Exception {
        product = saveProduct(link(saveSupplier("05"), saveCategory("01")), "21", null);
        String today = LocalDate.now().toString();
        mockMvc.perform(post("/inventory/entries").contentType(JSON).content("{\"supplierId\":" + product.getSupplier().getId()
                        + ",\"reason\":\"PURCHASE\",\"movementDate\":\"" + today + "\",\"reference\":\"Restaurada\",\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":5,\"unitCost\":9}]}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/customers").contentType(JSON)
                        .content("{\"name\":\"Luis Prueba\",\"address\":\"5ta. Comunidad\",\"mobile\":\"0990000000\"}"))
                .andExpect(status().isCreated());
        Long customer = jdbc.queryForObject("SELECT id FROM customers", Long.class);
        mockMvc.perform(post("/sales").contentType(JSON).content("{\"customerId\":" + customer + ",\"saleDate\":\"" + today
                        + "\",\"notes\":\"Entregado\",\"payments\":[{\"method\":\"CASH\",\"amount\":30}],\"lines\":[{\"productId\":"
                        + product.getId() + ",\"quantity\":2}]}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/proformas").contentType(JSON).content("{\"customerId\":" + customer + ",\"date\":\"" + today
                        + "\",\"lines\":[{\"productId\":" + product.getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isCreated());
    }

    private String check(String name, String url, Object... variables) throws Exception {
        return check(name, 1, url, variables);
    }

    private String check(String name, int pages, String url, Object... variables) throws Exception {
        byte[] pdf = mockMvc.perform(get(url, variables).param("format", "PDF")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        byte[] xlsx = mockMvc.perform(get(url, variables).param("format", "XLSX")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        WorkbookFactory.create(new ByteArrayInputStream(xlsx)).close();
        String folder = System.getenv("DOCUMENT_SAMPLES");
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(pages, document.getNumberOfPages(), name);
            if (folder != null) {
                Files.write(Path.of(folder, name + ".pdf"), pdf);
                Files.write(Path.of(folder, name + ".xlsx"), xlsx);
                ImageIO.write(new PDFRenderer(document).renderImageWithDPI(0, SAMPLE_DPI), "png", Path.of(folder, name + ".png").toFile());
            }
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void saleNoteHasTheOriginalAndTheCopyOnOnePage() throws Exception {
        Long sale = jdbc.queryForObject("SELECT id FROM sales", Long.class);
        String text = check("nota", "/documents/sales/{id}", sale);
        assertEquals(2, text.split("VALOR TOTAL", -1).length - 1);
        assertTrue(text.contains("Luis Prueba"));
        assertTrue(text.contains("50121"));
    }

    @Test
    void proformaAndEntryDocuments() throws Exception {
        Long proforma = jdbc.queryForObject("SELECT id FROM proformas", Long.class);
        assertTrue(check("proforma", "/documents/proformas/{id}", proforma).contains("PUEDEN VARIAR"));
        String code = jdbc.queryForObject("SELECT document_code FROM inventory_movements WHERE direction = 'IN'", String.class);
        String entry = check("ingreso", "/documents/movements?code={code}", code);
        assertEquals(2, entry.split("INGRESO DE MERCADERIA", -1).length - 1);
    }

    @Test
    void reportsInventoryAnnexAndKardex() throws Exception {
        String today = LocalDate.now().toString();
        String sales = check("ventas", 4, "/documents/sales-report?from={from}&to={to}", today, today);
        assertTrue(sales.contains("Luis Prueba"));
        assertTrue(check("quito", "/documents/quito-report?period={p}", YearMonth.now().toString()).contains("REPORTE DE VENTAS"));
        assertTrue(check("anexo", "/documents/inventory?date={date}&acquisitionType=GYE_COMPRADA", today).contains("PR050121"));
        assertTrue(check("kardex", "/documents/kardex/{id}", product.getId()).contains("Método PEPS"));
    }
}
