package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * PROCESO: Todo lo que necesita el PDF de la factura. Se lee de MySQL
 * despues de guardar la venta: empresa, cliente, venta, lineas, totales,
 * CUFE y QR.
 *
 * @param invoiceId      id_factura
 * @param invoiceNumber  numero de factura, ej. FAC-2026-0051
 * @param cufe           CUFE simulado
 * @param qrContent      texto que va dentro del QR
 * @param issuedAt       fecha y hora en que se emitio
 * @param saleId         id de la venta
 * @param saleNumber     numero de la venta
 * @param saleDate       fecha de la venta
 * @param seller         vendedor
 * @param company        datos de la empresa
 * @param customer       datos del cliente
 * @param lines          lineas de la venta (una por lote)
 * @param subtotal       subtotal
 * @param discountTotal  total de descuentos
 * @param taxTotal       total de IVA
 * @param total          total a pagar
 *
 * @author LUISA CAICEDO
 */
public record InvoiceData(
        int invoiceId,
        String invoiceNumber,
        String cufe,
        String qrContent,
        LocalDateTime issuedAt,
        int saleId,
        String saleNumber,
        LocalDateTime saleDate,
        String seller,
        CompanyInfo company,
        Customer customer,
        List<SaleLine> lines,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal total) {

    // guarda una copia de las lineas para que nadie las cambie desde afuera
    public InvoiceData {
        lines = List.copyOf(lines);
    }
}
