package com.frescuratotal.erp.inventory.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba el proceso automatico diario: el calculo de cuanto falta
 * para la proxima ejecucion y que un error no lo detenga.
 *
 * @author LUISA CAICEDO
 */
class DailyExpirationSchedulerTest {

    private static final LocalTime RUN_TIME = LocalTime.of(0, 5);

    @Test
    void waitsUntilTomorrowWhenTodaysTimeAlreadyPassed() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 2, 10, 0);

        // de las 10:00 a las 00:05 del dia siguiente son 14 horas y 5 minutos
        assertEquals(14 * 3600 + 5 * 60,
                DailyExpirationScheduler.secondsUntilNextRun(now, RUN_TIME));
    }

    @Test
    void waitsUntilTodayWhenTimeHasNotPassed() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 2, 0, 0);

        assertEquals(5 * 60,
                DailyExpirationScheduler.secondsUntilNextRun(now, RUN_TIME));
    }

    @Test
    void runOnceCallsTheDailyReview() throws SQLException {
        LotExpirationService service = mock(LotExpirationService.class);
        when(service.updateStatuses()).thenReturn(List.of());

        new DailyExpirationScheduler(service, RUN_TIME).runOnce();

        verify(service, times(1)).updateStatuses();
    }

    @Test
    void runOnceDoesNotFailWhenTheDatabaseFails() throws SQLException {
        LotExpirationService service = mock(LotExpirationService.class);
        when(service.updateStatuses()).thenThrow(new SQLException("sin conexion"));

        assertDoesNotThrow(
                () -> new DailyExpirationScheduler(service, RUN_TIME).runOnce());
    }
}
