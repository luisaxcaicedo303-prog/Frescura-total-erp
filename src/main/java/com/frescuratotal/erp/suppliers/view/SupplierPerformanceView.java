package com.frescuratotal.erp.suppliers.view;

import com.frescuratotal.erp.suppliers.model.SupplierPerformance;
import java.time.LocalDate;
import java.util.List;

/**
 * PROCESO: Muestra en pantalla la calificacion y el desempeno de los
 * proveedores.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPerformanceView {

    private static final int TABLE_WIDTH = 88;

    // Una linea por proveedor.
    public void showAllPerformance(List<SupplierPerformance> performances,
            LocalDate from, LocalDate to) {

        System.out.println("Periodo: " + describePeriod(from, to));
        System.out.println();

        if (performances == null || performances.isEmpty()) {
            System.out.println("No hay informacion de desempeno.");
            return;
        }

        System.out.println(String.format("%-4s %-26s %7s %6s %6s %6s %8s  %-12s",
                "ID", "PROVEEDOR", "ENTREG.", "APROB", "RECH.", "PEND.",
                "% APROB", "CALIFICACION"));
        System.out.println("-".repeat(TABLE_WIDTH));

        for (SupplierPerformance performance : performances) {
            if (performance != null) {
                System.out.println(String.format(
                        "%-4d %-26s %7d %6d %6d %6d %8s  %-12s",
                        performance.getSupplierId(),
                        cut(performance.getSupplierName(), 26),
                        performance.getTotalDeliveries(),
                        performance.getApprovedDeliveries(),
                        performance.getRejectedDeliveries(),
                        performance.getPendingDeliveries(),
                        percentage(performance),
                        performance.getRating()));
            }
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + performances.size() + " proveedor(es).");
        showLegend();
    }

    // Detalle completo de un proveedor.
    public void showPerformance(SupplierPerformance performance,
            LocalDate from, LocalDate to) {

        if (performance == null) {
            System.out.println("No se encontro informacion del proveedor.");
            return;
        }

        System.out.println("  Periodo:                  " + describePeriod(from, to));
        System.out.println("  Proveedor:                " + performance.getSupplierName());
        System.out.println("  Total de entregas:        " + performance.getTotalDeliveries());
        System.out.println("  Entregas aprobadas:       " + performance.getApprovedDeliveries());
        System.out.println("  Entregas rechazadas:      " + performance.getRejectedDeliveries());
        System.out.println("  Entregas sin inspeccion:  " + performance.getPendingDeliveries());
        System.out.println("  Porcentaje de aprobacion: " + percentage(performance));
        System.out.println("  Calificacion:             " + performance.getRating());
        System.out.println("  Entregas con problemas:   " + performance.getQualityProblems()
                + " (con rechazo o cuarentena)");
        System.out.println("  Total de incidentes:      " + performance.getTotalIncidents()
                + " (cuarentenas + mermas por rechazo)");
    }

    // Evolucion mes por mes de un proveedor.
    public void showMonthly(String supplierName,
            List<SupplierPerformance> months, LocalDate from, LocalDate to) {

        System.out.println("Proveedor: " + supplierName);
        System.out.println("Periodo: " + describePeriod(from, to));
        System.out.println();

        if (months == null || months.isEmpty()) {
            System.out.println("El proveedor no tiene entregas en el periodo.");
            return;
        }

        System.out.println(String.format("%-8s %7s %6s %6s %6s %8s  %-12s %s",
                "MES", "ENTREG.", "APROB", "RECH.", "PEND.",
                "% APROB", "CALIFICACION", "TENDENCIA"));
        System.out.println("-".repeat(TABLE_WIDTH));

        SupplierPerformance previous = null;

        for (SupplierPerformance month : months) {
            System.out.println(String.format("%-8s %7d %6d %6d %6d %8s  %-12s %s",
                    month.getPeriod(),
                    month.getTotalDeliveries(),
                    month.getApprovedDeliveries(),
                    month.getRejectedDeliveries(),
                    month.getPendingDeliveries(),
                    percentage(month),
                    month.getRating(),
                    trend(previous, month)));

            previous = month;
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + months.size() + " mes(es) con entregas.");
        System.out.println("TENDENCIA compara el % de aprobacion con el mes anterior.");
        showLegend();
    }

    // Explica como se calcula la calificacion.
    private void showLegend() {
        System.out.println("% APROB = aprobadas / (aprobadas + rechazadas). "
                + "N/A = aun sin inspecciones.");
        System.out.println("Cuenta el ultimo resultado de cada lote.");
        System.out.println("Excelente 90+ | Buena 75+ | Regular 50+ | Deficiente menos de 50.");
    }

    // Compara con el mes anterior. Si alguno no tiene inspecciones no se compara.
    private String trend(SupplierPerformance previous, SupplierPerformance current) {
        if (previous == null || !hasInspections(previous) || !hasInspections(current)) {
            return "-";
        }

        double difference = current.getApprovalPercentage()
                - previous.getApprovalPercentage();

        if (difference > 0.05) {
            return "Sube";
        }

        if (difference < -0.05) {
            return "Baja";
        }

        return "Igual";
    }

    private boolean hasInspections(SupplierPerformance performance) {
        return performance.getApprovedDeliveries()
                + performance.getRejectedDeliveries() > 0;
    }

    private String describePeriod(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return "todo el historial";
        }

        if (from != null && to != null) {
            return from + " a " + to;
        }

        return from != null ? "desde " + from : "hasta " + to;
    }

    // Sin inspecciones no hay porcentaje: se muestra N/A y no 0%.
    private String percentage(SupplierPerformance performance) {
        if (!hasInspections(performance)) {
            return "N/A";
        }

        return String.format("%.1f%%", performance.getApprovalPercentage());
    }

    private String cut(String text, int max) {
        if (text == null) {
            return "-";
        }
        return text.length() > max ? text.substring(0, max - 2) + ".." : text;
    }
}
