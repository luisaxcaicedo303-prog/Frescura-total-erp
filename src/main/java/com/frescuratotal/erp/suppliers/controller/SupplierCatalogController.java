package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.suppliers.model.SupplierProduct;
import com.frescuratotal.erp.suppliers.service.SupplierCatalogService;
import java.sql.SQLException;
import java.util.List;

/**
 * PROCESO: Maneja el catalogo de productos de un proveedor: ver, agregar o
 * quitar los productos que puede suministrar.
 *
 * @author LUISA CAICEDO
 */
public class SupplierCatalogController {

    // Servicio encargado del catalogo de proveedores.
    private final SupplierCatalogService catalogService;

    // Crea el servicio que se utilizara en este controlador.
    public SupplierCatalogController() {
        this.catalogService = new SupplierCatalogService();
    }

    // Consulta los productos asociados a un proveedor.
    public List<SupplierProduct> findProductsBySupplier(int supplierId) throws SQLException {
        return catalogService.findProductsBySupplier(supplierId);
    }

    // Consulta los proveedores que ofrecen un producto.
    public List<SupplierProduct> findSuppliersByProduct(int productId) throws SQLException {
        return catalogService.findSuppliersByProduct(productId);
    }

    // Busca proveedores por el nombre de un producto.
    public List<SupplierProduct> searchSuppliersByProduct(String productName) throws SQLException {
        return catalogService.searchSuppliersByProduct(productName);
    }

    // Consulta el nombre de un producto (vacio si no existe).
    public String findProductName(int productId) throws SQLException {
        return catalogService.findProductName(productId);
    }

    // Asocia un producto con un proveedor.
    public void addProductToSupplier(int supplierId, int productId) throws SQLException {
        catalogService.addProductToSupplier(supplierId, productId);
    }

    // Revisa si se puede retirar el producto (lanza error si no se puede).
    public void checkCanRemove(int supplierId, int productId) throws SQLException {
        catalogService.checkCanRemove(supplierId, productId);
    }

    // Cuenta los lotes que el proveedor ya entrego de ese producto.
    public int countLotsReceived(int supplierId, int productId) throws SQLException {
        return catalogService.countLotsReceived(supplierId, productId);
    }

    // Elimina la asociacion entre un producto y un proveedor.
    public void removeProductFromSupplier(int supplierId, int productId) throws SQLException {
        catalogService.removeProductFromSupplier(supplierId, productId);
    }
}
