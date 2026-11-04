package com.frescuratotal.erp.sales.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.frescuratotal.erp.sales.dao.SalesDAO;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SalesReportLine;
import com.frescuratotal.erp.sales.model.SalesReportResult;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * PROCESO: Prueba el reporte de ventas: que las sumas por cliente,
 * vendedor y estado den bien, que las canceladas no se sumen y que el
 * archivo CSV se guarde y se pueda volver a leer. Usa un DAO simulado y
 * una carpeta temporal, asi no necesita la base de datos.
 *
 * @author LUISA CAICEDO
 */
class SalesReportServiceTest {

    // carpeta temporal que JUnit borra al terminar
    @TempDir
    Path folder;

    // reloj fijo para que el nombre del archivo siempre sea el mismo
    private final Clock clock = Clock.fixed(
            LocalDate.of(2026, 11, 4).atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    // arma una venta de prueba
    private static SaleRecord sale(int id, String customer, String total, String status,
            String seller) {
        return new SaleRecord(id, "VEN-2026-000" + id, LocalDateTime.of(2026, 11, id, 10, 0),
                customer, new BigDecimal(total), status, "FAC-2026-000" + id, seller);
    }

    // ventas de prueba: Ana compra dos veces, Hotel Sol una y una venta cancelada
    private static final List<SaleRecord> SALES = List.of(
            sale(1, "Ana Torres", "100000.00", "Registrada", "Laura Vendedora"),
            sale(2, "Hotel Sol", "250000.00", "Entregada", "Laura Vendedora"),
            sale(3, "Ana Torres", "50000.50", "En Transito", "Pedro Vendedor"),
            sale(4, "Hotel Sol", "999999.00", "Cancelada", "Pedro Vendedor"));

    private SalesReportService service() {
        return new SalesReportService(mock(SalesDAO.class), folder, clock);
    }

    // las canceladas no cuentan en la plata
    @Test
    void noSumaLasVentasCanceladas() {
        SalesReportService service = service();

        assertEquals(3, service.validSales(SALES).size());
        assertEquals(new BigDecimal("400000.50"), service.grandTotal(SALES));
    }

    // agrupa por cliente y ordena del que mas compro al que menos
    @Test
    void agrupaPorClienteDeMayorAMenor() {
        List<SalesReportLine> lines = service().totalsByCustomer(SALES);

        assertEquals(2, lines.size());
        assertEquals("Hotel Sol", lines.get(0).group());
        assertEquals(new BigDecimal("250000.00"), lines.get(0).total());
        assertEquals("Ana Torres", lines.get(1).group());
        assertEquals(2, lines.get(1).sales());
        assertEquals(new BigDecimal("150000.50"), lines.get(1).total());
    }

    // agrupa por vendedor
    @Test
    void agrupaPorVendedor() {
        List<SalesReportLine> lines = service().totalsBySeller(SALES);

        assertEquals("Laura Vendedora", lines.get(0).group());
        assertEquals(new BigDecimal("350000.00"), lines.get(0).total());
        assertEquals(new BigDecimal("50000.50"), lines.get(1).total());
    }

    // cuenta las ventas de cada estado, incluidas las canceladas
    @Test
    void cuentaVentasPorEstado() {
        Map<String, Long> byStatus = service().countByStatus(SALES);

        assertEquals(4, byStatus.size());
        assertEquals(1L, byStatus.get("Cancelada"));
    }

    // guarda el archivo, lo vuelve a leer y tiene las mismas lineas
    @Test
    void guardaYLeeElArchivoCsv() throws Exception {
        SalesDAO dao = mock(SalesDAO.class);
        when(dao.findAllSales()).thenReturn(SALES);
        SalesReportService service = new SalesReportService(dao, folder, clock);

        SalesReportResult result = service.exportSalesReport();

        assertEquals(folder.resolve("reporte_ventas_2026-11-04.csv"), result.file());
        assertTrue(Files.exists(result.file()));
        assertEquals(result.linesWritten(), result.linesRead());
        assertEquals(3, result.salesIncluded());

        List<String> lines = service.readReport(result.file());
        assertTrue(lines.contains("VEN-2026-0003;2026-11-03;Ana Torres;Pedro Vendedor;"
                + "En Transito;FAC-2026-0003;50000,50"));
        assertTrue(lines.contains("TOTAL VENDIDO (sin canceladas);400000,50"));
    }

    // si no hay ventas no crea un archivo vacio
    @Test
    void noExportaSiNoHayVentas() throws Exception {
        SalesDAO dao = mock(SalesDAO.class);
        when(dao.findAllSales()).thenReturn(List.of());

        assertThrows(IllegalStateException.class,
                () -> new SalesReportService(dao, folder, clock).exportSalesReport());
    }

    // un texto con punto y coma va entre comillas para no partir la columna
    @Test
    void protegeTextosConPuntoYComa() {
        assertEquals("\"Frutas; Verduras\"", service().csv("Frutas; Verduras"));
        assertEquals("Normal", service().csv("Normal"));
    }
}
