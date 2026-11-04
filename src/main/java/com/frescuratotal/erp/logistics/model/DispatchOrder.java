package com.frescuratotal.erp.logistics.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PROCESO: Un pedido que aparece en el panel de despachos: una venta En
 * Preparacion que todavia no tiene ruta.
 *
 * @param saleId        id de la venta
 * @param saleNumber    numero de la venta, ej. VEN-2026-0054
 * @param saleDate      fecha de la venta
 * @param customerName  cliente
 * @param address       direccion de entrega del cliente
 * @param total         total de la venta
 * @param lines         cuantas lineas (lotes) tiene la venta
 * @param load          suma de las cantidades (para compararla con la capacidad del vehiculo)
 *
 * @author LUISA CAICEDO
 */
public record DispatchOrder(
        int saleId,
        String saleNumber,
        LocalDateTime saleDate,
        String customerName,
        String address,
        BigDecimal total,
        int lines,
        BigDecimal load) {
}
