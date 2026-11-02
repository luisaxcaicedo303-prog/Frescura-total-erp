
package com.frescuratotal.erp.controller;

/*
 * Este controlador manejará las acciones de administración de usuarios 
 * y delegará las validaciones al UserService.
 */

/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.common.User;
import com.frescuratotal.erp.service.UserService;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Controla las operaciones de administracion de usuarios.
 */
public class UserController {

    private final UserService userService;

    public UserController() {
        this.userService = new UserService();
    }

    // Consulta y muestra todos los usuarios registrados.
    public List<User> getAllUsers() throws SQLException {
        return userService.findAllUsers();
    }

    // Busca un usuario por su correo electronico.
    public User getUserByEmail(String email) throws SQLException {
        return userService.findUserByEmail(email);
    }

    // Consulta los roles disponibles.
    public Map<Integer, String> getAllRoles() throws SQLException {
        return userService.findAllRoles();
    }

    // Registra un nuevo empleado.
    public int registerUser(
            String name,
            String email,
            String password,
            int roleId) throws SQLException {

        return userService.createUser(
                name,
                email,
                password,
                roleId
        );
    }

    // Cambia el rol de un usuario.
    public void changeUserRole(
            int userId,
            int newRoleId) throws SQLException {

        userService.changeUserRole(userId, newRoleId);
    }

    // Activa o desactiva una cuenta.
    public void changeUserStatus(
            int userId,
            boolean active) throws SQLException {

        userService.updateUserStatus(userId, active);
    }
}

