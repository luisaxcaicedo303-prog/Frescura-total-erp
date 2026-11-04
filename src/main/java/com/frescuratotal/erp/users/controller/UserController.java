
package com.frescuratotal.erp.users.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.users.service.UserService;
import com.frescuratotal.erp.users.view.UserConsoleView;
import java.sql.SQLException;

/**
 * PROCESO: Maneja el menu de usuarios: buscar, registrar, cambiar el rol y
 * activar o desactivar usuarios.
 *
 * @author LUISA CAICEDO
 */
public class UserController {

    private final UserConsoleView view;
    private final UserService userService;

    // uso normal: crea su propio service
    public UserController(UserConsoleView view) {
        this(view, new UserService());
    }

    // el service llega de afuera para facilitar las pruebas
    public UserController(UserConsoleView view, UserService userService) {
        this.view = view;
        this.userService = userService;
    }

    // ciclo del menu de usuarios
    public void start() {

        boolean running = true;

        while (running) {

            view.clearConsole();
            view.showMenu();

            int option = view.readOption();

            if (option == 0) {
                running = false;
                continue;
            }

            view.clearConsole();

            try {
                if (option >= 1 && option <= 6 && option != 2) {
                    view.showReturnHint();
                }

                switch (option) {
                    case 1 -> registerUser();
                    case 2 -> view.showUsers(userService.findAllUsers());
                    case 3 -> searchUser();
                    case 4 -> changeUserRole();
                    case 5 -> changeUserStatus(true);
                    case 6 -> changeUserStatus(false);
                    default -> view.showError("Opcion no valida.");
                }

            } catch (OperationCancelledException e) {
                view.showMessage("Operacion cancelada. Regresando al menu de usuarios.");

            } catch (IllegalArgumentException | IllegalStateException e) {
                view.showError(e.getMessage());

            } catch (SQLException e) {
                view.showError("Error al consultar la base de datos: "
                        + e.getMessage());
            }

            view.pause();
        }

        view.clearConsole();
        view.showMessage("Regresando al menu principal.");
        view.pause();
    }

    // busca un usuario por correo
    private void searchUser() throws SQLException {
        String email = view.readSearchEmail();
        view.showUser(userService.findUserByEmail(email));
    }

    // registra un empleado nuevo
    private void registerUser() throws SQLException {

        System.out.println();
        System.out.println("------------- REGISTRAR EMPLEADO -------------");

        String name = view.readName();
        String email = view.readEmail();
        String password = view.readPassword();

        int roleId = view.readRoleId(userService.findAllRoles());

        if (roleId <= 0) {
            view.showError("Debe seleccionar un rol valido.");
            return;
        }

        if (!view.confirm("Confirma el registro del empleado?")) {
            view.showMessage("Registro cancelado.");
            return;
        }

        int userId = userService.createUser(name, email, password, roleId);

        view.showSuccess("Empleado registrado correctamente. ID: " + userId);
    }

    // cambia el rol de un usuario
    private void changeUserRole() throws SQLException {

        System.out.println();
        System.out.println("------------- CAMBIAR ROL -------------");

        int userId = view.readUserId();

        int roleId = view.readRoleId(userService.findAllRoles());

        if (roleId <= 0) {
            view.showError("Debe seleccionar un rol valido.");
            return;
        }

        if (!view.confirm("Confirma el cambio de rol?")) {
            view.showMessage("Operacion cancelada.");
            return;
        }

        userService.changeUserRole(userId, roleId);

        view.showSuccess("Rol actualizado correctamente.");
    }

    // activa o desactiva la cuenta de un usuario
    private void changeUserStatus(boolean active) throws SQLException {

        System.out.println();
        System.out.println(active
                ? "------------- ACTIVAR CUENTA -------------"
                : "------------- DESACTIVAR CUENTA -------------");

        int userId = view.readUserId();

        String question = active
                ? "Confirma la activacion de la cuenta?"
                : "Confirma la desactivacion de la cuenta?";

        if (!view.confirm(question)) {
            view.showMessage("Operacion cancelada.");
            return;
        }

        userService.updateUserStatus(userId, active);

        view.showSuccess(active
                ? "Cuenta activada correctamente."
                : "Cuenta desactivada correctamente.");
    }
}
