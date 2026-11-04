package com.frescuratotal.erp.sales.model;

/**
 * PROCESO: Lista los estados de una venta (tabla estados_venta). Una venta
 * nueva queda Registrada y el modulo de logistica la mueve despues.
 *
 * @author LUISA CAICEDO
 */
public enum SaleStatus {

    REGISTERED(1),       // venta recien confirmada
    IN_PREPARATION(2),   // se esta alistando el pedido
    IN_TRANSIT(3),       // va en camino al cliente
    DELIVERED(4),        // ya se entrego
    CANCELLED(5);        // se cancelo

    private final int id;   // numero del estado en la base de datos

    SaleStatus(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }
}
