package com.frescuratotal.erp.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * PROCESO: Representa la venta de un lote a un cliente. Sirve para saber a
 * quien se le entrego mercancia de un lote.
 *
 * @author LUISA CAICEDO
 */
public class LotSale {

    private final String customerName;
    private final String customerDocument;
    private final String saleNumber;
    private final LocalDate saleDate;
    private final BigDecimal quantity;
    private final String saleStatus;

    public LotSale(String customerName, String customerDocument,
            String saleNumber, LocalDate saleDate,
            BigDecimal quantity, String saleStatus) {
        this.customerName = customerName;
        this.customerDocument = customerDocument;
        this.saleNumber = saleNumber;
        this.saleDate = saleDate;
        this.quantity = quantity;
        this.saleStatus = saleStatus;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerDocument() {
        return customerDocument;
    }

    public String getSaleNumber() {
        return saleNumber;
    }

    // puede ser vacio si la venta no tiene fecha
    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getSaleStatus() {
        return saleStatus;
    }
}
