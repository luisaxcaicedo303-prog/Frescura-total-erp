
package com.frescuratotal.erp.suppliers.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PROCESO: Representa una entrega de mercancia de un proveedor (un lote
 * recibido) junto con su resultado de calidad.
 *
 * @author LUISA CAICEDO
 */
public class SupplierDelivery {

    // Datos principales de la entrega
    private int lotId;
    private String lotNumber;
    private int supplierId;
    private String supplierName;
    private int productId;
    private String productName;

    // Cantidad y fecha de ingreso de la mercancia
    private BigDecimal initialQuantity;
    private LocalDateTime receptionDate;

    // Precio que se pago por cada unidad recibida
    private BigDecimal purchasePrice;

    // Resultado de la ultima inspeccion de calidad (vacio si no tiene)
    private String qualityResult;

    // Crea una entrega sin datos iniciales
    public SupplierDelivery() {
    }

    // Devuelve el identificador del lote
    public int getLotId() {
        return lotId;
    }

    // Guarda el identificador del lote
    public void setLotId(int lotId) {
        this.lotId = lotId;
    }

    // Devuelve el numero del lote
    public String getLotNumber() {
        return lotNumber;
    }

    // Guarda el numero del lote
    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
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

    // Devuelve el identificador del producto
    public int getProductId() {
        return productId;
    }

    // Guarda el identificador del producto
    public void setProductId(int productId) {
        this.productId = productId;
    }

    // Devuelve el nombre del producto
    public String getProductName() {
        return productName;
    }

    // Guarda el nombre del producto
    public void setProductName(String productName) {
        this.productName = productName;
    }

    // Devuelve la cantidad recibida inicialmente
    public BigDecimal getInitialQuantity() {
        return initialQuantity;
    }

    // Guarda la cantidad recibida inicialmente
    public void setInitialQuantity(BigDecimal initialQuantity) {
        this.initialQuantity = initialQuantity;
    }

    // Devuelve la fecha y hora en que se recibio la mercancia
    public LocalDateTime getReceptionDate() {
        return receptionDate;
    }

    // Guarda la fecha y hora de recepcion de la mercancia
    public void setReceptionDate(LocalDateTime receptionDate) {
        this.receptionDate = receptionDate;
    }

    // Devuelve el precio pagado por cada unidad
    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    // Guarda el precio pagado por cada unidad
    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    // Devuelve el resultado de la ultima inspeccion (vacio si no tiene)
    public String getQualityResult() {
        return qualityResult;
    }

    // Guarda el resultado de la ultima inspeccion
    public void setQualityResult(String qualityResult) {
        this.qualityResult = qualityResult;
    }

    // Calcula el valor de la entrega: cantidad por precio de compra
    public BigDecimal getTotalValue() {
        if (initialQuantity == null || purchasePrice == null) {
            return BigDecimal.ZERO;
        }

        return initialQuantity.multiply(purchasePrice);
    }

    // Muestra la informacion de la entrega
    @Override
    public String toString() {
        return "SupplierDelivery{"
                + "lotId=" + lotId
                + ", lotNumber='" + lotNumber + '\''
                + ", supplierId=" + supplierId
                + ", supplierName='" + supplierName + '\''
                + ", productId=" + productId
                + ", productName='" + productName + '\''
                + ", initialQuantity=" + initialQuantity
                + ", receptionDate=" + receptionDate
                + ", purchasePrice=" + purchasePrice
                + ", qualityResult='" + qualityResult + '\''
                + '}';
    }
}
