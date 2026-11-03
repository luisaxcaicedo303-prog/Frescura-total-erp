package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierPerformanceDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import com.frescuratotal.erp.suppliers.model.SupplierPerformance;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * PROCESO: Califica a los proveedores segun su porcentaje de entregas
 * aprobadas: Excelente (90 o mas), Buena (75 o mas), Regular (50 o mas) y
 * Deficiente.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPerformanceService {

    // Calificaciones posibles
    public static final String EXCELLENT = "Excelente";
    public static final String GOOD = "Buena";
    public static final String REGULAR = "Regular";
    public static final String POOR = "Deficiente";
    public static final String NOT_RATED = "Sin evaluar";

    private final SupplierDAO supplierDAO;
    private final SupplierPerformanceDAO supplierPerformanceDAO;

    // Prepara lo que necesita para consultar la base de datos.
    public SupplierPerformanceService() {
        this(new SupplierDAO(), new SupplierPerformanceDAO());
    }

    // Recibe desde afuera lo que necesita (sirve para las pruebas).
    public SupplierPerformanceService(SupplierDAO supplierDAO,
            SupplierPerformanceDAO supplierPerformanceDAO) {
        this.supplierDAO = supplierDAO;
        this.supplierPerformanceDAO = supplierPerformanceDAO;
    }

    // Consulta el desempeno de todos los proveedores en un periodo.
    // Va ordenado del mejor al peor y los que no tienen inspecciones al final.
    public List<SupplierPerformance> findAllPerformance(
            LocalDate from, LocalDate to) throws SQLException {

        SupplierHistoryService.validateDateRange(from, to);

        List<SupplierPerformance> performances =
                new ArrayList<>(supplierPerformanceDAO.findAllPerformance(from, to));

        for (SupplierPerformance performance : performances) {
            complete(performance);
        }

        // Los que no tienen inspecciones se mueven al final
        List<SupplierPerformance> ordered = new ArrayList<>();
        List<SupplierPerformance> notRated = new ArrayList<>();

        for (SupplierPerformance performance : performances) {
            if (inspected(performance) == 0) {
                notRated.add(performance);
            } else {
                ordered.add(performance);
            }
        }

        ordered.sort(
                Comparator.comparingDouble(
                        SupplierPerformance::getApprovalPercentage).reversed()
                        .thenComparing(Comparator.comparingInt(
                                SupplierPerformanceService::inspected).reversed())
                        .thenComparing(SupplierPerformance::getSupplierName,
                                String.CASE_INSENSITIVE_ORDER));

        ordered.addAll(notRated);

        return ordered;
    }

    // Consulta el desempeno de un proveedor en un periodo.
    public SupplierPerformance findPerformanceBySupplier(
            int supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        SupplierHistoryService.validateDateRange(from, to);
        checkSupplierExists(supplierId);

        SupplierPerformance performance =
                supplierPerformanceDAO.findPerformanceBySupplier(
                        supplierId, from, to);

        if (performance != null) {
            complete(performance);
        }

        return performance;
    }

    // Consulta el desempeno de un proveedor mes por mes.
    public List<SupplierPerformance> findMonthlyPerformance(
            int supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        SupplierHistoryService.validateDateRange(from, to);
        checkSupplierExists(supplierId);

        List<SupplierPerformance> months =
                supplierPerformanceDAO.findMonthlyPerformance(
                        supplierId, from, to);

        for (SupplierPerformance month : months) {
            complete(month);
        }

        return months;
    }

    // Porcentaje de aprobadas sobre las entregas inspeccionadas.
    // Si no hay inspecciones devuelve 0 (la vista muestra N/A).
    public static double approvalPercentage(int approved, int rejected) {
        int inspected = approved + rejected;

        if (inspected <= 0) {
            return 0;
        }

        return (approved * 100.0) / inspected;
    }

    // Califica al proveedor segun su porcentaje de aprobacion.
    public static String rating(int approved, int rejected) {
        if (approved + rejected <= 0) {
            return NOT_RATED;
        }

        double percentage = approvalPercentage(approved, rejected);

        if (percentage >= 90) {
            return EXCELLENT;
        }

        if (percentage >= 75) {
            return GOOD;
        }

        if (percentage >= 50) {
            return REGULAR;
        }

        return POOR;
    }

    // Entregas que ya tienen resultado de inspeccion.
    private static int inspected(SupplierPerformance performance) {
        return performance.getApprovedDeliveries()
                + performance.getRejectedDeliveries();
    }

    // Calcula el porcentaje y la calificacion de un resultado.
    private void complete(SupplierPerformance performance) {
        performance.setApprovalPercentage(approvalPercentage(
                performance.getApprovedDeliveries(),
                performance.getRejectedDeliveries()));

        performance.setRating(rating(
                performance.getApprovedDeliveries(),
                performance.getRejectedDeliveries()));
    }

    // Revisa que el proveedor exista.
    private void checkSupplierExists(int supplierId) throws SQLException {

        if (supplierId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del proveedor no es valido."
            );
        }

        Supplier supplier = supplierDAO.findById(supplierId);

        if (supplier == null) {
            throw new IllegalStateException(
                    "El proveedor no existe."
            );
        }
    }
}
