
package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import com.frescuratotal.erp.inventory.service.QualityInspectionService;
import com.frescuratotal.erp.inventory.service.WasteRecordService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.users.model.User;

import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * PROCESO: Controla el menu del modulo de Inventarios y Calidad. Segun el
 * rol (administrador, operario o inspector) deja entrar a cada opcion y
 * llama al controlador que corresponde.
 *
 * @author LUISA CAICEDO
 */
public class InventoryController {

    private final LotController lotController;
    private final QualityController qualityController;
    private final WasteController wasteController;
    private final InventoryConsoleView view;
    private final User user;

    // Uso normal: crea los servicios y los controladores del modulo.
    public InventoryController(InventoryConsoleView view, User user) {
        this(new InventoryService(), new QualityInspectionService(),
                new WasteRecordService(), new LotExpirationService(),
                view, user);
    }

    private InventoryController(InventoryService inventoryService,
                                QualityInspectionService qualityService,
                                WasteRecordService wasteService,
                                LotExpirationService expirationService,
                                InventoryConsoleView view,
                                User user) {
        this(buildInput(view), inventoryService, qualityService,
                wasteService, expirationService, view, user);
    }

    private InventoryController(ConsoleInput input,
                                InventoryService inventoryService,
                                QualityInspectionService qualityService,
                                WasteRecordService wasteService,
                                LotExpirationService expirationService,
                                InventoryConsoleView view,
                                User user) {
        this(new LotController(inventoryService, qualityService,
                        expirationService, view, input, user),
                new QualityController(inventoryService, qualityService,
                        view, input, user),
                new WasteController(inventoryService, wasteService,
                        view, input, user),
                view, user);
    }

    // Los controladores llegan desde afuera para facilitar las pruebas.
    public InventoryController(LotController lotController,
                               QualityController qualityController,
                               WasteController wasteController,
                               InventoryConsoleView view,
                               User user) {
        this.lotController = Objects.requireNonNull(lotController);
        this.qualityController = Objects.requireNonNull(qualityController);
        this.wasteController = Objects.requireNonNull(wasteController);
        this.view = Objects.requireNonNull(view);
        this.user = user;
    }

    private static ConsoleInput buildInput(InventoryConsoleView view) {
        return new ConsoleInput(Objects.requireNonNull(view));
    }

    // ------------------------------------------------------------
    // CICLO DEL PROGRAMA
    // ------------------------------------------------------------

    public void start() {
        if (user == null) {
            view.clearConsole();
            view.showError("No hay un usuario autenticado. Inicie sesion primero.");
            view.pause();
            return;
        }

        if (!user.isAdmin() && !user.isOperator() && !user.isInspector()) {
            view.clearConsole();
            view.showError("Su rol no tiene acceso al modulo de Inventarios y Calidad.");
            view.pause();
            return;
        }

        view.clearConsole();
        view.showMessage("Bienvenido al ERP de Frescura Total.");
        view.showMessage("Usuario: " + user.getName()
                + " | Rol: " + user.getRoleName());
        view.pause();

        boolean running = true;

        while (running) {
            try {
                view.clearConsole();
                running = handleMainOption(view.showMainMenu(this::canAccessOption));

            } catch (NoSuchElementException e) {
                running = false;

            } catch (IllegalArgumentException | IllegalStateException e) {
                view.clearConsole();
                view.showError(e.getMessage());
                view.pause();

            } catch (SQLException e) {
                view.clearConsole();
                view.showError("Error de base de datos: " + e.getMessage());
                view.pause();
            }
        }

        view.clearConsole();
        view.showMessage("Hasta luego.");
        view.pause();
    }

    private boolean handleMainOption(int option) throws SQLException {
        if (!canAccessOption(option)) {
            view.clearConsole();
            view.showError("Su rol no tiene permiso para realizar esta operacion.");
            view.pause();
            return true;
        }

        if (option == 0) {
            return false;
        }

        view.clearConsole();
        view.beginPanel(operationTitle(option));

        try {
            switch (option) {
                case 1 -> lotController.receiveLot();
                case 2 -> lotController.consultLots();
                case 3 -> lotController.traceLot();
                case 4 -> qualityController.sendToQuarantine();
                case 5 -> qualityController.inspectLot();
                case 6 -> wasteController.registerWaste();
                case 7 -> wasteController.expiredPendingWriteOff();
                case 8 -> lotController.runDailyProcess();
                case 9 -> wasteController.consultWasteRecords();
                default -> view.showError("Opcion no valida.");
            }

        } catch (OperationCancelledException e) {
            view.showMessage(
                    "Operacion cancelada. Regresando al menu de Inventarios y Calidad.");

        } catch (IllegalArgumentException | IllegalStateException e) {
            view.showError(e.getMessage());

        } catch (SQLException e) {
            view.showError("Error de base de datos: " + e.getMessage());

        } finally {
            view.endPanel();
        }

        view.pause();
        return true;
    }

    private String operationTitle(int option) {
        switch (option) {
            case 1: return "RECEPCION DE LOTE";
            case 2: return "CONSULTA DE INVENTARIOS";
            case 3: return "TRAZABILIDAD DE UN LOTE";
            case 4: return "ENVIAR LOTE A CUARENTENA";
            case 5: return "INSPECCION DE CALIDAD";
            case 6: return "REGISTRAR MERMA";
            case 7: return "LOTES VENCIDOS PENDIENTES DE BAJA";
            case 8: return "PROCESO DIARIO DE VENCIMIENTOS";
            case 9: return "CONSULTA DE MERMAS";
            default: return "INVENTARIOS Y CALIDAD";
        }
    }

    private boolean canAccessOption(int option) {
        if (user == null) return false;

        if (user.isAdmin()) {
            return option >= 0 && option <= 9 && option != 5;
        }
        if (user.isOperator()) {
            return option == 0 || option == 1 || option == 2 || option == 3
                    || option == 4 || option == 6 || option == 7 || option == 9;
        }
        if (user.isInspector()) {
            return option == 0 || option == 2 || option == 3 || option == 5 || option == 9;
        }
        return false;
    }
}
