package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.nio.file.Path;

/**
 * PROCESO: Resultado de una venta confirmada: los numeros que se crearon,
 * el total cobrado y donde quedo el PDF de la factura.
 *
 * @param saleId         id de la venta
 * @param saleNumber     numero de la venta
 * @param invoiceNumber  numero de la factura
 * @param total          total cobrado
 * @param pdfPath        donde se guardo el PDF (vacio si no se pudo crear)
 * @param pdfError       por que no se pudo crear el PDF (vacio si salio bien)
 *
 * @author LUISA CAICEDO
 */
public record ConfirmedSale(
        int saleId,
        String saleNumber,
        String invoiceNumber,
        BigDecimal total,
        Path pdfPath,
        String pdfError) {

    // devuelve el mismo resultado pero con los datos del PDF
    public ConfirmedSale withPdf(Path path, String error) {
        return new ConfirmedSale(saleId, saleNumber, invoiceNumber, total, path, error);
    }
}
