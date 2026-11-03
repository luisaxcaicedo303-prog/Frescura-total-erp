package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.inventory.model.Lot;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PROCESO: Ejecuta solo, una vez al dia, la revision de vencimientos
 * mientras el programa esta abierto. Asi los lotes cambian a Proximo a
 * vencer o Vencido sin que nadie tenga que acordarse de hacerlo.
 *
 * @author LUISA CAICEDO
 */
public class DailyExpirationScheduler {

    private static final Logger LOG =
            AppLogger.get(DailyExpirationScheduler.class);

    // hora del dia en que corre la revision (12:05 de la noche)
    private static final LocalTime DEFAULT_RUN_TIME = LocalTime.of(0, 5);

    private final LotExpirationService expirationService;
    private final LocalTime runTime;
    private ScheduledExecutorService executor;

    public DailyExpirationScheduler() {
        this(new LotExpirationService(), DEFAULT_RUN_TIME);
    }

    // recibe las piezas desde afuera para poder probarlo
    public DailyExpirationScheduler(LotExpirationService expirationService,
            LocalTime runTime) {
        this.expirationService = expirationService;
        this.runTime = runTime;
    }

    // deja programada la revision diaria (si ya estaba programada no hace nada)
    public synchronized void start() {
        if (executor != null) {
            return;
        }

        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "revision-diaria-vencimientos");
            // proceso de fondo: no impide que el programa se cierre
            thread.setDaemon(true);
            return thread;
        });

        long secondsToWait = secondsUntilNextRun(LocalDateTime.now(), runTime);

        executor.scheduleAtFixedRate(this::runOnce, secondsToWait,
                TimeUnit.DAYS.toSeconds(1), TimeUnit.SECONDS);

        LOG.info("Revision diaria programada. Primera ejecucion en "
                + secondsToWait + " segundos.");
    }

    // cancela la revision programada
    public synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    // hace una revision ahora; atrapa todo error para que la programacion no se pare
    void runOnce() {
        try {
            List<Lot> changed = expirationService.updateStatuses();
            LOG.info("Revision diaria terminada. Lotes actualizados: "
                    + changed.size());
        } catch (SQLException | RuntimeException e) {
            LOG.log(Level.SEVERE, "Fallo la revision diaria de vencimientos", e);
        }
    }

    // segundos que faltan para la proxima hora de ejecucion
    static long secondsUntilNextRun(LocalDateTime now, LocalTime runTime) {
        LocalDateTime next = now.toLocalDate().atTime(runTime);

        // si la hora de hoy ya paso, se usa la de manana
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }

        return Duration.between(now, next).getSeconds();
    }
}
