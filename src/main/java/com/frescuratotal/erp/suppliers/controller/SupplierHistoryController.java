package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.suppliers.model.SupplierDelivery;
import com.frescuratotal.erp.suppliers.model.SupplierPurchaseSummary;
import com.frescuratotal.erp.suppliers.service.SupplierHistoryService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * PROCESO: Maneja la consulta del historial de entregas y del resumen de
 * compras por proveedor.
 *
 * @author LUISA CAICEDO
 */
public class SupplierHistoryController {

    // Servicio encargado del historial de entregas.
    private final SupplierHistoryService historyService;

    // Crea el servicio que se utilizara en este controlador.
    public SupplierHistoryController() {
        this.historyService = new SupplierHistoryService();
    }

    // Consulta todas las entregas registradas.
    public List<SupplierDelivery> findAllDeliveries() throws SQLException {
        return historyService.findAllDeliveries();
    }

    // Consulta las entregas de un proveedor especifico.
    public List<SupplierDelivery> findDeliveriesBySupplier(int supplierId) throws SQLException {
        return historyService.findDeliveriesBySupplier(supplierId);
    }

    // Consulta entregas con filtros opcionales (vacio significa sin filtro).
    public List<SupplierDelivery> findDeliveries(Integer supplierId, Integer productId,
            LocalDate from, LocalDate to) throws SQLException {
        return historyService.findDeliveries(supplierId, productId, from, to);
    }

    // Consulta una entrega por el ID del lote.
    public SupplierDelivery findDeliveryByLotId(int lotId) throws SQLException {
        return historyService.findDeliveryByLotId(lotId);
    }

    // Resume las compras de todos los proveedores.
    public List<SupplierPurchaseSummary> findPurchaseSummaries(
            LocalDate from, LocalDate to) throws SQLException {
        return historyService.findPurchaseSummaries(from, to);
    }

    // Resume las compras de un proveedor.
    public SupplierPurchaseSummary findPurchaseSummary(int supplierId,
            LocalDate from, LocalDate to) throws SQLException {
        return historyService.findPurchaseSummary(supplierId, from, to);
    }
}
