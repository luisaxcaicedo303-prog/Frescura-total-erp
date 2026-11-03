
package com.frescuratotal.erp.suppliers.controller;

// Controla las operaciones del directorio de proveedores.  @author LUISA CAICEDO

import com.frescuratotal.erp.suppliers.model.Supplier;
import com.frescuratotal.erp.suppliers.service.SupplierService;
import java.sql.SQLException;
import java.util.List;

/**
 * PROCESO: Maneja el directorio de proveedores: registrar, buscar, editar
 * y activar o desactivar proveedores.
 *
 * @author LUISA CAICEDO
 */
public class SupplierController {

    // Servicio encargado de trabajar con los proveedores.
    private final SupplierService supplierService;

    // Crea el servicio que se utilizara en este controlador.
    public SupplierController() {
        this.supplierService = new SupplierService();
    }

    // Registra un nuevo proveedor.
    public int registerSupplier(Supplier supplier) throws SQLException {
        return supplierService.registerSupplier(supplier);
    }

    // Consulta todos los proveedores registrados.
    public List<Supplier> findAllSuppliers() throws SQLException {
        return supplierService.findAllSuppliers();
    }

    // Busca proveedores por nombre o NIT.
    public List<Supplier> searchSuppliers(String searchTerm) throws SQLException {
        return supplierService.searchSuppliers(searchTerm);
    }

    // Consulta la informacion de un proveedor por su ID.
    public Supplier findSupplierById(int supplierId) throws SQLException {
        return supplierService.findSupplierById(supplierId);
    }

    // Consulta un proveedor por su NIT.
    public Supplier findSupplierByNit(String nit) throws SQLException {
        return supplierService.findSupplierByNit(nit);
    }

    // Actualiza la informacion de un proveedor.
    public void updateSupplier(Supplier supplier) throws SQLException {
        supplierService.updateSupplier(supplier);
    }

    // Activa o desactiva un proveedor.
    public void updateSupplierStatus(int supplierId, boolean active) throws SQLException {
        supplierService.updateSupplierStatus(supplierId, active);
    }
}
