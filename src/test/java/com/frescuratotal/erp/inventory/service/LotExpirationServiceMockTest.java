package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba la revision diaria completa con datos simulados: solo
 * debe tocar los lotes cuyo estado realmente cambia.
 *
 * @author LUISA CAICEDO
 */
class LotExpirationServiceMockTest {

    private Lot lot(int id, int daysToExpire, LotStatus status) {
        Lot lot = new Lot();
        lot.setId(id);
        lot.setExpirationDate(LocalDate.now().plusDays(daysToExpire));
        lot.setStatus(status);
        return lot;
    }

    @Test
    void updatesOnlyLotsWhoseStatusChanges() throws SQLException {
        LotDAO lotDAO = mock(LotDAO.class);

        Lot toNearExpiry = lot(1, 3, LotStatus.AVAILABLE);
        Lot toExpired = lot(2, -2, LotStatus.NEAR_EXPIRY);
        Lot unchanged = lot(3, 40, LotStatus.AVAILABLE);
        Lot quarantined = lot(4, -5, LotStatus.IN_QUARANTINE);

        when(lotDAO.findAll()).thenReturn(
                List.of(toNearExpiry, toExpired, unchanged, quarantined));
        when(lotDAO.updateStatusIfEligible(anyInt(), any(LotStatus.class)))
                .thenReturn(true);

        List<Lot> changed = new LotExpirationService(lotDAO).updateStatuses();

        assertEquals(2, changed.size());
        verify(lotDAO).updateStatusIfEligible(1, LotStatus.NEAR_EXPIRY);
        verify(lotDAO).updateStatusIfEligible(2, LotStatus.EXPIRED);
        verify(lotDAO, never()).updateStatusIfEligible(3, LotStatus.AVAILABLE);
        verify(lotDAO, never()).updateStatusIfEligible(4, LotStatus.EXPIRED);
    }

    @Test
    void doesNotReportLotsThatWereNoLongerEligible() throws SQLException {
        LotDAO lotDAO = mock(LotDAO.class);
        Lot lot = lot(1, 3, LotStatus.AVAILABLE);

        when(lotDAO.findAll()).thenReturn(List.of(lot));
        when(lotDAO.updateStatusIfEligible(1, LotStatus.NEAR_EXPIRY))
                .thenReturn(false);

        assertEquals(0, new LotExpirationService(lotDAO).updateStatuses().size());
    }
}
