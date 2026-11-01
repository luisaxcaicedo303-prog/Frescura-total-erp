
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt
 */
package com.frescuratotal.erp;

import com.frescuratotal.erp.common.User;
import com.frescuratotal.erp.common.UserDAO;
import com.frescuratotal.erp.inventory.controller.InventoryController;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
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
        System.out.println("*****************************************************");
        System.out.println("   ERP PARA LA BODEGA DE ALIMENTOS - FRESCURA TOTAL");
        System.out.println("*****************************************************");

        try {
            User authenticatedUser = login(scanner, userDAO);

            if (authenticatedUser == null) {
                System.out.println("Hasta luego.");
                return;
            }

            System.out.println();
            System.out.println("[OK] Inicio de sesion exitoso.");
            System.out.println("Bienvenido/a: " + authenticatedUser.getName());
            System.out.println("Rol: " + authenticatedUser.getRoleName());

            boolean running = true;

            while (running) {
                try {
                    int option = readOption(scanner, authenticatedUser);
                    running = handleOption(option, scanner, authenticatedUser);

                } catch (NoSuchElementException e) {
                    running = false;

                } catch (SQLException e) {
                    System.out.println("[ERROR] Error de base de datos: "
                            + e.getMessage());
                }
            }

        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Entrada cerrada. Hasta luego.");

        } catch (SQLException e) {
            System.out.println("[ERROR] No se pudo conectar o consultar la base de datos: "
                    + e.getMessage());
        }

        System.out.println("Hasta luego.");
    }

    // ------------------------------------------------------------
    // INICIO DE SESION
    // ------------------------------------------------------------

    private static User login(Scanner scanner, UserDAO userDAO)
            throws SQLException {

        while (true) {

            System.out.println();
            System.out.println("==================== INICIAR SESION ====================");

            System.out.print("Correo electronico (0 para salir): ");

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String email = scanner.nextLine().trim();

            if ("0".equals(email)) {
                return null;
            }

            if (email.isEmpty()) {
                System.out.println("[ERROR] El correo es obligatorio.");
                continue;
            }

            System.out.print("Contrasena: ");

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String password = scanner.nextLine();

            if (password.trim().isEmpty()) {
                System.out.println("[ERROR] La contrasena es obligatoria.");
                continue;
            }

            User user = userDAO.authenticate(email, password);

            if (user != null) {
                return user;
            }

            System.out.println("[ERROR] Correo o contrasena incorrectos, "
                    + "o usuario inactivo.");
        }
    }

    // ------------------------------------------------------------
    // MENU PRINCIPAL SEGUN EL ROL
    // ------------------------------------------------------------

    private static int readOption(Scanner scanner, User user) {

        System.out.println();
        System.out.println("================== MENU PRINCIPAL ==================");
        System.out.println("Usuario: " + user.getName());
        System.out.println("Rol: " + user.getRoleName());
        System.out.println("-----------------------------------------------------");

        if (user.isAdmin()) {
            System.out.println(" 1. Inventarios y Calidad");
            System.out.println(" 2. Proveedores y Compras");
            System.out.println(" 3. Ventas y Facturacion");
            System.out.println(" 4. Logistica y Entregas");

        } else if (user.isInspector() || user.isOperator()) {
            System.out.println(" 1. Inventarios y Calidad");

        } else if (user.isSeller()) {
            System.out.println(" 3. Ventas y Facturacion");

        } else if (user.isLogistics()) {
            System.out.println(" 4. Logistica y Entregas");
        }

        System.out.println(" 0. Cerrar sesion");

        while (true) {
            System.out.print("Elija un modulo: ");

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            try {
                return Integer.parseInt(scanner.nextLine().trim());

            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Escriba un numero entero valido.");
            }
        }
    }

    // ------------------------------------------------------------
    // CONTROL DE ACCESO A MODULOS
    // ------------------------------------------------------------

    private static boolean handleOption(
            int option,
            Scanner scanner,
            User user) throws SQLException {

        if (!canAccessModule(option, user)) {
            System.out.println("[ERROR] Su rol no tiene permiso para acceder a ese modulo.");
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

            case 0:
                return false;

            default:
                System.out.println("[ERROR] Opcion no valida.");
        }

        return true;
    }

    private static boolean canAccessModule(int option, User user) {

        if (user == null) {
            return false;
        }

        if (option == 0) {
            return true;
        }

        if (user.isAdmin()) {
            return option >= 1 && option <= 4;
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
    // MENSAJES
    // ------------------------------------------------------------

    private static void showNotAvailable(String moduleName) {
        System.out.println("[INFO] El modulo de " + moduleName
                + " todavia no esta disponible en esta version.");
    }
}

