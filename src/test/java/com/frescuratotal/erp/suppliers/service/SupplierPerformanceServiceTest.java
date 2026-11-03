package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.dao.SupplierPerformanceDAO;
import com.frescuratotal.erp.suppliers.model.SupplierPerformance;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba como se califica a un proveedor segun sus entregas
 * aprobadas y rechazadas.
 *
 * @author LUISA CAICEDO
 */
class SupplierPerformanceServiceTest {

    @Test
    void percentageIsZeroWithoutInspections() {
        assertEquals(0.0, SupplierPerformanceService.approvalPercentage(0, 0));
    }

    @Test
    void percentageIsCalculatedOverInspectedDeliveries() {
        assertEquals(75.0, SupplierPerformanceService.approvalPercentage(3, 1));
    }

    @Test
    void ratingFollowsTheThresholds() {
        assertEquals(SupplierPerformanceService.NOT_RATED,
                SupplierPerformanceService.rating(0, 0));
        assertEquals(SupplierPerformanceService.EXCELLENT,
                SupplierPerformanceService.rating(9, 1));
        assertEquals(SupplierPerformanceService.GOOD,
                SupplierPerformanceService.rating(3, 1));
        assertEquals(SupplierPerformanceService.REGULAR,
                SupplierPerformanceService.rating(1, 1));
        assertEquals(SupplierPerformanceService.POOR,
                SupplierPerformanceService.rating(1, 3));
    }

    @Test
    void notRatedSuppliersGoLastAndBestComesFirst() throws SQLException {
        SupplierPerformanceDAO performanceDAO = mock(SupplierPerformanceDAO.class);
        SupplierPerformanceService service = new SupplierPerformanceService(
                mock(SupplierDAO.class), performanceDAO);

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        when(performanceDAO.findAllPerformance(from, to)).thenReturn(List.of(
                performance("Sin entregas", 0, 0),
                performance("Regular", 1, 1),
                performance("Excelente", 9, 1)));

        List<SupplierPerformance> result = service.findAllPerformance(from, to);

        assertEquals("Excelente", result.get(0).getSupplierName());
        assertEquals("Regular", result.get(1).getSupplierName());
        assertEquals("Sin entregas", result.get(2).getSupplierName());
    }

    @Test
    void rejectsStartDateAfterEndDate() {
        SupplierPerformanceService service = new SupplierPerformanceService(
                mock(SupplierDAO.class), mock(SupplierPerformanceDAO.class));

        assertThrows(IllegalArgumentException.class,
                () -> service.findAllPerformance(
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 10, 1)));
    }

    private SupplierPerformance performance(String name, int approved,
            int rejected) {
        SupplierPerformance performance = new SupplierPerformance();
        performance.setSupplierName(name);
        performance.setApprovedDeliveries(approved);
        performance.setRejectedDeliveries(rejected);
        return performance;
    }
}
