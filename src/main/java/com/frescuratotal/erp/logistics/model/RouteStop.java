package com.frescuratotal.erp.logistics.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PROCESO: Un pedido dentro de una ruta (tabla ventas_ruta): a quien se
 * entrega, en que orden, a que direccion y si ya se entrego.
 *
 * @param id             id de la parada
 * @param routeId        ruta a la que pertenece
 * @param saleId         id de la venta
 * @param saleNumber     numero de la venta
 * @param customerName   cliente
 * @param deliveryOrder  orden de entrega dentro de la ruta (1, 2, 3...)
 * @param address        direccion de destino
 * @param total          total de la venta
 * @param saleStatus     estado de la venta
 * @param deliveredAt    cuando se entrego (vacio si falta)
 * @param receivedBy     quien recibio (vacio si falta)
 * @param notes          observaciones de la entrega
 *
 * @author LUISA CAICEDO
 */
public record RouteStop(
        int id,
        int routeId,
        int saleId,
        String saleNumber,
        String customerName,
        int deliveryOrder,
        String address,
        BigDecimal total,
        String saleStatus,
        LocalDateTime deliveredAt,
        String receivedBy,
        String notes) {

    // true si este pedido ya se entrego
    public boolean isDelivered() {
        return deliveredAt != null;
    }
}
