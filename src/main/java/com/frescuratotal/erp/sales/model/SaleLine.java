package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;

/**
 * PROCESO: Una linea de la venta = un lote usado (tabla detalles_venta).
 * Si un producto necesita dos lotes, la venta tiene dos lineas; asi se sabe
 * siempre de que lote salio cada unidad vendida.
 *
 * Las cuentas son las mismas de los datos de prueba de database.sql:
 * subtotal = cantidad x precio, el descuento sale del subtotal, el IVA se
 * cobra sobre (subtotal - descuento) y el total = subtotal - descuento + IVA.
 *
 * @author LUISA CAICEDO
 */
public class SaleLine {

    private int lotId;                  // lote del que sale la mercancia
    private String lotNumber;           // numero del lote
    private int productId;              // producto vendido
    private String productName;         // nombre del producto
    private String unit;                // kg, litro o unidad
    private BigDecimal quantity;        // cantidad que sale de este lote
    private BigDecimal unitPrice;       // precio por unidad
    private BigDecimal discountRate;    // porcentaje de descuento, ej. 0.50
    private BigDecimal discountAmount;  // plata que se descuenta
    private String promotionName;       // solo para mostrar, no se guarda
    private BigDecimal taxRate;         // porcentaje de IVA, ej. 0.19
    private BigDecimal taxAmount;       // plata del IVA
    private BigDecimal subtotal;        // cantidad x precio
    private BigDecimal lineTotal;       // lo que paga el cliente por esta linea

    // linea vacia para llenarla despues
    public SaleLine() {
    }

    // dice si a esta linea se le aplico algun descuento
    public boolean hasDiscount() {
        return discountAmount != null && discountAmount.signum() > 0;
    }

    // getters y setters para leer y cambiar los datos

    public int getLotId() { return lotId; }
    public void setLotId(int lotId) { this.lotId = lotId; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getDiscountRate() { return discountRate; }
    public void setDiscountRate(BigDecimal discountRate) { this.discountRate = discountRate; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public String getPromotionName() { return promotionName; }
    public void setPromotionName(String promotionName) { this.promotionName = promotionName; }

    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}
