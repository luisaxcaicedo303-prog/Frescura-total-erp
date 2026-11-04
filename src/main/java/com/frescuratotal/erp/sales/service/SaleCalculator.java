package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.sales.model.Promotion;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SellableLot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * PROCESO: Hace las cuentas de la venta con BigDecimal (para no perder
 * centavos):
 * subtotal = cantidad x precio; descuento = subtotal x porcentaje de la promocion;
 * IVA = (subtotal - descuento) x IVA de la categoria; total = subtotal - descuento + IVA.
 * A cada linea se le aplica UNA sola promocion (la mas alta), asi el
 * descuento nunca se cobra dos veces.
 *
 * @author LUISA CAICEDO
 */
public class SaleCalculator {

    // la plata se maneja con 2 decimales
    private static final int MONEY_SCALE = 2;

    // redondeo normal: 0.5 o mas sube
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    // detalles_venta.subtotal es DECIMAL(10,2): este es el valor mas grande que acepta
    private static final BigDecimal MAX_LINE_AMOUNT = new BigDecimal("99999999.99");

    // busca la mejor promocion para el lote; si ninguna aplica devuelve null
    public Promotion bestPromotion(SellableLot lot, List<Promotion> promotions) {
        Promotion best = null;
        for (Promotion promotion : promotions) {
            if (promotion.appliesTo(lot)
                    && (best == null
                        || promotion.getDiscountRate().compareTo(best.getDiscountRate()) > 0)) {
                best = promotion;
            }
        }
        return best;
    }

    // arma la linea de la venta para la cantidad que sale de un lote
    public SaleLine buildLine(SellableLot lot, BigDecimal quantity, Promotion promotion) {

        // si no hay promocion el descuento es 0; si la categoria no tiene IVA tambien es 0
        BigDecimal discountRate = promotion == null
                ? BigDecimal.ZERO.setScale(MONEY_SCALE)
                : promotion.getDiscountRate();
        BigDecimal taxRate = lot.getTaxRate() == null
                ? BigDecimal.ZERO.setScale(MONEY_SCALE)
                : lot.getTaxRate();

        // cantidad x precio
        BigDecimal subtotal = money(lot.getSalePrice().multiply(quantity));
        if (subtotal.compareTo(MAX_LINE_AMOUNT) > 0) {
            throw new IllegalArgumentException("El valor de la linea del producto "
                    + lot.getProductName() + " supera el maximo permitido.");
        }

        // primero el descuento, luego el IVA sobre lo que queda
        BigDecimal discount = money(subtotal.multiply(discountRate));
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = money(taxable.multiply(taxRate));

        SaleLine line = new SaleLine();
        line.setLotId(lot.getLotId());
        line.setLotNumber(lot.getLotNumber());
        line.setProductId(lot.getProductId());
        line.setProductName(lot.getProductName());
        line.setUnit(lot.getUnit());
        line.setQuantity(quantity);
        line.setUnitPrice(lot.getSalePrice());
        line.setDiscountRate(discountRate);
        line.setDiscountAmount(discount);
        line.setPromotionName(promotion == null ? null : promotion.getName());
        line.setTaxRate(taxRate);
        line.setTaxAmount(tax);
        line.setSubtotal(subtotal);
        line.setLineTotal(taxable.add(tax));
        return line;
    }

    // suma todas las lineas para sacar los totales de la venta
    public SaleSummary summarize(List<SaleLine> lines) {

        BigDecimal subtotal = BigDecimal.ZERO.setScale(MONEY_SCALE);
        BigDecimal discount = BigDecimal.ZERO.setScale(MONEY_SCALE);
        BigDecimal tax = BigDecimal.ZERO.setScale(MONEY_SCALE);
        BigDecimal total = BigDecimal.ZERO.setScale(MONEY_SCALE);

        for (SaleLine line : lines) {
            subtotal = subtotal.add(line.getSubtotal());
            discount = discount.add(line.getDiscountAmount());
            tax = tax.add(line.getTaxAmount());
            total = total.add(line.getLineTotal());
        }

        return new SaleSummary(lines, subtotal, discount, tax, total);
    }

    // deja el valor con 2 decimales
    private BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, ROUNDING);
    }
}
