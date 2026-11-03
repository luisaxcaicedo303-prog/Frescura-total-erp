package com.frescuratotal.erp.suppliers.view;

import com.frescuratotal.erp.common.view.ConsoleBox;
import com.frescuratotal.erp.suppliers.model.Supplier;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Muestra los menus y las fichas de proveedores del modulo de
 * Proveedores y Compras.
 *
 * @author LUISA CAICEDO
 */
public class SupplierConsoleView {

    private static final int TABLE_WIDTH = 78;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Scanner scanner;

    public SupplierConsoleView(Scanner scanner) {
        this.scanner = Objects.requireNonNull(scanner,
                "El Scanner no puede ser null.");
    }

    // ------------------------------------------------------------ pantalla

    // Limpia la pantalla (en NetBeans desplaza el contenido anterior).
    public void clearConsole() {
        if (System.console() != null) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        } else {
            for (int i = 0; i < 60; i++) {
                System.out.println();
            }
        }
    }

    // Espera ENTER para que el usuario alcance a leer el resultado.
    public void pause() {
        System.out.println();
        System.out.print("  Presione ENTER para continuar...");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        scanner.nextLine();
    }

    // Muestra un mensaje y devuelve lo que escribe el usuario.
    public String readLine(String prompt) {
        System.out.print(prompt);

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine().trim();
    }

    // ------------------------------------------------------------ menus

    // Dibuja un menu numerado con la opcion 0 para volver.
    public void showMenu(String title, List<String> options, String backLabel) {
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("PROVEEDORES Y COMPRAS");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.divider();

        for (int i = 0; i < options.size(); i++) {
            ConsoleBox.left("[" + (i + 1) + "]  " + options.get(i));
        }

        ConsoleBox.empty();
        ConsoleBox.left("[0]  " + backLabel);
        ConsoleBox.bottom();
    }

    // Cuadro de titulo que se muestra al empezar una operacion.
    public void showTitle(String title) {
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("PROVEEDORES Y COMPRAS");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.bottom();
        System.out.println();
    }

    // ------------------------------------------------------------ proveedores

    // Lista compacta: una linea por proveedor.
    public void showSuppliers(List<Supplier> suppliers) {
        if (suppliers == null || suppliers.isEmpty()) {
            showMessage("No se encontraron proveedores.");
            return;
        }

        System.out.println(String.format("%-4s %-32s %-14s %-12s %s",
                "ID", "NOMBRE", "NIT", "TELEFONO", "ESTADO"));
        System.out.println("-".repeat(TABLE_WIDTH));

        for (Supplier supplier : suppliers) {
            System.out.println(String.format("%-4d %-32s %-14s %-12s %s",
                    supplier.getId(),
                    cut(supplier.getName(), 32),
                    valueOrDash(supplier.getNit()),
                    valueOrDash(supplier.getPhone()),
                    supplier.isActive() ? "Activo" : "Inactivo"));
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + suppliers.size() + " proveedor(es).");
    }

    // Perfil completo de un proveedor.
    public void showSupplier(Supplier supplier) {
        if (supplier == null) {
            showMessage("No se encontro el proveedor.");
            return;
        }

        printField("ID", String.valueOf(supplier.getId()));
        printField("Nombre", supplier.getName());
        printField("NIT", supplier.getNit());
        printField("Contacto", supplier.getContactPerson());
        printField("Correo", supplier.getEmail());
        printField("Telefono", supplier.getPhone());
        printField("Direccion", supplier.getAddress());
        printField("Estado", supplier.isActive() ? "Activo" : "Inactivo");
        printField("Registrado", supplier.getRegistrationDate() == null
                ? null
                : supplier.getRegistrationDate().format(DATE_FORMAT));
    }

    // Titulo corto para separar las partes de una pantalla larga.
    public void showSection(String title) {
        System.out.println();
        System.out.println(title);
        System.out.println("-".repeat(title.length()));
    }

    // ------------------------------------------------------------ mensajes

    public void showMessage(String message) {
        System.out.println(message);
    }

    public void showSuccess(String message) {
        System.out.println("[OK] " + message);
    }

    public void showError(String message) {
        System.out.println("[ERROR] " + message);
    }

    // ------------------------------------------------------------ utilidades

    private void printField(String label, String value) {
        System.out.println(String.format("  %-12s %s", label + ":", valueOrDash(value)));
    }

    private String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String cut(String text, int max) {
        String value = valueOrDash(text);
        return value.length() > max ? value.substring(0, max - 2) + ".." : value;
    }
}
