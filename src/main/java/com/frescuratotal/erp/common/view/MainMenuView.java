

package com.frescuratotal.erp.common.view;

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.users.model.User;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * PROCESO: Muestra las pantallas del menu principal: bienvenida, opciones
 * segun el rol, alertas de vencimiento y mensajes de despedida.
 *
 * @author LUISA CAICEDO
 */
public class MainMenuView {

    private final Scanner scanner;

    public MainMenuView(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException(
                    "El Scanner no puede ser null.");
        }

        this.scanner = scanner;
    }

    // Limpia la pantalla de la consola.
    public void clearConsole() {

        if (System.console() != null) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        } else {
            // Alternativa para la ventana Output de NetBeans.
            for (int i = 0; i < 60; i++) {
                System.out.println();
            }
        }
    }

    // Espera que el usuario presione ENTER.
    public void pause() {
        System.out.println();
        System.out.print("  Presione ENTER para continuar...");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        scanner.nextLine();
    }

    // Cuadro de bienvenida.
    public void showWelcome() {
        System.out.println();
        ConsoleBox.title("FRESCURA TOTAL",
                "SISTEMA DE GESTION ERP",
                "",
                "ERP PARA LA BODEGA DE ALIMENTOS");
    }

    // Saludo despues de iniciar sesion.
    public void showLoginSuccess(User user) {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("INICIO DE SESION EXITOSO");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.field("Bienvenido/a", user.getName());
        ConsoleBox.field("Rol", user.getRoleName());
        ConsoleBox.bottom();
    }

    // Menu segun el rol y lectura de la opcion.
    public int readOption(User user) {

        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("MENU PRINCIPAL");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered("INFORMACION DE SESION");
        ConsoleBox.divider();
        ConsoleBox.field("Usuario", user.getName());
        ConsoleBox.field("Rol", user.getRoleName());
        ConsoleBox.divider();
        ConsoleBox.centered("MODULOS DISPONIBLES");
        ConsoleBox.divider();

        if (user.isAdmin()) {
            ConsoleBox.left("[1]  Inventarios y Calidad");
            ConsoleBox.left("[2]  Proveedores y Compras");
            ConsoleBox.left("[3]  Ventas y Facturacion");
            ConsoleBox.left("[4]  Logistica y Entregas");
            ConsoleBox.left("[5]  Administracion de Usuarios");

        } else if (user.isInspector()) {
            ConsoleBox.left("[1]  Inventarios y Calidad");

        } else if (user.isOperator()) {
            ConsoleBox.left("[1]  Inventarios y Calidad");
            ConsoleBox.left("[2]  Proveedores y Compras");

        } else if (user.isSeller()) {
            ConsoleBox.left("[3]  Ventas y Facturacion");

        } else if (user.isLogistics()) {
            ConsoleBox.left("[4]  Logistica y Entregas");
        }

        ConsoleBox.divider();
        ConsoleBox.left("[0]  Cerrar sesion");
        ConsoleBox.bottom();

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

    // Alertas de lotes por vencer y vencidos.
    public void showAlerts(int nearExpiry, int expired) {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("ALERTAS DE INVENTARIO");
        ConsoleBox.empty();
        ConsoleBox.divider();

        if (nearExpiry > 0) {
            ConsoleBox.left("[!] Lotes proximos a vencer (7 dias o menos): "
                    + nearExpiry);
        }

        if (expired > 0) {
            ConsoleBox.left("[!] Lotes vencidos pendientes de baja: "
                    + expired);
        }

        ConsoleBox.bottom();
    }

    // Resultado del proceso diario de vencimientos.
    public void showExpirationUpdate(List<Lot> changed) {

        if (changed.isEmpty()) {
            System.out.println("[INFO] Proceso diario de vencimientos: "
                    + "ningun lote cambio de estado.");
            return;
        }

        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("ACTUALIZACION DE VENCIMIENTOS");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.left("Lotes que cambiaron de estado: " + changed.size());

        for (Lot lot : changed) {
            ConsoleBox.left("- " + lot.getLotNumber()
                    + " -> " + lot.getStatus());
        }

        ConsoleBox.bottom();
    }

    // Modulo que todavia no existe.
    public void showNotAvailable(String moduleName) {
        System.out.println("[INFO] El modulo de " + moduleName
                + " todavia no esta disponible en esta version.");
    }

    public void showError(String message) {
        System.out.println();
        System.out.println("  [ERROR] " + message);
    }

    // Despedida cuando no se inicio sesion.
    public void showShortGoodbye() {
        System.out.println();
        System.out.println("  Gracias por utilizar FRESCURA TOTAL.");
        System.out.println("  Hasta luego.");
    }

    // La entrada se cerro de golpe.
    public void showInputClosed() {
        System.out.println();
        System.out.println("  Entrada cerrada. Hasta luego.");
    }

    // Cuadro final al cerrar sesion.
    public void showSessionEnd() {
        System.out.println();
        ConsoleBox.title("SESION FINALIZADA",
                "",
                "Gracias por utilizar FRESCURA TOTAL");
    }
}
