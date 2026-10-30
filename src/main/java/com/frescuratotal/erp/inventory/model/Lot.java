
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java 
 */
package com.frescuratotal.erp.inventory.model;
/**
 *
 * @author LUISA CAICEDO
 */

/*
* Para dinero y cantidades decimales es preferible utilizar 
* BigDecimal en lugar de double, porque evita ciertos problemas de precisión
*/
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;


public class Lot {

    private int id;                        // id_lote
    private String lotNumber;              // numero_lote (identificador único del lote)
    private int productId;                 // id_producto
    private int supplierId;                // id_proveedor
    private LocalDateTime entryDate;       // fecha_ingreso
    private LocalDate expirationDate;      // fecha_vencimiento
    private BigDecimal initialQuantity;    // cantidad_inicial (lo que llegó)
    private BigDecimal quantity;           // cantidad (lo que queda; baja con cada venta)
    private BigDecimal purchasePrice;      // precio_compra
    private BigDecimal salePrice;          // precio_venta
    private String aisle;                  // pasillo
    private String shelf;                  // estante
    private LotStatus status;              // id_estado

    
    // Constructor vacío: crea un lote en blanco sin datos.
    // Después se le van poniendo los datos uno por uno,
    // por ejemplo cuando se leen desde la base de datos.
    public Lot() {
    }

    // Cuántos días faltan para que venza el lote (negativo si ya venció)
    public long daysUntilExpiration() {

        // Comprueba que exista una fecha de vencimiento
        if (expirationDate == null) {
            throw new IllegalStateException(
                    "Expiration date has not been set");
        }

        return ChronoUnit.DAYS.between(LocalDate.now(), expirationDate);
    }

    // Un lote esta vencido si su fecha de vencimiento ya pasó
    public boolean isExpired() {
        return daysUntilExpiration() < 0;
    }

    // Próximo a vencer: quedan 7 días o menos 
    public boolean isNearExpiry() {
        long days = daysUntilExpiration();
        return days >= 0 && days <= 7;
    }

    
    
    // Se puede vender si tiene existencias, no está vencido
    // y su estado es Disponible o Próximo a Vencer.
    public boolean isSellable() {

        if (status == null || quantity == null || expirationDate == null) {
            return false;
        }

        boolean sellableStatus = status == LotStatus.AVAILABLE
                || status == LotStatus.NEAR_EXPIRY;

        return sellableStatus
                && quantity.compareTo(BigDecimal.ZERO) > 0
                && !isExpired();
    }

    
    
    
    /* ----- GETTERS Y SETTERS -----
    *
    * LocalDateTime para registrar fecha y hora de ingreso.
    * LocalDate para la fecha de vencimiento.
    */
    
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }

    public LocalDateTime getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDateTime entryDate) { this.entryDate = entryDate; }

    public LocalDate getExpirationDate() { return expirationDate; }
    public void setExpirationDate(LocalDate expirationDate) { this.expirationDate = expirationDate; }

    public BigDecimal getInitialQuantity() { return initialQuantity; }
    public void setInitialQuantity(BigDecimal initialQuantity) { this.initialQuantity = initialQuantity; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }

    public String getAisle() { return aisle; }
    public void setAisle(String aisle) { this.aisle = aisle; }

    public String getShelf() { return shelf; }
    public void setShelf(String shelf) { this.shelf = shelf; }

    public LotStatus getStatus() { return status; }
    public void setStatus(LotStatus status) { this.status = status; }

    @Override
    public String toString() {
        return "Lot{number=" + lotNumber + ", quantity=" + quantity
                + ", expires=" + expirationDate + ", status=" + status + "}";
    }
}
