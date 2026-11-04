package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * PROCESO: Un producto que el vendedor agrego al pedido y la cantidad que
 * pidio. Los lotes se escogen despues con FEFO; mientras se arma el pedido
 * no se aparta ni se descuenta nada del inventario.
 *
 * @author LUISA CAICEDO
 */
public class CartItem {

    private final int productId;       // producto pedido
    private final String productName;  // nombre para mostrar
    private final String unit;         // kg, litro o unidad
    private BigDecimal quantity;       // cantidad pedida

    // crea la linea del pedido revisando que el producto y la cantidad sirvan
    public CartItem(int productId, String productName, String unit, BigDecimal quantity) {
        if (productId <= 0) {
            throw new IllegalArgumentException("El producto no es valido.");
        }
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        this.productId = productId;
        this.productName = Objects.requireNonNull(productName);
        this.unit = unit;
        this.quantity = quantity;
    }

    // suma mas cantidad del mismo producto (el pedido guarda una linea por producto)
    public void addQuantity(BigDecimal extra) {
        if (extra == null || extra.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        quantity = quantity.add(extra);
    }

    // getters para leer los datos

    public int getProductId() { return productId; }

    public String getProductName() { return productName; }

    public String getUnit() { return unit; }

    public BigDecimal getQuantity() { return quantity; }
}
