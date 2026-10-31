/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

/**
 * Pruebas del acceso a datos de lotes.
 * Estas pruebas consultan la base de datos sin insertar ni modificar registros.
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class LotDAOTest {

    private LotDAO lotDAO;

    @BeforeEach
    void setUp() {
        // sin MySQL o sin datos cargados, la prueba se omite en vez de fallar
        assumeTrue(DatabaseAvailability.isAvailable(),
                DatabaseAvailability.skipMessage());
        lotDAO = new LotDAO();
    }

    @Test
    void testFindAll() throws SQLException {

        List<Lot> lots = lotDAO.findAll();

        assertNotNull(lots, "La lista de lotes no debe ser null.");
        assertFalse(lots.isEmpty(), "Debe existir al menos un lote registrado.");

        System.out.println("Total de lotes encontrados: " + lots.size());
    }

    @Test
    void testFindById() throws SQLException {

        Lot lot = lotDAO.findById(1);

        assertNotNull(lot, "Debe encontrarse el lote con ID 1.");
        assertEquals(1, lot.getId());

        System.out.println("Lote encontrado: " + lot);
    }

    @Test
    void testFindByLotNumber() throws SQLException {

        Lot lot = lotDAO.findByLotNumber("LOT-2026-0001");

        assertNotNull(lot, "Debe encontrarse el lote LOT-2026-0001.");
        assertEquals("LOT-2026-0001", lot.getLotNumber());

        System.out.println("Lote encontrado: " + lot);
    }

    @Test
    void testFindAvailableLots() throws SQLException {

        List<Lot> lots = lotDAO.findByStatus(LotStatus.AVAILABLE);

        assertNotNull(lots, "La consulta no debe devolver null.");

        for (Lot lot : lots) {
            assertEquals(LotStatus.AVAILABLE, lot.getStatus());
        }

        System.out.println("Lotes disponibles: " + lots.size());
    }

    @Test
    void testFindNearExpiryLots() throws SQLException {

        List<Lot> lots = lotDAO.findByStatus(LotStatus.NEAR_EXPIRY);

        assertNotNull(lots, "La consulta no debe devolver null.");

        for (Lot lot : lots) {
            assertEquals(LotStatus.NEAR_EXPIRY, lot.getStatus());
        }

        System.out.println("Lotes próximos a vencer: " + lots.size());
    }

    @Test
    void testFindExpiredLots() throws SQLException {

        List<Lot> lots = lotDAO.findByStatus(LotStatus.EXPIRED);

        assertNotNull(lots, "La consulta no debe devolver null.");

        for (Lot lot : lots) {
            assertEquals(LotStatus.EXPIRED, lot.getStatus());
        }

        System.out.println("Lotes vencidos: " + lots.size());
    }

    @Test
    void testFindQuarantineLots() throws SQLException {

        List<Lot> lots = lotDAO.findByStatus(LotStatus.IN_QUARANTINE);

        assertNotNull(lots, "La consulta no debe devolver null.");

        for (Lot lot : lots) {
            assertEquals(LotStatus.IN_QUARANTINE, lot.getStatus());
        }

        System.out.println("Lotes en cuarentena: " + lots.size());
    }

    @Test
    void testFindByLocation() throws SQLException {

        List<Lot> lots = lotDAO.findByLocation("P-2", "E-7");

        assertNotNull(lots, "La consulta por ubicación no debe devolver null.");

        for (Lot lot : lots) {
            assertEquals("P-2", lot.getAisle());
            assertEquals("E-7", lot.getShelf());
        }

        System.out.println("Lotes encontrados en P-2 / E-7: " + lots.size());
    }

    @Test
    void testFindCustomersByLot() throws SQLException {

        List<String> customers = lotDAO.findCustomersByLot(1);

        assertNotNull(customers, "La lista de clientes no debe ser null.");

        System.out.println("Clientes relacionados con el lote 1: "
                + customers.size());

        for (String customer : customers) {
            assertNotNull(customer);
            assertFalse(customer.isBlank());
        }
    }

    // NUEVAS PRUEBAS DE TRAZABILIDAD

    @Test
    void testFindSupplierByLot() throws SQLException {

        String supplier = lotDAO.findSupplierByLot(1);

        assertNotNull(
                supplier,
                "El lote 1 debe tener un proveedor asociado."
        );

        assertEquals(
                "Fruver Antioquia Ltda.",
                supplier
        );

        System.out.println("Proveedor del lote 1: " + supplier);
    }

    @Test
    void testFindLotsWithRemainingQuantity() throws SQLException {

        List<Lot> lots = lotDAO.findLotsWithRemainingQuantity();

        assertNotNull(
                lots,
                "La consulta de existencias no debe devolver null."
        );

        for (Lot lot : lots) {

            assertNotNull(lot.getQuantity());

            assertTrue(
                    lot.getQuantity().signum() > 0,
                    "Todos los lotes consultados deben tener existencias."
            );
        }

        System.out.println(
                "Lotes con existencias restantes: " + lots.size()
        );
    }

    @Test
    void testFindLotsNearExpiration() throws SQLException {

        List<Lot> lots = lotDAO.findLotsNearExpiration();

        assertNotNull(
                lots,
                "La consulta de vencimientos no debe devolver null."
        );

        LocalDate today = LocalDate.now();
        LocalDate limitDate = today.plusDays(7);

        for (Lot lot : lots) {

            assertNotNull(lot.getExpirationDate());
            assertNotNull(lot.getQuantity());

            assertFalse(
                    lot.getExpirationDate().isBefore(today),
                    "El lote no debe estar vencido."
            );

            assertFalse(
                    lot.getExpirationDate().isAfter(limitDate),
                    "El lote debe vencer dentro de los próximos siete días."
            );

            assertTrue(
                    lot.getQuantity().signum() > 0,
                    "El lote debe tener existencias."
            );

            assertTrue(
                    lot.getStatus() == LotStatus.AVAILABLE
                    || lot.getStatus() == LotStatus.NEAR_EXPIRY,
                    "El lote debe estar disponible o próximo a vencer."
            );
        }

        System.out.println(
                "Lotes próximos a vencer con existencias: " + lots.size()
        );
    }

    @Test
    void testFindByLocationRejectsInvalidParameters() {

        assertThrows(
                IllegalArgumentException.class,
                () -> lotDAO.findByLocation(null, "E-7")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> lotDAO.findByLocation("P-2", "")
        );
    }
}
