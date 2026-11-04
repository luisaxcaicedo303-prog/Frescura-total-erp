package com.frescuratotal.erp.sales.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frescuratotal.erp.sales.model.SaleSummary;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * PROCESO: Prueba el CUFE simulado y el texto del QR.
 *
 * @author LUISA CAICEDO
 */
class InvoiceServiceTest {

    // lo que se prueba
    private final InvoiceService service = new InvoiceService();

    // fecha y totales fijos para las pruebas
    private final LocalDateTime issued = LocalDateTime.of(2026, 11, 3, 16, 30, 0);

    private final SaleSummary summary = new SaleSummary(List.of(),
            new BigDecimal("288000.00"), new BigDecimal("33600.00"),
            new BigDecimal("43632.00"), new BigDecimal("298032.00"));

    // el CUFE tiene 96 caracteres y con los mismos datos sale igual
    @Test
    void cufeLooksLikeSha384AndIsRepeatable() {
        String cufe = service.buildCufe("FAC-2026-0051", issued, summary,
                "900123456-7", "800102917-9");

        assertEquals(96, cufe.length());
        assertTrue(cufe.matches("[0-9a-f]{96}"));
        assertEquals(cufe, service.buildCufe("FAC-2026-0051", issued, summary,
                "900123456-7", "800102917-9"));
    }

    // dos facturas distintas tienen CUFE distinto
    @Test
    void differentInvoicesHaveDifferentCufe() {
        String a = service.buildCufe("FAC-2026-0051", issued, summary, "900123456-7", "800102917-9");
        String b = service.buildCufe("FAC-2026-0052", issued, summary, "900123456-7", "800102917-9");
        assertNotEquals(a, b);
    }

    // el QR dice que es simulacion, trae numero y CUFE, y cabe en la columna
    @Test
    void qrContentIsMarkedAsSimulationAndFitsTheColumn() {
        String cufe = service.buildCufe("FAC-2026-0051", issued, summary,
                "900123456-7", "800102917-9");
        String qr = service.buildQrContent("FAC-2026-0051", issued, "900123456-7",
                "12345678901234567890", summary.total(), cufe);

        assertTrue(qr.startsWith(InvoiceService.QR_HEADER));
        assertTrue(qr.contains("FAC-2026-0051"));
        assertTrue(qr.contains(cufe));
        assertTrue(qr.length() <= 255);
    }
}
