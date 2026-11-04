package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;

/**
 * PROCESO: Representa una promocion de la tabla promociones. Una promocion
 * puede aplicar a un estado de lote (por ejemplo Proximo a vencer), a una
 * categoria de producto, o a las dos cosas.
 *
 * @author LUISA CAICEDO
 */
public class Promotion {

    private final int id;                     // id_promocion
    private final String name;                // nombre de la promocion
    private final BigDecimal discountRate;    // 0.50 quiere decir 50 %
    private final Integer lotStatusId;        // aplica_estado_lote (puede ir vacio)
    private final Integer categoryId;         // aplica_categoria_producto (puede ir vacio)

    // promocion con todos sus datos
    public Promotion(int id, String name, BigDecimal discountRate,
            Integer lotStatusId, Integer categoryId) {
        this.id = id;
        this.name = name;
        this.discountRate = discountRate;
        this.lotStatusId = lotStatusId;
        this.categoryId = categoryId;
    }

    // dice si la promocion le sirve al lote: tienen que cumplirse todas
    // las condiciones que la promocion tenga. Si no tiene ninguna condicion
    // no se aplica, para no darle descuento a todo por error.
    public boolean appliesTo(SellableLot lot) {
        if (lot == null || (lotStatusId == null && categoryId == null)) {
            return false;
        }

        boolean statusMatches = lotStatusId == null
                || (lot.getStatus() != null && lot.getStatus().getId() == lotStatusId);

        boolean categoryMatches = categoryId == null
                || lot.getCategoryId() == categoryId;

        return statusMatches && categoryMatches;
    }

    // getters para leer los datos

    public int getId() { return id; }

    public String getName() { return name; }

    public BigDecimal getDiscountRate() { return discountRate; }

    public Integer getLotStatusId() { return lotStatusId; }

    public Integer getCategoryId() { return categoryId; }
}
