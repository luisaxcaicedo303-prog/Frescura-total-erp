package com.frescuratotal.erp.suppliers.view;

import com.frescuratotal.erp.suppliers.model.SupplierDelivery;
import com.frescuratotal.erp.suppliers.model.SupplierPurchaseSummary;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * PROCESO: Muestra en pantalla el historial de entregas y el resumen de
 * compras.
 *
 * @author LUISA CAICEDO
 */
public class SupplierHistoryView {

    private static final int TABLE_WIDTH = 105;

    // Maximo de entregas que se imprimen. Las mas recientes van primero
    private static final int MAX_ROWS = 100;

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Una linea por entrega recibida.
    public void showDeliveries(List<SupplierDelivery> deliveries) {
        if (deliveries == null || deliveries.isEmpty()) {
            System.out.println("No se encontraron entregas.");
            return;
        }

        System.out.println(String.format("%-14s %-20s %-20s %9s %-16s %10s %-14s",
                "LOTE", "PROVEEDOR", "PRODUCTO", "CANTIDAD",
                "RECEPCION", "PRECIO UND", "CALIDAD"));
        System.out.println("-".repeat(TABLE_WIDTH));

        int shown = Math.min(deliveries.size(), MAX_ROWS);
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < deliveries.size(); i++) {
            SupplierDelivery delivery = deliveries.get(i);

            // El total cuenta todas las entregas aunque no se impriman todas
            total = total.add(delivery.getTotalValue());

            if (i < shown) {
                System.out.println(String.format(
                        "%-14s %-20s %-20s %9s %-16s %10s %-14s",
                        cut(delivery.getLotNumber(), 14),
                        cut(delivery.getSupplierName(), 20),
                        cut(delivery.getProductName(), 20),
                        formatQuantity(delivery.getInitialQuantity()),
                        delivery.getReceptionDate() == null
                                ? "-" : delivery.getReceptionDate().format(DATE_TIME_FORMAT),
                        formatPrice(delivery.getPurchasePrice()),
                        formatQuality(delivery.getQualityResult())));
            }
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + deliveries.size() + " entrega(s). "
                + "Valor comprado: " + formatPrice(total));

        if (deliveries.size() > shown) {
            System.out.println("Se muestran las " + shown + " mas recientes. "
                    + "Use los filtros por proveedor, producto o fechas para ver el resto.");
        }
    }

    // Una linea por proveedor con lo que se le ha comprado.
    public void showPurchaseSummaries(List<SupplierPurchaseSummary> summaries) {
        if (summaries == null || summaries.isEmpty()) {
            System.out.println("No hay compras en el periodo.");
            return;
        }

        System.out.println(String.format("%-4s %-28s %9s %9s %16s %-10s",
                "ID", "PROVEEDOR", "ENTREGAS", "PRODUCTOS",
                "VALOR COMPRADO", "ULTIMA"));
        System.out.println("-".repeat(80));

        BigDecimal total = BigDecimal.ZERO;
        int deliveries = 0;

        for (SupplierPurchaseSummary summary : summaries) {
            total = total.add(summary.getTotalSpent());
            deliveries += summary.getTotalDeliveries();

            System.out.println(String.format("%-4d %-28s %9d %9d %16s %-10s",
                    summary.getSupplierId(),
                    cut(summary.getSupplierName(), 28),
                    summary.getTotalDeliveries(),
                    summary.getDistinctProducts(),
                    formatPrice(summary.getTotalSpent()),
                    summary.getLastDelivery() == null
                            ? "-" : summary.getLastDelivery().format(DATE_FORMAT)));
        }

        System.out.println("-".repeat(80));
        System.out.println("Total: " + summaries.size() + " proveedor(es). "
                + deliveries + " entrega(s). Valor comprado: " + formatPrice(total));
    }

    // Resumen de compras de un proveedor.
    public void showPurchaseSummary(SupplierPurchaseSummary summary) {
        if (summary == null || summary.getTotalDeliveries() == 0) {
            System.out.println("  Este proveedor aun no tiene entregas.");
            return;
        }

        System.out.println("  Entregas recibidas:  " + summary.getTotalDeliveries());
        System.out.println("  Productos distintos: " + summary.getDistinctProducts());
        System.out.println("  Valor comprado:      " + formatPrice(summary.getTotalSpent()));
        System.out.println("  Primera entrega:     "
                + summary.getFirstDelivery().format(DATE_FORMAT));
        System.out.println("  Ultima entrega:      "
                + summary.getLastDelivery().format(DATE_FORMAT));
    }

    // La cantidad puede tener decimales (por ejemplo, 25.5 kg).
    private String formatQuantity(BigDecimal quantity) {
        return quantity == null
                ? "-" : quantity.stripTrailingZeros().toPlainString();
    }

    private String formatPrice(BigDecimal price) {
        return price == null ? "-" : "$" + price.stripTrailingZeros().toPlainString();
    }

    // Si el lote no tiene inspeccion se muestra "Sin inspeccion".
    private String formatQuality(String result) {
        return result == null ? "Sin inspeccion" : result;
    }

    private String cut(String text, int max) {
        if (text == null) {
            return "-";
        }
        return text.length() > max ? text.substring(0, max - 2) + ".." : text;
    }
}
