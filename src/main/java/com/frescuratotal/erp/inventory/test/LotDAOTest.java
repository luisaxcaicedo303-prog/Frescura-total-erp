
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.SQLException;
import java.util.List;

public class LotDAOTest {

    public static void main(String[] args) {

        LotDAO lotDAO = new LotDAO();

        try {

            // prueba 1: consultar todos los lotes
            System.out.println("===== PRUEBA 1: TODOS LOS LOTES =====");

            List<Lot> lots = lotDAO.findAll();

            System.out.println("Total de lotes encontrados: " + lots.size());

            for (Lot lot : lots) {
                System.out.println(lot);
            }

            // prueba 2: buscar un lote por su id
            System.out.println("\n===== PRUEBA 2: BUSCAR POR ID =====");

            Lot lotById = lotDAO.findById(1);

            if (lotById != null) {
                System.out.println("Lote encontrado: " + lotById);
            } else {
                System.out.println("No se encontro el lote.");
            }

            // prueba 3: buscar un lote por su numero
            System.out.println("\n===== PRUEBA 3: BUSCAR POR NUMERO =====");

            Lot lotByNumber = lotDAO.findByLotNumber("LOT-2026-0001");

            if (lotByNumber != null) {
                System.out.println("Lote encontrado: " + lotByNumber);
            } else {
                System.out.println("No se encontro el lote.");
            }

            // prueba 4: buscar lotes disponibles
            System.out.println("\n===== PRUEBA 4: BUSCAR POR ESTADO =====");

            List<Lot> availableLots =
                    lotDAO.findByStatus(LotStatus.AVAILABLE);

            System.out.println("Lotes disponibles: " + availableLots.size());

            // prueba 5: buscar lotes proximos a vencer
            System.out.println("\n===== PRUEBA 5: PROXIMOS A VENCER =====");

            List<Lot> nearExpiryLots =
                    lotDAO.findByStatus(LotStatus.NEAR_EXPIRY);

            System.out.println("Lotes proximos a vencer: " + nearExpiryLots.size());

            // prueba 6: buscar lotes vencidos
            System.out.println("\n===== PRUEBA 6: LOTES VENCIDOS =====");

            List<Lot> expiredLots =
                    lotDAO.findByStatus(LotStatus.EXPIRED);

            System.out.println("Lotes vencidos: " + expiredLots.size());

            // prueba 7: buscar lotes en cuarentena
            System.out.println("\n===== PRUEBA 7: LOTES EN CUARENTENA =====");

            List<Lot> quarantineLots =
                    lotDAO.findByStatus(LotStatus.IN_QUARANTINE);

            System.out.println("Lotes en cuarentena: " + quarantineLots.size());

            // prueba 8: actualizar el estado de un lote
            System.out.println("\n===== PRUEBA 8: ACTUALIZAR ESTADO =====");

            System.out.println("Prueba temporalmente desactivada para proteger los datos existentes.");

            /*
            Lot lotToUpdate = lotDAO.findById(1);

            if (lotToUpdate != null) {

                System.out.println("Estado original: " + lotToUpdate.getStatus());

                boolean updated = lotDAO.updateStatus(
                        lotToUpdate.getId(),
                        LotStatus.NEAR_EXPIRY
                );

                if (updated) {
                    System.out.println("Estado actualizado correctamente.");

                    Lot updatedLot = lotDAO.findById(1);
                    System.out.println("Nuevo estado: " + updatedLot.getStatus());

                    // restaurar el estado original
                    lotDAO.updateStatus(
                            lotToUpdate.getId(),
                            lotToUpdate.getStatus()
                    );

                    Lot restoredLot = lotDAO.findById(1);
                    System.out.println("Estado restaurado: " + restoredLot.getStatus());

                } else {
                    System.out.println("No se pudo actualizar el lote.");
                }

            } else {
                System.out.println("No se encontro el lote para actualizar.");
            }
            */

            // prueba 9: insertar un lote nuevo
            System.out.println("\n===== PRUEBA 9: INSERTAR LOTE =====");

            Lot newLot = new Lot();

            // El numero de lote se genera automaticamente en LotDAO.
            newLot.setLotNumber(null);

            newLot.setProductId(1);
            newLot.setSupplierId(1);
            newLot.setExpirationDate(LocalDate.now().plusMonths(6));
            newLot.setInitialQuantity(new BigDecimal("10.00"));
            newLot.setQuantity(new BigDecimal("10.00"));
            newLot.setPurchasePrice(new BigDecimal("1000.00"));
            newLot.setSalePrice(new BigDecimal("1500.00"));
            newLot.setAisle("TEST");
            newLot.setShelf("TEST");
            newLot.setStatus(LotStatus.AVAILABLE);

            int generatedId = lotDAO.insert(newLot);

            System.out.println("Lote insertado correctamente.");
            System.out.println("ID generado por MySQL: " + generatedId);
            System.out.println("Numero de lote generado: " + newLot.getLotNumber());

            // verificar que el lote se pueda recuperar por su id
            Lot insertedLot = lotDAO.findById(generatedId);

            if (insertedLot != null) {
                System.out.println("Lote recuperado de la base de datos:");
                System.out.println(insertedLot);
            } else {
                System.out.println("No se pudo recuperar el lote insertado.");
            }

            // verificar que el numero de lote generado sea unico y consultable
            System.out.println("\n===== VERIFICACION DEL NUMERO DE LOTE =====");

            Lot insertedLotByNumber =
                    lotDAO.findByLotNumber(newLot.getLotNumber());

            if (insertedLotByNumber != null) {
                System.out.println("Numero de lote encontrado correctamente.");
                System.out.println("Numero: " + insertedLotByNumber.getLotNumber());
                System.out.println("ID: " + insertedLotByNumber.getId());
            } else {
                System.out.println("No se encontro el lote mediante su numero.");
            }

            // prueba 10: buscar lotes por ubicacion
            System.out.println("\n===== PRUEBA 10: BUSCAR POR UBICACION =====");

            if (!lots.isEmpty()) {

                Lot firstLot = lots.get(0);

                if (firstLot.getAisle() != null
                        && !firstLot.getAisle().isBlank()
                        && firstLot.getShelf() != null
                        && !firstLot.getShelf().isBlank()) {

                    List<Lot> lotsByLocation = lotDAO.findByLocation(
                            firstLot.getAisle(),
                            firstLot.getShelf()
                    );

                    System.out.println("Pasillo: " + firstLot.getAisle());
                    System.out.println("Estante: " + firstLot.getShelf());
                    System.out.println("Lotes encontrados en esa ubicacion: " + lotsByLocation.size());

                    for (Lot lot : lotsByLocation) {
                        System.out.println(lot);
                    }

                } else {
                    System.out.println("El primer lote no tiene pasillo o estante registrado.");
                    System.out.println("No se puede realizar esta prueba con ese registro.");
                }

            } else {
                System.out.println("No hay lotes para probar la busqueda por ubicacion.");
            }

            // prueba 11: consultar clientes relacionados con un lote
            System.out.println("\n===== PRUEBA 11: TRAZABILIDAD DE CLIENTES POR LOTE =====");

            Lot lotForTraceability = lotDAO.findById(1);

            if (lotForTraceability != null) {

                List<String> customers =
                        lotDAO.findCustomersByLot(lotForTraceability.getId());

                System.out.println("Lote consultado: " + lotForTraceability.getLotNumber());
                System.out.println("ID del lote: " + lotForTraceability.getId());
                System.out.println("Clientes relacionados: " + customers.size());

                if (customers.isEmpty()) {
                    System.out.println("No se encontraron ventas asociadas a este lote.");
                } else {
                    for (String customer : customers) {
                        System.out.println(customer);
                    }
                }

            } else {
                System.out.println("No se encontro el lote para probar la trazabilidad.");
            }

        } catch (SQLException e) {

            System.out.println("Error al ejecutar las pruebas del DAO:");
            e.printStackTrace();

        } catch (IllegalArgumentException e) {

            System.out.println("Error de validacion:");
            e.printStackTrace();
        }
    }
}
