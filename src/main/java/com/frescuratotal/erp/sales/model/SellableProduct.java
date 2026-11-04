package com.frescuratotal.erp.sales.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * PROCESO: Resumen de un producto que tiene mercancia lista para vender:
 * cuanto hay en total, en cuantos lotes y cual es el vencimiento mas
 * cercano.
 *
 * @param productId       id del producto
 * @param name            nombre del producto
 * @param unit            unidad (kg, litro, unidad)
 * @param categoryName    categoria del producto
 * @param available       suma de lo que queda en sus lotes vendibles
 * @param lotCount        cuantos lotes vendibles tiene
 * @param nextExpiration  vencimiento del lote que se vende primero (FEFO)
 * @param nearExpiryLots  cuantos lotes estan proximos a vencer (con promocion)
 *
 * @author LUISA CAICEDO
 */
public record SellableProduct(
        int productId,
        String name,
        String unit,
        String categoryName,
        BigDecimal available,
        int lotCount,
        LocalDate nextExpiration,
        int nearExpiryLots) {
}
