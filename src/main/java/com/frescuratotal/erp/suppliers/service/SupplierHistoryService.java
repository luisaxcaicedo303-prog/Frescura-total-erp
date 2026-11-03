package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierHistoryDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierProductDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import com.frescuratotal.erp.suppliers.model.SupplierDelivery;
import com.frescuratotal.erp.suppliers.model.SupplierPurchaseSummary;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * PROCESO: Maneja las reglas del historial de compras: revisa que las
 * fechas y los datos buscados existan antes de consultar.
 *
 * @author LUISA CAICEDO
 */
public class SupplierHistoryService {

    private final SupplierDAO supplierDAO;
    private final SupplierProductDAO supplierProductDAO;
    private final SupplierHistoryDAO supplierHistoryDAO;

    // Prepara lo que necesita para consultar la base de datos.
    public SupplierHistoryService() {
        this(new SupplierDAO(), new SupplierProductDAO(),
                new SupplierHistoryDAO());
    }

    // Recibe desde afuera lo que necesita (sirve para las pruebas).
    public SupplierHistoryService(SupplierDAO supplierDAO,
            SupplierProductDAO supplierProductDAO,
            SupplierHistoryDAO supplierHistoryDAO) {
        this.supplierDAO = supplierDAO;
        this.supplierProductDAO = supplierProductDAO;
        this.supplierHistoryDAO = supplierHistoryDAO;
    }

    // Consulta todas las entregas registradas.
    public List<SupplierDelivery> findAllDeliveries()
            throws SQLException {

        return supplierHistoryDAO.findAllDeliveries();
    }

    // Consulta las entregas realizadas por un proveedor.
    public List<SupplierDelivery> findDeliveriesBySupplier(int supplierId)
            throws SQLException {

        return findDeliveries(supplierId, null, null, null);
    }

    // Consulta entregas con filtros opcionales (vacio significa sin filtro).
    public List<SupplierDelivery> findDeliveries(Integer supplierId,
            Integer productId, LocalDate from, LocalDate to)
            throws SQLException {

        validateDateRange(from, to);

        if (supplierId != null) {
            checkSupplierExists(supplierId);
        }

        if (productId != null) {
            if (productId <= 0) {
                throw new IllegalArgumentException(
                        "El identificador del producto no es valido."
                );
            }

            if (supplierProductDAO.findProductName(productId) == null) {
                throw new IllegalStateException("El producto no existe.");
            }
        }

        return supplierHistoryDAO.findDeliveries(
                supplierId, productId, from, to);
    }

    // Consulta una entrega por el identificador del lote.
    public SupplierDelivery findDeliveryByLotId(int lotId)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del lote no es valido."
            );
        }

        return supplierHistoryDAO.findDeliveryByLotId(lotId);
    }

    // Resume las compras de todos los proveedores que tienen entregas.
    public List<SupplierPurchaseSummary> findPurchaseSummaries(
            LocalDate from, LocalDate to) throws SQLException {

        validateDateRange(from, to);

        return supplierHistoryDAO.findPurchaseSummaries(null, from, to);
    }

    // Resume las compras de un proveedor (en ceros si no tiene entregas).
    public SupplierPurchaseSummary findPurchaseSummary(int supplierId,
            LocalDate from, LocalDate to) throws SQLException {

        validateDateRange(from, to);
        checkSupplierExists(supplierId);

        List<SupplierPurchaseSummary> summaries =
                supplierHistoryDAO.findPurchaseSummaries(supplierId, from, to);

        return summaries.isEmpty() ? null : summaries.get(0);
    }

    // Revisa que la fecha inicial no sea despues de la final.
    static void validateDateRange(LocalDate from, LocalDate to) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser mayor que la final."
            );
        }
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
