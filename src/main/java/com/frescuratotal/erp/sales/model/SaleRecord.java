package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PROCESO: Un renglon de la lista de ventas registradas.
 *
 * @param saleId         id_venta
 * @param saleNumber     numero de la venta, ej. VEN-2026-0054
 * @param saleDate       fecha y hora de la venta
 * @param customerName   nombre del cliente
 * @param total          total de la venta
 * @param statusName     estado de la venta
 * @param invoiceNumber  numero de factura (vacio si la venta no tiene)
 * @param seller         usuario que hizo la venta
 *
 * @author LUISA CAICEDO
 */
public record SaleRecord(
        int saleId,
        String saleNumber,
        LocalDateTime saleDate,
        String customerName,
        BigDecimal total,
        String statusName,
        String invoiceNumber,
        String seller) {
}
