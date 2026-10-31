
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

/**
 * Prueba del proceso diario de vencimientos
 * Estas pruebas verifican el calculo de estados sin modificar la base de datos.
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


public class LotExpirationServiceTest {

    private LotExpirationService service;

    @BeforeEach
    void setUp() {
        service = new LotExpirationService();
    }

    @Test
    void testLotWithMoreThanSevenDaysRemainsAvailable() {

        Lot lot = createLot(
                LocalDate.now().plusDays(8),
                LotStatus.AVAILABLE
        );

        assertEquals(
                LotStatus.AVAILABLE,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testLotWithSevenDaysBecomesNearExpiry() {

        Lot lot = createLot(
                LocalDate.now().plusDays(7),
                LotStatus.AVAILABLE
        );

        assertEquals(
                LotStatus.NEAR_EXPIRY,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testLotExpiringTodayBecomesNearExpiry() {

        Lot lot = createLot(
                LocalDate.now(),
                LotStatus.AVAILABLE
        );

        assertEquals(
                LotStatus.NEAR_EXPIRY,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testExpiredLotBecomesExpired() {

        Lot lot = createLot(
                LocalDate.now().minusDays(1),
                LotStatus.AVAILABLE
        );

        assertEquals(
                LotStatus.EXPIRED,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testQuarantinedLotKeepsItsStatus() {

        Lot lot = createLot(
                LocalDate.now().plusDays(20),
                LotStatus.IN_QUARANTINE
        );

        assertEquals(
                LotStatus.IN_QUARANTINE,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testExpiredLotKeepsItsStatus() {

        Lot lot = createLot(
                LocalDate.now().plusDays(20),
                LotStatus.EXPIRED
        );

        assertEquals(
                LotStatus.EXPIRED,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testRejectedLotKeepsItsStatus() {

        Lot lot = createLot(
                LocalDate.now().plusDays(20),
                LotStatus.REJECTED
        );

        assertEquals(
                LotStatus.REJECTED,
                service.calculateStatus(lot)
        );
    }

    @Test
    void testNullLotThrowsException() {

        assertThrows(
                NullPointerException.class,
                () -> service.calculateStatus(null)
        );
    }

    // crea un lote sencillo para probar el calculo sin guardarlo en MySQL
    private Lot createLot(LocalDate expirationDate, LotStatus status) {

        Lot lot = new Lot();
        lot.setExpirationDate(expirationDate);
        lot.setStatus(status);

        return lot;
    }
}
