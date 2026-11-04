package com.frescuratotal.erp.sales.model;

import java.nio.file.Path;
import java.util.List;

/**
 * PROCESO: Lo que pasa al exportar el reporte de ventas: donde quedo el
 * archivo CSV y lo que se leyo de vuelta para comprobarlo.
 *
 * @param file          archivo creado
 * @param salesIncluded ventas que entraron en las sumas (sin canceladas)
 * @param linesWritten  lineas que se escribieron
 * @param linesRead     lineas que se leyeron al comprobar
 * @param preview       primeras lineas leidas del archivo
 * @param topCustomers  los clientes que mas compraron
 *
 * @author LUISA CAICEDO
 */
public record SalesReportResult(Path file, int salesIncluded, int linesWritten, int linesRead,
        List<String> preview, List<SalesReportLine> topCustomers) {
}
