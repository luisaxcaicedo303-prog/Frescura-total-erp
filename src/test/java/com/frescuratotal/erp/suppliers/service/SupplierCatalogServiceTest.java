package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierProductDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba las reglas del catalogo de productos de cada proveedor
 * con datos simulados (sin base de datos).
 *
 * @author LUISA CAICEDO
 */
class SupplierCatalogServiceTest {

    private SupplierDAO supplierDAO;
    private SupplierProductDAO productDAO;
    private SupplierCatalogService service;

    @BeforeEach
    void setUp() {
        supplierDAO = mock(SupplierDAO.class);
        productDAO = mock(SupplierProductDAO.class);
        service = new SupplierCatalogService(supplierDAO, productDAO);
    }

    private Supplier supplier(int id, boolean active) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setActive(active);
        return supplier;
    }

    @Test
    void cannotAddProductToInactiveSupplier() throws SQLException {
        when(supplierDAO.findById(1)).thenReturn(supplier(1, false));

        assertThrows(IllegalStateException.class,
                () -> service.addProductToSupplier(1, 10));

        verify(productDAO, never()).addProductToSupplier(anyInt(), anyInt());
    }

    @Test
    void cannotAddSameProductTwice() throws SQLException {
        when(supplierDAO.findById(1)).thenReturn(supplier(1, true));
        when(productDAO.findProductName(10)).thenReturn("Tomate");
        when(productDAO.productIsAssociated(1, 10)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.addProductToSupplier(1, 10));
    }

    @Test
    void addsProductWhenAllRulesPass() throws SQLException {
        when(supplierDAO.findById(1)).thenReturn(supplier(1, true));
        when(productDAO.findProductName(10)).thenReturn("Tomate");
        when(productDAO.productIsAssociated(1, 10)).thenReturn(false);
        when(productDAO.addProductToSupplier(1, 10)).thenReturn(true);

        assertTrue(service.addProductToSupplier(1, 10));
    }

    @Test
    void cannotRemoveTheLastActiveSupplierOfAProduct() throws SQLException {
        when(productDAO.productIsAssociated(1, 10)).thenReturn(true);
        when(productDAO.countActiveSuppliersByProduct(10)).thenReturn(1);
        when(supplierDAO.findById(1)).thenReturn(supplier(1, true));

        assertThrows(IllegalStateException.class,
                () -> service.checkCanRemove(1, 10));
    }

    @Test
    void canRemoveWhenAnotherActiveSupplierExists() throws SQLException {
        when(productDAO.productIsAssociated(1, 10)).thenReturn(true);
        when(productDAO.countActiveSuppliersByProduct(10)).thenReturn(2);
        when(supplierDAO.findById(1)).thenReturn(supplier(1, true));

        assertDoesNotThrow(() -> service.checkCanRemove(1, 10));
    }

    @Test
    void canRemoveProductFromInactiveSupplier() throws SQLException {
        when(productDAO.productIsAssociated(1, 10)).thenReturn(true);
        when(productDAO.countActiveSuppliersByProduct(10)).thenReturn(1);
        when(supplierDAO.findById(1)).thenReturn(supplier(1, false));

        assertDoesNotThrow(() -> service.checkCanRemove(1, 10));
    }

    @Test
    void rejectsInvalidIds() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addProductToSupplier(0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> service.addProductToSupplier(1, -5));
    }
}
