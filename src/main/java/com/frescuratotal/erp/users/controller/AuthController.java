
package com.frescuratotal.erp.users.controller;

import com.frescuratotal.erp.users.model.User;
import com.frescuratotal.erp.users.service.UserService;
import com.frescuratotal.erp.users.view.LoginView;
import java.sql.SQLException;

/**
 * PROCESO: Maneja el inicio de sesion: pide correo y clave, permite varios
 * intentos y devuelve el usuario que logro entrar.
 *
 * @author LUISA CAICEDO
 */
public class AuthController {

    private static final int MAX_ATTEMPTS = 5;

    private final LoginView view;
    private final UserService userService;

    public AuthController(LoginView view, UserService userService) {
        this.view = view;
        this.userService = userService;
    }

    // devuelve el usuario o vacio si sale o se pasa de intentos
    public User login() throws SQLException {

        int failedAttempts = 0;

        while (true) {

            view.clearConsole();
            view.showLoginBox();

            String email = view.readEmail();

            if ("0".equals(email)) {
                return null;
            }

            if (email.isEmpty()) {
                view.showError("El correo es obligatorio.");
                view.pause();
                continue;
            }

            String password = view.readPassword();

            if (password.trim().isEmpty()) {
                view.showError("La contrasena es obligatoria.");
                view.pause();
                continue;
            }

            User user = userService.authenticate(email, password);

            if (user != null) {
                return user;
            }

            view.showError("Correo o contrasena incorrectos "
                    + "o usuario inactivo.");

            failedAttempts++;

            if (failedAttempts >= MAX_ATTEMPTS) {
                view.showError("Demasiados intentos fallidos. "
                        + "Intente de nuevo mas tarde.");
                view.pause();
                return null;
            }

            view.pause();
        }
    }
}
