package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;

/**
 * PROCESO: Un renglon de un resumen del reporte de ventas: el grupo
 * (cliente o vendedor), cuantas ventas tiene y cuanto suman.
 *
 * @param group  nombre del cliente o del vendedor
 * @param sales  numero de ventas
 * @param total  suma de los totales de esas ventas
 *
 * @author LUISA CAICEDO
 */
public record SalesReportLine(String group, long sales, BigDecimal total) {
}
