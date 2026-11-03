package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierProductDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import com.frescuratotal.erp.suppliers.model.SupplierProduct;
import java.sql.SQLException;
import java.util.List;

/**
 * PROCESO: Maneja las reglas del catalogo de proveedores: no se agregan
 * productos a proveedores inactivos, no se repiten y no se deja un
 * producto sin proveedor activo.
 *
 * @author LUISA CAICEDO
 */
public class SupplierCatalogService {

    private final SupplierDAO supplierDAO;
    private final SupplierProductDAO supplierProductDAO;

    // Prepara lo que necesita para consultar la base de datos.
    public SupplierCatalogService() {
        this(new SupplierDAO(), new SupplierProductDAO());
    }

    // Recibe desde afuera lo que necesita (sirve para las pruebas).
    public SupplierCatalogService(SupplierDAO supplierDAO,
            SupplierProductDAO supplierProductDAO) {
        this.supplierDAO = supplierDAO;
        this.supplierProductDAO = supplierProductDAO;
    }

    // Consulta los productos asociados a un proveedor.
    public List<SupplierProduct> findProductsBySupplier(int supplierId)
            throws SQLException {

        validateSupplierId(supplierId);

        Supplier supplier = supplierDAO.findById(supplierId);

        if (supplier == null) {
            throw new IllegalStateException("El proveedor no existe.");
        }

        return supplierProductDAO.findProductsBySupplier(supplierId);
    }

    // Busca proveedores activos que ofrecen un producto.
    public List<SupplierProduct> findSuppliersByProduct(int productId)
            throws SQLException {

        validateProductId(productId);

        return supplierProductDAO.findSuppliersByProduct(productId);
    }

    // Busca proveedores activos por coincidencia parcial del producto.
    public List<SupplierProduct> searchSuppliersByProduct(String productName)
            throws SQLException {

        if (productName == null || productName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe ingresar el nombre del producto."
            );
        }

        return supplierProductDAO.searchByProductName(productName.trim());
    }

    // Consulta el nombre de un producto (vacio si no existe).
    public String findProductName(int productId) throws SQLException {
        validateProductId(productId);
        return supplierProductDAO.findProductName(productId);
    }

    // Asocia un producto con un proveedor.
    public boolean addProductToSupplier(int supplierId, int productId)
            throws SQLException {

        validateSupplierId(supplierId);
        validateProductId(productId);

        Supplier supplier = supplierDAO.findById(supplierId);

        if (supplier == null) {
            throw new IllegalStateException("El proveedor no existe.");
        }

        if (!supplier.isActive()) {
            throw new IllegalStateException(
                    "No se pueden asociar productos a un proveedor inactivo."
            );
        }

        if (supplierProductDAO.findProductName(productId) == null) {
            throw new IllegalStateException("El producto no existe.");
        }

        if (supplierProductDAO.productIsAssociated(supplierId, productId)) {
            throw new IllegalStateException(
                    "El producto ya esta asociado a este proveedor."
            );
        }

        return supplierProductDAO.addProductToSupplier(
                supplierId,
                productId
        );
    }

    // Revisa que se pueda retirar el producto. Si no se puede lanza error.
    public void checkCanRemove(int supplierId, int productId)
            throws SQLException {

        validateSupplierId(supplierId);
        validateProductId(productId);

        if (!supplierProductDAO.productIsAssociated(supplierId, productId)) {
            throw new IllegalStateException(
                    "El producto no esta asociado a este proveedor."
            );
        }

        // Debe quedar al menos un proveedor ACTIVO que pueda suministrar
        // el producto despues de retirar esta asociacion.
        int activeSuppliers = supplierProductDAO.countActiveSuppliersByProduct(productId);
        Supplier currentSupplier = supplierDAO.findById(supplierId);

        if (currentSupplier != null && currentSupplier.isActive()
                && activeSuppliers <= 1) {
            throw new IllegalStateException(
                    "No se puede retirar: el producto quedaria sin proveedores activos."
            );
        }
    }

    // Cuenta los lotes que el proveedor ya entrego de ese producto.
    public int countLotsReceived(int supplierId, int productId)
            throws SQLException {

        validateSupplierId(supplierId);
        validateProductId(productId);

        return supplierProductDAO.countLotsBySupplierAndProduct(
                supplierId,
                productId
        );
    }

    // Elimina la asociacion entre un producto y un proveedor.
    public boolean removeProductFromSupplier(int supplierId, int productId)
            throws SQLException {

        checkCanRemove(supplierId, productId);

        return supplierProductDAO.removeProductFromSupplier(
                supplierId,
                productId
        );
    }

    // Verifica el identificador del proveedor.
    private void validateSupplierId(int supplierId) {

        if (supplierId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del proveedor no es valido."
            );
        }
    }

    // Verifica el identificador del producto.
    private void validateProductId(int productId) {

        if (productId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del producto no es valido."
            );
        }
    }
}
