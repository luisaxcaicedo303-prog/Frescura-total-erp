package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.suppliers.model.SupplierPerformance;
import com.frescuratotal.erp.suppliers.service.SupplierPerformanceService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * PROCESO: Maneja la consulta del desempeno de los proveedores segun la
 * calidad de lo que entregan.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPerformanceController {

    // Servicio encargado de consultar el desempeno.
    private final SupplierPerformanceService performanceService;

    // Crea el servicio que se utilizara en este controlador.
    public SupplierPerformanceController() {
        this.performanceService = new SupplierPerformanceService();
    }

    // Consulta el desempeno de todos los proveedores en un periodo.
    public List<SupplierPerformance> findAllPerformance(
            LocalDate from, LocalDate to) throws SQLException {
        return performanceService.findAllPerformance(from, to);
    }

    // Consulta el desempeno de un proveedor especifico en un periodo.
    public SupplierPerformance findPerformanceBySupplier(
            int supplierId, LocalDate from, LocalDate to) throws SQLException {
        return performanceService.findPerformanceBySupplier(supplierId, from, to);
    }

    // Consulta el desempeno de un proveedor mes por mes.
    public List<SupplierPerformance> findMonthlyPerformance(
            int supplierId, LocalDate from, LocalDate to) throws SQLException {
        return performanceService.findMonthlyPerformance(supplierId, from, to);
    }
}
