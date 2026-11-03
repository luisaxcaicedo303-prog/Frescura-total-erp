package com.frescuratotal.erp.inventory.test;

import com.frescuratotal.erp.inventory.dao.LotTraceabilityDAO;
import com.frescuratotal.erp.inventory.model.LotSale;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * PROCESO: Prueba contra la base de datos real las consultas de
 * trazabilidad de un lote.
 *
 * @author LUISA CAICEDO
 */
public class LotTraceabilityDAOTest {

    private LotTraceabilityDAO traceabilityDAO;

    @BeforeEach
    void setUp() {
        // sin MySQL o sin datos cargados, la prueba se omite en vez de fallar
        assumeTrue(DatabaseAvailability.isAvailable(),
                DatabaseAvailability.skipMessage());
        traceabilityDAO = new LotTraceabilityDAO();
    }

    @Test
    void testFindSupplierByLot() throws SQLException {

        String supplier = traceabilityDAO.findSupplierByLot(1);

        assertNotNull(supplier,
                "El lote 1 debe tener un proveedor asociado.");

        assertEquals("Fruver Antioquia Ltda.", supplier);
    }

    @Test
    void testFindSalesByLot() throws SQLException {

        List<LotSale> sales = traceabilityDAO.findSalesByLot(1);

        assertNotNull(sales, "La lista de ventas no debe ser null.");

        for (LotSale sale : sales) {
            assertNotNull(sale.getCustomerName());
            assertFalse(sale.getCustomerName().isBlank());
        }
    }

    @Test
    void testFindSalesByLotRejectsInvalidId() {

        assertThrows(IllegalArgumentException.class,
                () -> traceabilityDAO.findSalesByLot(0));
    }
}
