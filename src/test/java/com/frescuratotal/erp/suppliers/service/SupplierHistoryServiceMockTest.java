package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierHistoryDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierProductDAO;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba las consultas del historial de entregas con datos
 * simulados (sin base de datos).
 *
 * @author LUISA CAICEDO
 */
class SupplierHistoryServiceMockTest {

    private SupplierDAO supplierDAO;
    private SupplierProductDAO productDAO;
    private SupplierHistoryDAO historyDAO;
    private SupplierHistoryService service;

    @BeforeEach
    void setUp() {
        supplierDAO = mock(SupplierDAO.class);
        productDAO = mock(SupplierProductDAO.class);
        historyDAO = mock(SupplierHistoryDAO.class);
        service = new SupplierHistoryService(supplierDAO, productDAO, historyDAO);
    }

    @Test
    void failsWhenSupplierDoesNotExist() throws SQLException {
        when(supplierDAO.findById(5)).thenReturn(null);

        assertThrows(IllegalStateException.class,
                () -> service.findDeliveries(5, null, null, null));
    }

    @Test
    void failsWhenProductDoesNotExist() throws SQLException {
        when(productDAO.findProductName(8)).thenReturn(null);

        assertThrows(IllegalStateException.class,
                () -> service.findDeliveries(null, 8, null, null));
    }

    @Test
    void returnsAllDeliveriesWithoutFilters() throws SQLException {
        when(historyDAO.findDeliveries(null, null, null, null))
                .thenReturn(List.of());

        assertEquals(0, service.findDeliveries(null, null, null, null).size());
    }

    @Test
    void rejectsInvalidLotId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findDeliveryByLotId(0));
    }
}
