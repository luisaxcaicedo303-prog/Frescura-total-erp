package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba el registro y el cambio de estado de proveedores con
 * datos simulados (sin base de datos).
 *
 * @author LUISA CAICEDO
 */
class SupplierServiceMockTest {

    private SupplierDAO supplierDAO;
    private SupplierService service;

    @BeforeEach
    void setUp() {
        supplierDAO = mock(SupplierDAO.class);
        service = new SupplierService(supplierDAO);
    }

    private Supplier validSupplier() {
        Supplier supplier = new Supplier();
        supplier.setName("Frutas del Campo SAS");
        supplier.setNit("900123456-7");
        supplier.setEmail("contacto@frutascampo.com");
        supplier.setPhone("300 123 4567");
        supplier.setActive(true);
        return supplier;
    }

    @Test
    void registersSupplierWithNewNit() throws SQLException {
        when(supplierDAO.nitExists("900123456-7")).thenReturn(false);
        when(supplierDAO.create(any(Supplier.class))).thenReturn(7);

        assertEquals(7, service.registerSupplier(validSupplier()));
    }

    @Test
    void rejectsDuplicatedNit() throws SQLException {
        when(supplierDAO.nitExists("900123456-7")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.registerSupplier(validSupplier()));

        verify(supplierDAO, never()).create(any(Supplier.class));
    }

    @Test
    void cannotChangeStatusOfMissingSupplier() throws SQLException {
        when(supplierDAO.findById(99)).thenReturn(null);

        assertThrows(IllegalStateException.class,
                () -> service.updateSupplierStatus(99, false));
    }

    @Test
    void rejectsInvalidSupplierId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.updateSupplierStatus(0, true));
    }
}
