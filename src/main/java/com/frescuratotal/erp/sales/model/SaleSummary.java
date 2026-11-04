package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * PROCESO: Las lineas del pedido (ya repartidas por lote con FEFO) y sus
 * totales. Es lo que ve el vendedor antes de confirmar y lo que se guarda
 * cuando confirma.
 *
 * @param lines          una linea por cada lote usado
 * @param subtotal       suma de cantidad x precio
 * @param discountTotal  suma de los descuentos
 * @param taxTotal       suma del IVA
 * @param total          subtotal - descuentos + IVA
 *
 * @author LUISA CAICEDO
 */
public record SaleSummary(
        List<SaleLine> lines,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal total) {

    // guarda una copia de las lineas para que nadie las cambie desde afuera
    public SaleSummary {
        lines = List.copyOf(lines);
    }
}
