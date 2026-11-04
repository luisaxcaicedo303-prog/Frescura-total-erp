package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.sales.model.SellableLot;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * PROCESO: Hace el FEFO (lo primero que vence es lo primero que sale).
 * Reparte la cantidad que pide el cliente entre los lotes del producto,
 * siempre empezando por el lote que vence primero. No usa la base de
 * datos, por eso se puede probar solito.
 *
 * @author LUISA CAICEDO
 */
public class FefoAllocator {

    /**
     * Un pedacito del pedido que sale de un lote.
     *
     * @param lot      lote que se usa
     * @param quantity cantidad que se saca de ese lote
     */
    public record Allocation(SellableLot lot, BigDecimal quantity) {
    }

    // orden FEFO: primero la fecha de vencimiento mas cercana;
    // si dos lotes vencen el mismo dia, va primero el de id mas bajo
    private static final Comparator<SellableLot> FEFO_ORDER =
            Comparator.comparing(SellableLot::getExpirationDate)
                    .thenComparingInt(SellableLot::getLotId);

    // reparte la cantidad pedida entre los lotes
    public List<Allocation> allocate(List<SellableLot> lots, BigDecimal requested,
            LocalDate today) {

        if (requested == null || requested.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad solicitada debe ser mayor que cero.");
        }

        // 1. se queda solo con los lotes que se pueden vender
        // 2. los ordena por fecha de vencimiento
        List<SellableLot> eligible = new ArrayList<>();
        for (SellableLot lot : lots) {
            if (lot.isSellableOn(today)) {
                eligible.add(lot);
            }
        }
        eligible.sort(FEFO_ORDER);

        // suma todo lo que hay disponible
        BigDecimal available = eligible.stream()
                .map(SellableLot::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // si no alcanza, avisa cuanto hay
        if (available.compareTo(requested) < 0) {
            throw new IllegalStateException("Inventario insuficiente. Solicitado: "
                    + requested.stripTrailingZeros().toPlainString()
                    + ", disponible para la venta: "
                    + available.stripTrailingZeros().toPlainString() + ".");
        }

        // 3. va sacando de cada lote hasta completar lo pedido
        List<Allocation> allocations = new ArrayList<>();
        BigDecimal pending = requested;

        for (SellableLot lot : eligible) {
            if (pending.signum() == 0) {
                break;
            }
            BigDecimal taken = lot.getQuantity().min(pending);
            allocations.add(new Allocation(lot, taken));
            pending = pending.subtract(taken);
        }

        return allocations;
    }
}
