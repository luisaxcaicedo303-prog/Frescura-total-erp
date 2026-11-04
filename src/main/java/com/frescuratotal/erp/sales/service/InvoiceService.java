package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.sales.dao.InvoiceDAO;
import com.frescuratotal.erp.sales.model.InvoiceData;
import com.frescuratotal.erp.sales.model.SaleSummary;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Objects;

/**
 * PROCESO: Ayudas de la factura: arma el CUFE y el texto del QR (los dos
 * SIMULADOS), busca una factura guardada en MySQL y pide su PDF.
 *
 * El CUFE se parece al de la DIAN (un codigo SHA-384 de 96 letras y
 * numeros) pero es solo para fines academicos. No se envia nada a la DIAN.
 *
 * @author LUISA CAICEDO
 */
public class InvoiceService {

    // marca que va en el CUFE y en el QR para que nunca se confundan con uno real
    static final String SIMULATION_KEY = "SIMULACION-ACADEMICA-FRESCURA-TOTAL";
    static final String QR_HEADER = "SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN";

    // la columna facturas.enlace_qr acepta maximo 255 caracteres
    private static final int QR_MAX_LENGTH = 255;

    // formato de fecha y hora: 2026-11-03T16:30:00
    private static final DateTimeFormatter ISO_SECONDS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final InvoiceDAO invoiceDAO;
    private final InvoicePdfService pdfService;

    // uso normal: crea su propio DAO y su servicio de PDF
    public InvoiceService() {
        this(new InvoiceDAO(), new InvoicePdfService());
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public InvoiceService(InvoiceDAO invoiceDAO, InvoicePdfService pdfService) {
        this.invoiceDAO = Objects.requireNonNull(invoiceDAO);
        this.pdfService = Objects.requireNonNull(pdfService);
    }

    // CUFE simulado: junta los datos de la factura y saca su SHA-384 (96 caracteres)
    public String buildCufe(String invoiceNumber, LocalDateTime issuedAt, SaleSummary summary,
            String companyNit, String customerDocument) {

        String source = String.join("|",
                invoiceNumber,
                ISO_SECONDS.format(issuedAt),
                summary.subtotal().toPlainString(),
                summary.discountTotal().toPlainString(),
                summary.taxTotal().toPlainString(),
                summary.total().toPlainString(),
                companyNit,
                customerDocument,
                SIMULATION_KEY);

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-384");
            return HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // Java 21 siempre trae SHA-384, esto no deberia pasar
            throw new IllegalStateException("SHA-384 no disponible", e);
        }
    }

    // texto que se guarda en facturas.enlace_qr y que va dentro del QR
    public String buildQrContent(String invoiceNumber, LocalDateTime issuedAt, String companyNit,
            String customerDocument, BigDecimal total, String cufe) {

        String content = String.join("|",
                QR_HEADER,
                invoiceNumber,
                ISO_SECONDS.format(issuedAt),
                "NIT " + companyNit,
                "CLIENTE " + customerDocument,
                "TOTAL " + total.toPlainString(),
                "CUFE " + cufe);

        if (content.length() > QR_MAX_LENGTH) {
            throw new IllegalStateException("El contenido del QR supera "
                    + QR_MAX_LENGTH + " caracteres.");
        }
        return content;
    }

    // busca la factura por su numero FAC-... o por el numero de venta VEN-...
    // devuelve null si no existe
    public InvoiceData findInvoice(String number) throws SQLException {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Debe escribir el numero de factura o de venta.");
        }
        return invoiceDAO.findByInvoiceOrSaleNumber(number.trim().toUpperCase());
    }

    // hace el PDF de la factura y devuelve donde quedo guardado
    public Path createPdf(InvoiceData invoice) throws IOException {
        if (invoice == null) {
            throw new IllegalArgumentException("La factura no existe.");
        }
        return pdfService.generate(invoice);
    }
}
