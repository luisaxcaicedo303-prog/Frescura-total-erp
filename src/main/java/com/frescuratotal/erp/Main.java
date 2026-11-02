
package com.frescuratotal.erp;

import com.frescuratotal.erp.common.User;
import com.frescuratotal.erp.common.UserDAO;
import com.frescuratotal.erp.controller.UserController;
import com.frescuratotal.erp.inventory.controller.InventoryController;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.view.UserConsoleView;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 *
 * @author LUISA CAICEDO
 */
public class Main {

    public static void main(String[] args) {

        // Configuracion de salida UTF-8.
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        // Un solo Scanner para todo el programa.
        Scanner scanner = new Scanner(System.in);
        UserDAO userDAO = new UserDAO();

        System.out.println();
        boxTitle("FRESCURA TOTAL",
                "SISTEMA DE GESTION ERP",
                "",
                "ERP PARA LA BODEGA DE ALIMENTOS");

        try {
            User authenticatedUser = login(scanner, userDAO);

            if (authenticatedUser == null) {
                System.out.println();
                System.out.println("  Gracias por utilizar FRESCURA TOTAL.");
                System.out.println("  Hasta luego.");
                return;
            }

            System.out.println();
            boxTop();
            boxEmpty();
            boxCentered("INICIO DE SESION EXITOSO");
            boxEmpty();
            boxDivider();
            boxField("Bienvenido/a", authenticatedUser.getName());
            boxField("Rol", authenticatedUser.getRoleName());
            boxBottom();

            // Proceso diario de vencimientos.
            runDailyExpirationProcess();

            // Resumen de alertas de inventario.
            showExpirationAlerts(authenticatedUser);

            boolean running = true;

            while (running) {
                try {
                    int option = readOption(scanner, authenticatedUser);

                    running = handleOption(
                            option,
                            scanner,
                            authenticatedUser
                    );

                } catch (NoSuchElementException e) {
                    running = false;

                } catch (SQLException e) {
                    System.out.println();
                    System.out.println("  [ERROR] Error de base de datos: "
                            + e.getMessage());
                }
            }

        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("  Entrada cerrada. Hasta luego.");

        } catch (SQLException e) {
            System.out.println();
            System.out.println("  [ERROR] No se pudo conectar o consultar "
                    + "la base de datos: " + e.getMessage());
        }

        System.out.println();
        boxTitle("SESION FINALIZADA",
                "",
                "Gracias por utilizar FRESCURA TOTAL");
    }

    // ------------------------------------------------------------
    // PROCESO DIARIO DE VENCIMIENTOS
    // ------------------------------------------------------------

    // Revisa los lotes y actualiza su estado segun la fecha de vencimiento.
    private static void runDailyExpirationProcess() {

        try {
            List<Lot> changed =
                    new LotExpirationService().updateStatuses();

            if (changed.isEmpty()) {
                System.out.println("[INFO] Proceso diario de vencimientos: "
                        + "ningun lote cambio de estado.");
                return;
            }

            System.out.println();
            boxTop();
            boxEmpty();
            boxCentered("ACTUALIZACION DE VENCIMIENTOS");
            boxEmpty();
            boxDivider();
            boxLeft("Lotes que cambiaron de estado: " + changed.size());

            for (Lot lot : changed) {
                boxLeft("- " + lot.getLotNumber()
                        + " -> " + lot.getStatus());
            }

            boxBottom();

        } catch (SQLException e) {
            System.out.println("[ERROR] No se pudo ejecutar el proceso "
                    + "diario de vencimientos: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------
    // RESUMEN DE ALERTAS
    // ------------------------------------------------------------

    // Muestra las alertas de lotes proximos a vencer y vencidos.
    private static void showExpirationAlerts(User user) {

        if (!user.isAdmin() && !user.isOperator()
                && !user.isInspector()) {
            return;
        }

        try {
            InventoryService inventoryService = new InventoryService();

            int nearExpiry =
                    inventoryService.findLotsNearExpiration().size();

            int expired =
                    inventoryService.findExpiredLotsWithStock().size();

            if (nearExpiry == 0 && expired == 0) {
                return;
            }

            System.out.println();
            boxTop();
            boxEmpty();
            boxCentered("ALERTAS DE INVENTARIO");
            boxEmpty();
            boxDivider();

            if (nearExpiry > 0) {
                boxLeft("[!] Lotes proximos a vencer (7 dias o menos): "
                        + nearExpiry);
            }

            if (expired > 0) {
                boxLeft("[!] Lotes vencidos pendientes de baja: "
                        + expired);
            }

            boxBottom();

        } catch (SQLException e) {
            System.out.println("[ERROR] No se pudo consultar el resumen "
                    + "de alertas: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------
    // INICIO DE SESION
    // ------------------------------------------------------------

    private static User login(Scanner scanner, UserDAO userDAO)
            throws SQLException {

        final int maxAttempts = 5;
        int failedAttempts = 0;

        while (true) {

            System.out.println();
            boxTop();
            boxEmpty();
            boxCentered("INICIAR SESION");
            boxEmpty();
            boxDivider();
            boxEmpty();
            boxCentered("Ingrese sus credenciales para acceder al sistema.");
            boxEmpty();
            boxBottom();
            System.out.println();

            System.out.print("  Correo electronico (0 para salir): ");

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String email = scanner.nextLine().trim();

            if ("0".equals(email)) {
                return null;
            }

            if (email.isEmpty()) {
                System.out.println("  [ERROR] El correo es obligatorio.");
                continue;
            }

            String password = readPassword(scanner);

            if (password.trim().isEmpty()) {
                System.out.println("  [ERROR] La contrasena es obligatoria.");
                continue;
            }

            User user = userDAO.authenticate(email, password);

            if (user != null) {
                return user;
            }

            System.out.println();
            System.out.println("  [ERROR] Correo o contrasena incorrectos, "
                    + "o usuario inactivo.");

            failedAttempts++;

            if (failedAttempts >= maxAttempts) {
                System.out.println("  [ERROR] Demasiados intentos fallidos. "
                        + "Intente nuevamente mas tarde.");
                return null;
            }
        }
    }

    // Lee la contrasena sin mostrarla cuando existe una consola real.
    private static String readPassword(Scanner scanner) {

        java.io.Console console = System.console();

        if (console != null) {
            char[] chars = console.readPassword("  Contrasena: ");

            if (chars == null) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String password = new String(chars);
            java.util.Arrays.fill(chars, ' ');

            return password;
        }

        System.out.print("  Contrasena: ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine();
    }

    // ------------------------------------------------------------
    // MENU PRINCIPAL SEGUN EL ROL
    // ------------------------------------------------------------

    private static int readOption(Scanner scanner, User user) {

        System.out.println();
        boxTop();
        boxEmpty();
        boxCentered("FRESCURA TOTAL");
        boxCentered("MENU PRINCIPAL");
        boxEmpty();
        boxDivider();
        boxCentered("INFORMACION DE SESION");
        boxDivider();
        boxField("Usuario", user.getName());
        boxField("Rol", user.getRoleName());
        boxDivider();
        boxCentered("MODULOS DISPONIBLES");
        boxDivider();

        if (user.isAdmin()) {
            boxLeft("[1]  Inventarios y Calidad");
            boxLeft("[2]  Proveedores y Compras");
            boxLeft("[3]  Ventas y Facturacion");
            boxLeft("[4]  Logistica y Entregas");
            boxLeft("[5]  Administracion de Usuarios");

        } else if (user.isInspector() || user.isOperator()) {
            boxLeft("[1]  Inventarios y Calidad");

        } else if (user.isSeller()) {
            boxLeft("[3]  Ventas y Facturacion");

        } else if (user.isLogistics()) {
            boxLeft("[4]  Logistica y Entregas");
        }

        boxDivider();
        boxLeft("[0]  Cerrar sesion");
        boxBottom();

        while (true) {
            System.out.print("  Seleccione una opcion: ");

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            try {
                return Integer.parseInt(scanner.nextLine().trim());

            } catch (NumberFormatException e) {
                System.out.println("  [ERROR] Escriba un numero entero valido.");
            }
        }
    }

    // ------------------------------------------------------------
    // CONTROL DE ACCESO Y EJECUCION DE MODULOS
    // ------------------------------------------------------------

    private static boolean handleOption(
            int option,
            Scanner scanner,
            User user) throws SQLException {

        if (!canAccessModule(option, user)) {
            System.out.println("[ERROR] Su rol no tiene permiso "
                    + "para acceder a ese modulo.");
            return true;
        }

        switch (option) {

            case 1:
                InventoryConsoleView inventoryView =
                        new InventoryConsoleView(scanner);

                InventoryController inventoryController =
                        new InventoryController(inventoryView, user);

                inventoryController.start();
                break;

            case 2:
                showNotAvailable("Proveedores y Compras");
                break;

            case 3:
                showNotAvailable("Ventas y Facturacion");
                break;

            case 4:
                showNotAvailable("Logistica y Entregas");
                break;

            case 5:
                runUserAdministration(scanner);
                break;

            case 0:
                return false;

            default:
                System.out.println("[ERROR] Opcion no valida.");
        }

        return true;
    }

    // Comprueba los permisos de acceso segun el rol del usuario.
    private static boolean canAccessModule(int option, User user) {

        if (user == null) {
            return false;
        }

        if (option == 0) {
            return true;
        }

        if (user.isAdmin()) {
            return option >= 1 && option <= 5;
        }

        if (user.isInspector() || user.isOperator()) {
            return option == 1;
        }

        if (user.isSeller()) {
            return option == 3;
        }

        if (user.isLogistics()) {
            return option == 4;
        }

        return false;
    }

    // ------------------------------------------------------------
    // ADMINISTRACION DE USUARIOS
    // ------------------------------------------------------------

    // Coordina la vista y el controlador de administracion de usuarios.
    private static void runUserAdministration(Scanner scanner)
            throws SQLException {

        UserController userController = new UserController();
        UserConsoleView userView = new UserConsoleView(scanner);

        boolean running = true;

        while (running) {

            userView.showMenu();

            int option = userView.readOption();

            try {
                switch (option) {

                    case 1:
                        registerUser(userController, userView);
                        break;

                    case 2:
                        userView.showUsers(
                                userController.getAllUsers()
                        );
                        break;

                    case 3:
                        String email = userView.readSearchEmail();

                        userView.showUser(
                                userController.getUserByEmail(email)
                        );
                        break;

                    case 4:
                        changeUserRole(userController, userView);
                        break;

                    case 5:
                        changeUserStatus(
                                userController,
                                userView,
                                true
                        );
                        break;

                    case 6:
                        changeUserStatus(
                                userController,
                                userView,
                                false
                        );
                        break;

                    case 0:
                        running = false;
                        break;

                    default:
                        userView.showError("Opcion no valida.");
                }

            } catch (IllegalArgumentException | IllegalStateException e) {
                userView.showError(e.getMessage());

            } catch (SQLException e) {
                userView.showError(
                        "Error al consultar la base de datos: "
                        + e.getMessage()
                );
            }
        }
    }

    // Registra un empleado nuevo.
    private static void registerUser(
            UserController controller,
            UserConsoleView view) throws SQLException {

        System.out.println();
        System.out.println("------------- REGISTRAR EMPLEADO -------------");

        String name = view.readName();
        String email = view.readEmail();
        String password = view.readPassword();

        int roleId = view.readRoleId(controller.getAllRoles());

        if (roleId <= 0) {
            view.showError("Debe seleccionar un rol valido.");
            return;
        }

        if (!view.confirm("Confirma el registro del empleado?")) {
            view.showMessage("Registro cancelado.");
            return;
        }

        int userId = controller.registerUser(
                name,
                email,
                password,
                roleId
        );

        view.showSuccess(
                "Empleado registrado correctamente. ID: " + userId
        );
    }

    // Cambia el rol de un usuario.
    private static void changeUserRole(
            UserController controller,
            UserConsoleView view) throws SQLException {

        System.out.println();
        System.out.println("------------- CAMBIAR ROL -------------");

        int userId = view.readUserId();

        int roleId = view.readRoleId(controller.getAllRoles());

        if (roleId <= 0) {
            view.showError("Debe seleccionar un rol valido.");
            return;
        }

        if (!view.confirm("Confirma el cambio de rol?")) {
            view.showMessage("Operacion cancelada.");
            return;
        }

        controller.changeUserRole(userId, roleId);

        view.showSuccess("Rol actualizado correctamente.");
    }

    // Activa o desactiva la cuenta de un usuario.
    private static void changeUserStatus(
            UserController controller,
            UserConsoleView view,
            boolean active) throws SQLException {

        System.out.println();

        if (active) {
            System.out.println("------------- ACTIVAR CUENTA -------------");
        } else {
            System.out.println("------------- DESACTIVAR CUENTA -------------");
        }

        int userId = view.readUserId();

        String confirmationMessage = active
                ? "Confirma la activacion de la cuenta?"
                : "Confirma la desactivacion de la cuenta?";

        if (!view.confirm(confirmationMessage)) {
            view.showMessage("Operacion cancelada.");
            return;
        }

        controller.changeUserStatus(userId, active);

        view.showSuccess(
                active
                        ? "Cuenta activada correctamente."
                        : "Cuenta desactivada correctamente."
        );
    }

    // ------------------------------------------------------------
    // MENSAJES
    // ------------------------------------------------------------

    private static void showNotAvailable(String moduleName) {
        System.out.println("[INFO] El modulo de " + moduleName
                + " todavia no esta disponible en esta version.");
    }

    // ------------------------------------------------------------
    // CUADROS DE TEXTO PARA LA CONSOLA
    // ------------------------------------------------------------

    // Ancho interior del cuadro.
    private static final int BOX_WIDTH = 62;

    // Caracteres ASCII para mantener una alineacion uniforme
    // en la ventana Output de NetBeans.
    private static final char BOX_TOP_LEFT = '+';
    private static final char BOX_TOP_RIGHT = '+';
    private static final char BOX_BOTTOM_LEFT = '+';
    private static final char BOX_BOTTOM_RIGHT = '+';
    private static final char BOX_TEE_LEFT = '+';
    private static final char BOX_TEE_RIGHT = '+';
    private static final char BOX_HORIZONTAL = '=';
    private static final char BOX_VERTICAL = '|';

    // Linea superior del cuadro.
    private static void boxTop() {
        System.out.println(BOX_TOP_LEFT + boxLine() + BOX_TOP_RIGHT);
    }

    // Linea que separa secciones dentro del cuadro.
    private static void boxDivider() {
        System.out.println(BOX_TEE_LEFT + boxLine() + BOX_TEE_RIGHT);
    }

    // Linea inferior del cuadro.
    private static void boxBottom() {
        System.out.println(BOX_BOTTOM_LEFT + boxLine() + BOX_BOTTOM_RIGHT);
    }

    // Renglon vacio.
    private static void boxEmpty() {
        boxRow("");
    }

    // Texto centrado.
    private static void boxCentered(String text) {
        String value = boxFit(text, BOX_WIDTH);
        int spaces = (BOX_WIDTH - value.length()) / 2;
        boxRow(" ".repeat(spaces) + value);
    }

    // Texto pegado a la izquierda con una pequena sangria.
    private static void boxLeft(String text) {
        boxRow("  " + boxFit(text, BOX_WIDTH - 2));
    }

    // Renglon "Etiqueta: valor" con los valores alineados en una columna.
    private static void boxField(String label, String value) {
        boxLeft(String.format("%-14s %s", label + ":", value));
    }

    // Cuadro completo de titulo.
    private static void boxTitle(String... lines) {
        boxTop();
        boxEmpty();

        for (String text : lines) {
            boxCentered(text);
        }

        boxEmpty();
        boxBottom();
    }

    // Ancho de la linea horizontal del cuadro.
    private static String boxLine() {
        return String.valueOf(BOX_HORIZONTAL).repeat(BOX_WIDTH);
    }

    // Escribe un renglon completo.
    private static void boxRow(String content) {
        System.out.println(BOX_VERTICAL
                + String.format("%-" + BOX_WIDTH + "s", content)
                + BOX_VERTICAL);
    }

    // Ajusta el texto si supera el espacio disponible.
    private static String boxFit(String text, int max) {
        String value = text == null ? "" : text;

        if (value.length() > max) {
            return value.substring(0, max - 3) + "...";
        }

        return value;
    }
}
