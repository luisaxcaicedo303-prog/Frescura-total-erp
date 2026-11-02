

package com.frescuratotal.erp.users.view;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.users.model.User;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Presenta las opciones y la informacion de administracion de usuarios.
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

    // Muestra el encabezado de la vista.
    private void showTitle(String title) {
        System.out.println();
        System.out.println(LINE);
        System.out.println("                 " + title);
        System.out.println(LINE);
    }

    // Muestra el menu principal de administracion de usuarios.
    public void showMenu() {
        showTitle("ADMINISTRACION DE USUARIOS");

        System.out.println("1. Registrar empleado");
        System.out.println("2. Listar usuarios");
        System.out.println("3. Buscar usuario por correo");
        System.out.println("4. Cambiar rol de usuario");
        System.out.println("5. Activar cuenta");
        System.out.println("6. Desactivar cuenta");
        System.out.println("0. Volver al menu principal");
        System.out.println(LINE);
    }

    // Solicita una opcion del menu.
    public int readOption() {
        return readInt("Seleccione una opcion: ");
    }

    // Solicita el nombre del empleado.
    public String readName() {
        System.out.print("Nombre completo: ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine().trim();
    }

    // Solicita el correo electronico.
    public String readEmail() {
        System.out.print("Correo electronico: ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine().trim();
    }

    // Solicita la contrasena del empleado.
    public String readPassword() {
        System.out.print("Contrasena: ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine();
    }

    // Solicita el ID de un usuario.
    public int readUserId() {
        return readInt("ID del usuario: ");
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

        return readInt("Seleccione el ID del rol: ");
    }

    // Solicita el correo para buscar un usuario.
    public String readSearchEmail() {
        System.out.print("Correo del usuario que desea buscar: ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine().trim();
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

        System.out.print(message + " (S/N): ");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        String answer = scanner.nextLine().trim();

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

    // Lee un numero entero y controla entradas incorrectas.
    private int readInt(String message) {

        while (true) {

            System.out.print(message);

            if (!scanner.hasNextLine()) {
                throw new NoSuchElementException("Entrada cerrada.");
            }

            String value = scanner.nextLine().trim();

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
