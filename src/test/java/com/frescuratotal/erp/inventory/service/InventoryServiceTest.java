package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.LotTraceabilityDAO;
import com.frescuratotal.erp.inventory.dao.ProductDAO;
import com.frescuratotal.erp.inventory.dao.QuarantineRecordDAO;
import com.frescuratotal.erp.inventory.dao.WarehouseLocationDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.Product;
import java.sql.SQLException;
import java.time.LocalDate;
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
 * PROCESO: Prueba la recepcion de mercancia: que se rechacen los datos
 * malos y que el lote entre con el estado correcto. No usa base de datos.
 *
 * @author LUISA CAICEDO
 */
class InventoryServiceTest {

    private LotDAO lotDAO;
    private ProductDAO productDAO;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        lotDAO = mock(LotDAO.class);
        productDAO = mock(ProductDAO.class);
        service = new InventoryService(lotDAO, productDAO,
                mock(QuarantineRecordDAO.class),
                mock(WarehouseLocationDAO.class),
                mock(LotTraceabilityDAO.class));
    }

    private Lot lotExpiringIn(int days) {
        Lot lot = new Lot();
        lot.setProductId(1);
        lot.setSupplierId(2);
        lot.setExpirationDate(LocalDate.now().plusDays(days));
        return lot;
    }

    private void productAndSupplierAreValid() throws SQLException {
        when(productDAO.findById(1)).thenReturn(new Product());
        when(productDAO.existsActiveSupplierProduct(2, 1)).thenReturn(true);
    }

    @Test
    void rejectsSupplierThatDoesNotSellTheProduct() throws SQLException {
        when(productDAO.findById(1)).thenReturn(new Product());
        when(productDAO.existsActiveSupplierProduct(2, 1)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.receiveLot(lotExpiringIn(30)));

        verify(lotDAO, never()).insert(any(Lot.class));
    }

    @Test
    void rejectsLotWithoutExpirationDate() throws SQLException {
        productAndSupplierAreValid();
        Lot lot = lotExpiringIn(30);
        lot.setExpirationDate(null);

        assertThrows(IllegalArgumentException.class,
                () -> service.receiveLot(lot));
    }

    @Test
    void lotWithPlentyOfTimeEntersAsAvailable() throws SQLException {
        productAndSupplierAreValid();
        Lot lot = lotExpiringIn(30);

        service.receiveLot(lot);

        assertEquals(LotStatus.AVAILABLE, lot.getStatus());
        verify(lotDAO).insert(lot);
    }

    @Test
    void lotExpiringInFiveDaysEntersAsNearExpiry() throws SQLException {
        productAndSupplierAreValid();
        Lot lot = lotExpiringIn(5);

        service.receiveLot(lot);

        assertEquals(LotStatus.NEAR_EXPIRY, lot.getStatus());
    }

    @Test
    void alreadyExpiredLotEntersAsExpired() throws SQLException {
        productAndSupplierAreValid();
        Lot lot = lotExpiringIn(-1);

        service.receiveLot(lot);

        assertEquals(LotStatus.EXPIRED, lot.getStatus());
    }
}
