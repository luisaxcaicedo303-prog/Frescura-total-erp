package com.frescuratotal.erp.sales.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.sales.model.SellableLot;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * PROCESO: Prueba el FEFO (lo primero que vence es lo primero que sale).
 * No necesita base de datos.
 *
 * @author LUISA CAICEDO
 */
class FefoAllocatorTest {

    // dia fijo para que las pruebas siempre den lo mismo
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 3);

    // lo que se prueba
    private final FefoAllocator allocator = new FefoAllocator();

    // arma un lote de prueba (tambien lo usa SaleCalculatorTest)
    static SellableLot lot(int id, String expires, String quantity, LotStatus status) {
        SellableLot lot = new SellableLot();
        lot.setLotId(id);
        lot.setLotNumber("LOT-" + id);
        lot.setProductId(1);
        lot.setProductName("Manzana roja");
        lot.setUnit("kg");
        lot.setCategoryId(1);
        lot.setTaxRate(new BigDecimal("0.00"));
        lot.setExpirationDate(LocalDate.parse(expires));
        lot.setQuantity(new BigDecimal(quantity));
        lot.setSalePrice(new BigDecimal("4200.00"));
        lot.setStatus(status);
        return lot;
    }

    // usa primero el lote que vence antes, aunque venga de segundo en la lista
    @Test
    void takesTheLotThatExpiresFirst() {
        List<SellableLot> lots = List.of(
                lot(1, "2026-12-30", "50", LotStatus.AVAILABLE),
                lot(2, "2026-11-20", "50", LotStatus.AVAILABLE));

        var result = allocator.allocate(lots, new BigDecimal("10"), TODAY);

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).lot().getLotId());
    }

    // si el primer lote no alcanza, completa con los siguientes en orden de vencimiento
    @Test
    void usesSeveralLotsWhenTheFirstIsNotEnough() {
        List<SellableLot> lots = List.of(
                lot(3, "2026-12-30", "100", LotStatus.AVAILABLE),
                lot(1, "2026-11-05", "4", LotStatus.NEAR_EXPIRY),
                lot(2, "2026-11-20", "6.5", LotStatus.AVAILABLE));

        var result = allocator.allocate(lots, new BigDecimal("15"), TODAY);

        assertEquals(3, result.size());
        assertEquals(1, result.get(0).lot().getLotId());
        assertEquals(0, new BigDecimal("4").compareTo(result.get(0).quantity()));
        assertEquals(2, result.get(1).lot().getLotId());
        assertEquals(0, new BigDecimal("6.5").compareTo(result.get(1).quantity()));
        assertEquals(3, result.get(2).lot().getLotId());
        assertEquals(0, new BigDecimal("4.5").compareTo(result.get(2).quantity()));
    }

    // nunca usa lotes vencidos, en cuarentena ni rechazados
    @Test
    void neverSellsExpiredQuarantinedOrRejectedLots() {
        List<SellableLot> lots = List.of(
                lot(1, "2026-11-01", "100", LotStatus.AVAILABLE),     // la fecha ya paso
                lot(2, "2026-11-10", "100", LotStatus.EXPIRED),
                lot(3, "2026-11-10", "100", LotStatus.IN_QUARANTINE),
                lot(4, "2026-11-10", "100", LotStatus.REJECTED),
                lot(5, "2026-12-10", "8", LotStatus.AVAILABLE));

        var result = allocator.allocate(lots, new BigDecimal("8"), TODAY);

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).lot().getLotId());
    }

    // no deja vender mas de lo que hay
    @Test
    void rejectsMoreThanTheAvailableStock() {
        List<SellableLot> lots = List.of(lot(1, "2026-12-10", "8", LotStatus.AVAILABLE));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> allocator.allocate(lots, new BigDecimal("9"), TODAY));

        assertTrue(error.getMessage().contains("insuficiente"));
    }

    // no acepta cantidad cero ni negativa
    @Test
    void rejectsZeroOrNegativeQuantity() {
        List<SellableLot> lots = List.of(lot(1, "2026-12-10", "8", LotStatus.AVAILABLE));

        assertThrows(IllegalArgumentException.class,
                () -> allocator.allocate(lots, BigDecimal.ZERO, TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> allocator.allocate(lots, new BigDecimal("-1"), TODAY));
    }

    // si dos lotes vencen el mismo dia, usa primero el de id mas bajo
    @Test
    void sameExpirationUsesLowerLotIdFirst() {
        List<SellableLot> lots = List.of(
                lot(9, "2026-11-20", "5", LotStatus.AVAILABLE),
                lot(4, "2026-11-20", "5", LotStatus.AVAILABLE));

        var result = allocator.allocate(lots, new BigDecimal("3"), TODAY);

        assertEquals(4, result.get(0).lot().getLotId());
    }
}
