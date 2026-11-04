
package com.frescuratotal.erp.users.view;

import com.frescuratotal.erp.common.view.ConsoleScreen;
import com.frescuratotal.erp.common.view.ConsoleBox;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * PROCESO: Muestra la pantalla de inicio de sesion y lee el correo y la
 * clave.
 *
 * @author LUISA CAICEDO
 */
public class LoginView {

    private final Scanner scanner;

    public LoginView(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException(
                    "El Scanner no puede ser null.");
        }

        this.scanner = scanner;
    }

    // Limpia la pantalla antes de mostrar el inicio de sesion.
    public void clearConsole() {
        ConsoleScreen.clear();
    }

    // Espera que el usuario presione ENTER.
    public void pause() {
        ConsoleScreen.pause(scanner);
    }

    // cuadro de inicio de sesion
    public void showLoginBox() {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("INICIAR SESION");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.empty();
        ConsoleBox.centered("Ingrese sus credenciales para acceder al sistema.");
        ConsoleBox.empty();
        ConsoleBox.bottom();
        System.out.println();
    }

    // pide el correo (0 para salir)
    public String readEmail() {
        return ConsoleScreen.readLine(scanner, "  Correo electronico (0 para salir): ");
    }

    // pide la contrasena sin mostrarla si hay consola real
    public String readPassword() {

        java.io.Console console = System.console();

        if (console != null) {
            char[] chars = console.readPassword("  Contrasena: ");

            if (chars == null) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String password = new String(chars);
            Arrays.fill(chars, ' ');

            return password;
        }

        return ConsoleScreen.readRawLine(scanner, "  Contrasena: ");
    }

    public void showError(String message) {
        System.out.println();
        System.out.println("  [ERROR] " + message);
    }
}
