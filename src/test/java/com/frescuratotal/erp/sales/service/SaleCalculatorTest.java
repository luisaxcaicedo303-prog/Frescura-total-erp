package com.frescuratotal.erp.sales.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.sales.model.Promotion;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SellableLot;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * PROCESO: Prueba las cuentas de descuentos, IVA y totales. Los numeros
 * esperados son los mismos de los datos de prueba de docs/database.sql
 * (detalle 56 de la venta 28).
 *
 * @author LUISA CAICEDO
 */
class SaleCalculatorTest {

    // promocion del 50 % para lotes proximos a vencer (como la de la base de datos)
    private static final Promotion NEAR_EXPIRY_50 = new Promotion(1,
            "Descuento por proximidad de vencimiento", new BigDecimal("0.50"),
            LotStatus.NEAR_EXPIRY.getId(), null);

    // otra promocion de 15 % para lacteos, para probar que no se sumen
    private static final Promotion OLD_DAIRY_15 = new Promotion(2,
            "Promocion de lacteos", new BigDecimal("0.15"), null, 3);

    // lo que se prueba
    private final SaleCalculator calculator = new SaleCalculator();

    // arma un lote con el estado, precio, IVA y categoria que se pidan
    private SellableLot lot(LotStatus status, String price, String taxRate, int category) {
        SellableLot lot = FefoAllocatorTest.lot(48, "2026-11-08", "100", status);
        lot.setSalePrice(new BigDecimal(price));
        lot.setTaxRate(new BigDecimal(taxRate));
        lot.setCategoryId(category);
        return lot;
    }

    // lote proximo a vencer: mitad de precio y despues el IVA
    @Test
    void nearExpiryLotGetsHalfPriceThenVat() {
        SellableLot lot = lot(LotStatus.NEAR_EXPIRY, "5600.00", "0.05", 3);
        Promotion promotion = calculator.bestPromotion(lot, List.of(NEAR_EXPIRY_50));

        SaleLine line = calculator.buildLine(lot, new BigDecimal("12"), promotion);

        assertEquals(new BigDecimal("67200.00"), line.getSubtotal());
        assertEquals(new BigDecimal("33600.00"), line.getDiscountAmount());
        assertEquals(new BigDecimal("1680.00"), line.getTaxAmount());
        assertEquals(new BigDecimal("35280.00"), line.getLineTotal());
        assertTrue(line.hasDiscount());
    }

    // lote disponible: sin descuento, solo IVA del 19 %
    @Test
    void availableLotHasNoNearExpiryDiscount() {
        SellableLot lot = lot(LotStatus.AVAILABLE, "3200.00", "0.19", 6);

        assertNull(calculator.bestPromotion(lot, List.of(NEAR_EXPIRY_50)));

        SaleLine line = calculator.buildLine(lot, new BigDecimal("69"), null);
        assertEquals(new BigDecimal("220800.00"), line.getSubtotal());
        assertEquals(new BigDecimal("41952.00"), line.getTaxAmount());
        assertEquals(new BigDecimal("262752.00"), line.getLineTotal());
        assertFalse(line.hasDiscount());
    }

    // si aplican dos promociones se usa solo la mejor, nunca las dos
    @Test
    void onlyTheBestPromotionIsAppliedNeverTwo() {
        SellableLot dairyNearExpiry = lot(LotStatus.NEAR_EXPIRY, "1000.00", "0.05", 3);

        Promotion best = calculator.bestPromotion(dairyNearExpiry,
                List.of(OLD_DAIRY_15, NEAR_EXPIRY_50));
        SaleLine line = calculator.buildLine(dairyNearExpiry, new BigDecimal("10"), best);

        assertEquals(new BigDecimal("0.50"), line.getDiscountRate());
        assertEquals(new BigDecimal("5000.00"), line.getDiscountAmount());
    }

    // una promocion sin condiciones no se aplica a nada
    @Test
    void promotionWithoutConditionsIsIgnored() {
        Promotion everything = new Promotion(9, "Sin condiciones", new BigDecimal("0.90"), null, null);
        assertFalse(everything.appliesTo(lot(LotStatus.AVAILABLE, "1000.00", "0.00", 1)));
    }

    // los totales suman bien todas las lineas
    @Test
    void summaryAddsTheLines() {
        SaleLine a = calculator.buildLine(lot(LotStatus.NEAR_EXPIRY, "5600.00", "0.05", 3),
                new BigDecimal("12"), NEAR_EXPIRY_50);
        SaleLine b = calculator.buildLine(lot(LotStatus.AVAILABLE, "3200.00", "0.19", 6),
                new BigDecimal("69"), null);

        SaleSummary summary = calculator.summarize(List.of(a, b));

        assertEquals(new BigDecimal("288000.00"), summary.subtotal());
        assertEquals(new BigDecimal("33600.00"), summary.discountTotal());
        assertEquals(new BigDecimal("43632.00"), summary.taxTotal());
        assertEquals(new BigDecimal("298032.00"), summary.total());
        assertEquals(summary.subtotal().subtract(summary.discountTotal()).add(summary.taxTotal()),
                summary.total());
    }

    // con cantidades con decimales redondea a centavos
    @Test
    void decimalQuantitiesAreRoundedToCents() {
        SellableLot lot = lot(LotStatus.AVAILABLE, "4199.99", "0.19", 6);
        SaleLine line = calculator.buildLine(lot, new BigDecimal("2.33"), null);

        assertEquals(new BigDecimal("9785.98"), line.getSubtotal());
        assertEquals(new BigDecimal("1859.34"), line.getTaxAmount());
        assertEquals(2, line.getLineTotal().scale());
    }
}
