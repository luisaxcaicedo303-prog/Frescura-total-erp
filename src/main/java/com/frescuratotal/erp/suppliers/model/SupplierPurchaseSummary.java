package com.frescuratotal.erp.suppliers.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PROCESO: Representa el resumen de compras de un proveedor: cuantas
 * entregas y cuanto se le ha comprado.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPurchaseSummary {

    // Datos del proveedor
    private int supplierId;
    private String supplierName;

    // Cantidad de entregas y de productos distintos recibidos
    private int totalDeliveries;
    private int distinctProducts;

    // Valor total comprado (cantidad por precio de cada lote)
    private BigDecimal totalSpent = BigDecimal.ZERO;

    // Primera y ultima entrega (vacio si no hay entregas)
    private LocalDateTime firstDelivery;
    private LocalDateTime lastDelivery;

    // Crea un resumen sin datos iniciales
    public SupplierPurchaseSummary() {
    }

    // Devuelve el identificador del proveedor
    public int getSupplierId() {
        return supplierId;
    }

    // Guarda el identificador del proveedor
    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    // Devuelve el nombre del proveedor
    public String getSupplierName() {
        return supplierName;
    }

    // Guarda el nombre del proveedor
    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    // Devuelve la cantidad de entregas
    public int getTotalDeliveries() {
        return totalDeliveries;
    }

    // Guarda la cantidad de entregas
    public void setTotalDeliveries(int totalDeliveries) {
        this.totalDeliveries = totalDeliveries;
    }

    // Devuelve la cantidad de productos distintos recibidos
    public int getDistinctProducts() {
        return distinctProducts;
    }

    // Guarda la cantidad de productos distintos recibidos
    public void setDistinctProducts(int distinctProducts) {
        this.distinctProducts = distinctProducts;
    }

    // Devuelve el valor total comprado
    public BigDecimal getTotalSpent() {
        return totalSpent;
    }

    // Guarda el valor total comprado
    public void setTotalSpent(BigDecimal totalSpent) {
        this.totalSpent = totalSpent == null ? BigDecimal.ZERO : totalSpent;
    }

    // Devuelve la fecha de la primera entrega
    public LocalDateTime getFirstDelivery() {
        return firstDelivery;
    }

    // Guarda la fecha de la primera entrega
    public void setFirstDelivery(LocalDateTime firstDelivery) {
        this.firstDelivery = firstDelivery;
    }

    // Devuelve la fecha de la ultima entrega
    public LocalDateTime getLastDelivery() {
        return lastDelivery;
    }

    // Guarda la fecha de la ultima entrega
    public void setLastDelivery(LocalDateTime lastDelivery) {
        this.lastDelivery = lastDelivery;
    }

    // Muestra la informacion del resumen
    @Override
    public String toString() {
        return "SupplierPurchaseSummary{"
                + "supplierId=" + supplierId
                + ", supplierName='" + supplierName + '\''
                + ", totalDeliveries=" + totalDeliveries
                + ", distinctProducts=" + distinctProducts
                + ", totalSpent=" + totalSpent
                + ", firstDelivery=" + firstDelivery
                + ", lastDelivery=" + lastDelivery
                + '}';
    }
}
