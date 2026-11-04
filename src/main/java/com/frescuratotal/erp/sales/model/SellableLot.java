package com.frescuratotal.erp.sales.model;

import com.frescuratotal.erp.inventory.model.LotStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * PROCESO: Representa un lote que se puede ofrecer en una venta, junto con
 * los datos del producto que la venta necesita (nombre, unidad, categoria
 * y su IVA).
 *
 * @author LUISA CAICEDO
 */
public class SellableLot {

    private int lotId;                   // id_lote
    private String lotNumber;            // numero_lote, ej. LOT-2026-F7FD8B2D
    private int productId;               // id del producto
    private String productName;          // nombre del producto
    private String unit;                 // kg, litro o unidad
    private int categoryId;              // categoria del producto
    private BigDecimal taxRate;          // IVA de la categoria, ej. 0.19
    private LocalDate expirationDate;    // fecha de vencimiento
    private BigDecimal quantity;         // cantidad que queda en el lote
    private BigDecimal salePrice;        // precio de venta por unidad
    private LotStatus status;            // estado del lote

    // lote vacio para llenarlo despues
    public SellableLot() {
    }

    // se puede vender si esta Disponible o Proximo a vencer, tiene cantidad
    // y todavia no se ha pasado la fecha
    public boolean isSellableOn(LocalDate today) {
        boolean sellableStatus = status == LotStatus.AVAILABLE
                || status == LotStatus.NEAR_EXPIRY;

        return sellableStatus
                && quantity != null
                && quantity.signum() > 0
                && expirationDate != null
                && !expirationDate.isBefore(today);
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

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }

    public LocalDate getExpirationDate() { return expirationDate; }
    public void setExpirationDate(LocalDate expirationDate) { this.expirationDate = expirationDate; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }

    public LotStatus getStatus() { return status; }
    public void setStatus(LotStatus status) { this.status = status; }
}
