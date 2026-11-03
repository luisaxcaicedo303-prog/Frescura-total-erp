package com.frescuratotal.erp.suppliers.model;

import java.math.BigDecimal;

/**
 * PROCESO: Representa la relacion entre un proveedor y un producto que
 * puede suministrar.
 *
 * @author LUISA CAICEDO
 */
public class SupplierProduct {

    // Identificador del proveedor
    private int supplierId;

    // Identificador del producto que suministra
    private int productId;

    // Nombre del proveedor
    private String supplierName;

    // Nombre del producto
    private String productName;

    // Categoria del producto
    private String categoryName;

    // Unidad de medida del producto (kg, litro, unidad)
    private String unitOfMeasure;

    // Precio base del producto
    private BigDecimal basePrice;

    // Constructor vacio para crear la relacion sin datos iniciales
    public SupplierProduct() {
    }

    // Devuelve el identificador del proveedor
    public int getSupplierId() {
        return supplierId;
    }

    // Guarda el identificador del proveedor
    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    // Devuelve el identificador del producto
    public int getProductId() {
        return productId;
    }

    // Guarda el identificador del producto
    public void setProductId(int productId) {
        this.productId = productId;
    }

    // Devuelve el nombre del proveedor
    public String getSupplierName() {
        return supplierName;
    }

    // Guarda el nombre del proveedor
    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    // Devuelve el nombre del producto
    public String getProductName() {
        return productName;
    }

    // Guarda el nombre del producto
    public void setProductName(String productName) {
        this.productName = productName;
    }

    // Devuelve la categoria del producto
    public String getCategoryName() {
        return categoryName;
    }

    // Guarda la categoria del producto
    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    // Devuelve la unidad de medida del producto
    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    // Guarda la unidad de medida del producto
    public void setUnitOfMeasure(String unitOfMeasure) {
        this.unitOfMeasure = unitOfMeasure;
    }

    // Devuelve el precio base del producto
    public BigDecimal getBasePrice() {
        return basePrice;
    }

    // Guarda el precio base del producto
    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    // Muestra la informacion de la relacion entre proveedor y producto
    @Override
    public String toString() {
        return "SupplierProduct{"
                + "supplierId=" + supplierId
                + ", productId=" + productId
                + ", supplierName='" + supplierName + '\''
                + ", productName='" + productName + '\''
                + ", categoryName='" + categoryName + '\''
                + ", unitOfMeasure='" + unitOfMeasure + '\''
                + ", basePrice=" + basePrice
                + '}';
    }
}
