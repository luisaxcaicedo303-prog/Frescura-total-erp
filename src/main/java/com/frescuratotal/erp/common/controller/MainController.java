

package com.frescuratotal.erp.common.controller;

import com.frescuratotal.erp.common.view.MainMenuView;
import com.frescuratotal.erp.inventory.controller.InventoryController;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.DailyExpirationScheduler;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.suppliers.controller.SupplierModuleController;
import com.frescuratotal.erp.users.controller.AuthController;
import com.frescuratotal.erp.users.controller.UserController;
import com.frescuratotal.erp.users.model.User;
import com.frescuratotal.erp.users.service.UserService;
import com.frescuratotal.erp.users.view.LoginView;
import com.frescuratotal.erp.users.view.UserConsoleView;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Maneja el recorrido completo del programa: pide el inicio de
 * sesion, revisa los vencimientos, muestra el menu principal y abre el
 * modulo que la persona elija segun su rol.
 *
 * @author LUISA CAICEDO
 */
public class MainController {

    private final Scanner scanner;
    private final MainMenuView view;
    private final UserService userService;
    private final DailyExpirationScheduler dailyScheduler =
            new DailyExpirationScheduler();

    public MainController(Scanner scanner) {
        this.scanner = Objects.requireNonNull(
                scanner,
                "El Scanner no puede ser null.");
        this.view = new MainMenuView(scanner);
        this.userService = new UserService();
    }

    // flujo completo de la aplicacion
    public void run() {

        view.clearConsole();
        view.showWelcome();
        view.pause();

        try {
            AuthController auth =
                    new AuthController(new LoginView(scanner), userService);

            User user = auth.login();

            if (user == null) {
                view.clearConsole();
                view.showShortGoodbye();
                return;
            }

            view.clearConsole();
            view.showLoginSuccess(user);
            view.pause();

            view.clearConsole();
            runDailyExpirationProcess();
            dailyScheduler.start();
            showExpirationAlerts(user);
            view.pause();

            boolean running = true;

            while (running) {
                try {
                    view.clearConsole();

                    int option = view.readOption(user);
                    running = handleOption(option, user);

                } catch (NoSuchElementException e) {
                    running = false;

                } catch (SQLException e) {
                    view.clearConsole();
                    view.showError("Error de base de datos: "
                            + e.getMessage());
                    view.pause();
                }
            }

        } catch (NoSuchElementException e) {
            view.clearConsole();
            view.showInputClosed();

        } catch (SQLException e) {
            view.clearConsole();
            view.showError("No se pudo conectar o consultar "
                    + "la base de datos: " + e.getMessage());
            view.pause();
        }

        dailyScheduler.stop();
        view.clearConsole();
        view.showSessionEnd();
    }

    // revisa los lotes y actualiza su estado (simula el proceso diario)
    private void runDailyExpirationProcess() {

        try {
            List<Lot> changed = new LotExpirationService().updateStatuses();
            view.showExpirationUpdate(changed);

        } catch (SQLException e) {
            System.out.println("[ERROR] No se pudo ejecutar el proceso "
                    + "diario de vencimientos: " + e.getMessage());
        }
    }

    // muestra el resumen de lotes por vencer y vencidos
    private void showExpirationAlerts(User user) {

        if (!user.isAdmin() && !user.isOperator() && !user.isInspector()) {
            return;
        }

        try {
            InventoryService inventoryService = new InventoryService();

            int nearExpiry = inventoryService.findLotsNearExpiration().size();
            int expired = inventoryService.findExpiredLotsWithStock().size();

            if (nearExpiry > 0 || expired > 0) {
                view.showAlerts(nearExpiry, expired);
            }

        } catch (SQLException e) {
            System.out.println("[ERROR] No se pudo consultar el resumen "
                    + "de alertas: " + e.getMessage());
        }
    }

    // ejecuta la opcion elegida si el rol tiene permiso
    private boolean handleOption(int option, User user) throws SQLException {

        if (!canAccessModule(option, user)) {
            view.clearConsole();
            view.showError("Su rol no tiene permiso "
                    + "para acceder a ese modulo.");
            view.pause();
            return true;
        }

        switch (option) {
            case 1 -> new InventoryController(
                    new InventoryConsoleView(scanner), user).start();

            case 2 -> new SupplierModuleController(scanner, user).start();

            case 3 -> {
                view.clearConsole();
                view.showNotAvailable("Ventas y Facturacion");
                view.pause();
            }

            case 4 -> {
                view.clearConsole();
                view.showNotAvailable("Logistica y Entregas");
                view.pause();
            }

            case 5 -> new UserController(new UserConsoleView(scanner)).start();

            case 0 -> {
                return false;
            }

            default -> {
                view.clearConsole();
                view.showError("Opcion no valida.");
                view.pause();
            }
        }

        return true;
    }

    // permisos de cada rol
    private boolean canAccessModule(int option, User user) {

        if (user == null) {
            return false;
        }

        if (option == 0) {
            return true;
        }

        if (user.isAdmin()) {
            return option >= 1 && option <= 5;
        }

        if (user.isInspector()) {
            return option == 1;
        }

        if (user.isOperator()) {
            return option == 1 || option == 2;
        }

        if (user.isSeller()) {
            return option == 3;
        }

        if (user.isLogistics()) {
            return option == 4;
        }

        return false;
    }
}
