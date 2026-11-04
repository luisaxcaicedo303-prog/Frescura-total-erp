

package com.frescuratotal.erp.users.view;

import com.frescuratotal.erp.common.view.ConsoleBox;
import com.frescuratotal.erp.common.view.ConsoleScreen;
import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.users.model.User;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * PROCESO: Muestra el menu de usuarios y las listas y fichas de usuarios.
 *
 * @author LUISA CAICEDO
 */
public class UserConsoleView {

    private static final String LINE =
            "==============================================================";

    private final Scanner scanner;

    public UserConsoleView(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException(
                    "El Scanner no puede ser null."
            );
        }

        this.scanner = scanner;
    }

    // Limpia la pantalla de la consola.
    public void clearConsole() {
        ConsoleScreen.clear();
    }

    // Espera que el usuario presione ENTER.
    public void pause() {
        ConsoleScreen.pause(scanner);
    }

    // Muestra el encabezado de la vista.
    private void showTitle(String title) {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("ADMINISTRACION DE USUARIOS");
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.bottom();
    }

    // Muestra el menu principal de administracion de usuarios.
    public void showMenu() {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("ADMINISTRACION DE USUARIOS");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.left("[1]  Registrar empleado");
        ConsoleBox.left("[2]  Listar usuarios");
        ConsoleBox.left("[3]  Buscar usuario por correo");
        ConsoleBox.left("[4]  Cambiar rol de usuario");
        ConsoleBox.left("[5]  Activar cuenta");
        ConsoleBox.left("[6]  Desactivar cuenta");
        ConsoleBox.empty();
        ConsoleBox.left("[0]  Volver al menu principal");
        ConsoleBox.bottom();
    }

    // Solicita una opcion del menu.
    public int readOption() {
        return readInt("Seleccione una opcion: ");
    }

    // Solicita el nombre del empleado.
    public String readName() {
        return readTextOrCancel("Nombre completo", true);
    }

    // Solicita el correo electronico.
    public String readEmail() {
        return readTextOrCancel("Correo electronico", true);
    }

    // Solicita la contrasena del empleado.
    public String readPassword() {
        return readTextOrCancel("Contrasena", false);
    }

    // Solicita el ID de un usuario.
    public int readUserId() {
        return readIntOrCancel("ID del usuario");
    }

    // Muestra los roles disponibles y solicita uno.
    public int readRoleId(Map<Integer, String> roles) {

        showTitle("ROLES DISPONIBLES");

        if (roles == null || roles.isEmpty()) {
            System.out.println("No hay roles disponibles.");
            return -1;
        }

        roles.forEach((id, name) ->
                System.out.println(id + ". " + name)
        );

        return readIntOrCancel("Seleccione el ID del rol");
    }

    // Solicita el correo para buscar un usuario.
    public String readSearchEmail() {
        return readTextOrCancel("Correo del usuario que desea buscar", true);
    }

    // Muestra la informacion de un usuario.
    public void showUser(User user) {

        showTitle("INFORMACION DEL USUARIO");

        if (user == null) {
            System.out.println("No se encontro el usuario.");
            return;
        }

        System.out.println("ID: " + user.getId());
        System.out.println("Nombre: " + user.getName());
        System.out.println("Correo: " + user.getEmail());
        System.out.println("Rol: " + user.getRoleName());
        System.out.println(
                "Estado: " + (user.isActive() ? "Activo" : "Inactivo")
        );
    }

    // Muestra el listado completo de usuarios.
    public void showUsers(List<User> users) {

        showTitle("LISTADO DE USUARIOS");

        if (users == null || users.isEmpty()) {
            System.out.println("No hay usuarios registrados.");
            return;
        }

        System.out.printf(
                "%-6s %-25s %-30s %-15s %-12s%n",
                "ID", "NOMBRE", "CORREO", "ROL", "ESTADO"
        );

        System.out.println(LINE);

        for (User user : users) {

            System.out.printf(
                    "%-6d %-25s %-30s %-15s %-12s%n",
                    user.getId(),
                    shorten(user.getName(), 25),
                    shorten(user.getEmail(), 30),
                    shorten(user.getRoleName(), 15),
                    user.isActive() ? "Activo" : "Inactivo"
            );
        }

        System.out.println(LINE);
    }

    // Solicita confirmacion antes de realizar una operacion.
    public boolean confirm(String message) {

        String answer = ConsoleScreen.readLine(scanner, message + " (S/N): ");

        return answer.equalsIgnoreCase("S");
    }

    // Muestra un mensaje de operacion exitosa.
    public void showSuccess(String message) {
        System.out.println();
        System.out.println("[EXITO] " + message);
    }

    // Muestra un mensaje informativo.
    public void showMessage(String message) {
        System.out.println(message);
    }

    // Muestra un mensaje de error.
    public void showError(String message) {
        System.out.println();
        System.out.println("[ERROR] " + message);
    }

    // Recuerda que en cualquier dato se puede escribir 0 para regresar.
    public void showReturnHint() {
        System.out.println("Escriba 0 en cualquier dato para volver al menu de usuarios.");
        System.out.println();
    }

    // Lee un texto. Si la persona escribe 0 se cancela la operacion.
    private String readTextOrCancel(String prompt, boolean trim) {
        String value = ConsoleScreen.readRawLine(scanner, prompt + " (0 para volver): ");

        if ("0".equals(value.trim())) {
            throw new OperationCancelledException();
        }

        return trim ? value.trim() : value;
    }

    // Lee un numero entero. Si la persona escribe 0 se cancela la operacion.
    private int readIntOrCancel(String prompt) {
        int value = readInt(prompt + " (0 para volver): ");

        if (value == 0) {
            throw new OperationCancelledException();
        }

        return value;
    }

    // Lee un numero entero y controla entradas incorrectas.
    private int readInt(String message) {

        while (true) {

            String value = ConsoleScreen.readLine(scanner, message);

            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                System.out.println(
                        "Entrada no valida. Escriba un numero entero."
                );
            }
        }
    }

    // Acorta textos largos para conservar el formato de las tablas.
    private String shorten(String value, int maxLength) {

        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength - 3) + "...";
    }
}
