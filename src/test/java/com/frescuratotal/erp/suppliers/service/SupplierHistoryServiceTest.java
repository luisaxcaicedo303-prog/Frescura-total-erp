package com.frescuratotal.erp.suppliers.service;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * PROCESO: Prueba la revision de rangos de fechas del historial de
 * entregas.
 *
 * @author LUISA CAICEDO
 */
class SupplierHistoryServiceTest {

    @Test
    void acceptsValidDateRange() {
        assertDoesNotThrow(() -> SupplierHistoryService.validateDateRange(
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)));
    }

    @Test
    void acceptsOpenDateRange() {
        assertDoesNotThrow(() -> SupplierHistoryService.validateDateRange(
                LocalDate.of(2026, 10, 1), null));
        assertDoesNotThrow(() -> SupplierHistoryService.validateDateRange(
                null, LocalDate.of(2026, 10, 31)));
    }

    @Test
    void rejectsStartDateAfterEndDate() {
        assertThrows(IllegalArgumentException.class,
                () -> SupplierHistoryService.validateDateRange(
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 10, 31)));
    }
}
