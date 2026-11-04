

package com.frescuratotal.erp.users.service;

import com.frescuratotal.erp.users.model.User;
import com.frescuratotal.erp.users.dao.UserDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * PROCESO: Maneja las reglas de usuarios: revisa nombre, correo y clave
 * segura, evita correos repetidos y no deja al sistema sin administrador.
 *
 * @author LUISA CAICEDO
 */
public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        this(new UserDAO());
    }

    // el DAO llega desde afuera para poder probar con datos simulados
    public UserService(UserDAO userDAO) {
        this.userDAO = java.util.Objects.requireNonNull(userDAO);
    }

    // Valida las credenciales y devuelve el usuario si son correctas.
    public User authenticate(String email, String password)
            throws SQLException {

        return userDAO.authenticate(email, password);
    }

    // Consulta todos los usuarios registrados.
    public List<User> findAllUsers() throws SQLException {
        return userDAO.findAll();
    }

    // Busca un usuario por su correo electronico.
    public User findUserByEmail(String email) throws SQLException {

        validateEmail(email);

        return userDAO.findByEmail(email.trim());
    }

    // Consulta los roles disponibles en el sistema.
    public Map<Integer, String> findAllRoles() throws SQLException {
        return userDAO.findAllRoles();
    }

    // Registra un nuevo empleado.
    public int createUser(
            String name,
            String email,
            String password,
            int roleId) throws SQLException {

        validateName(name);
        validateEmail(email);
        validatePassword(password);

        if (roleId <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un rol valido."
            );
        }

        if (userDAO.emailExists(email.trim())) {
            throw new IllegalArgumentException(
                    "Ya existe un usuario registrado con ese correo."
            );
        }

        return userDAO.create(
                name.trim(),
                email.trim(),
                password,
                roleId
        );
    }

    // Cambia el rol de un usuario activo.
    public void changeUserRole(
            int userId,
            int newRoleId) throws SQLException {

        if (userId <= 0 || newRoleId <= 0) {
            throw new IllegalArgumentException(
                    "Los datos del usuario y del rol deben ser validos."
            );
        }

        User user = userDAO.findActiveById(userId);

        if (user == null) {
            throw new IllegalArgumentException(
                    "No se encontro un usuario activo con ese ID."
            );
        }

        int administratorRoleId =
                userDAO.findRoleIdByName(User.ROLE_ADMINISTRATOR);

        if (user.isAdmin()
                && newRoleId != administratorRoleId
                && userDAO.countActiveAdministrators() <= 1) {

            throw new IllegalStateException(
                    "No se puede cambiar el rol del ultimo administrador activo."
            );
        }

        if (!userDAO.updateRole(userId, newRoleId)) {
            throw new IllegalStateException(
                    "No fue posible actualizar el rol del usuario."
            );
        }
    }

    // Activa o desactiva la cuenta de un usuario.
    public void updateUserStatus(
            int userId,
            boolean active) throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del usuario debe ser valido."
            );
        }

        // Busca al usuario entre todos los registros,
        // incluyendo las cuentas inactivas.
        User user = findUserById(userId);

        if (user == null) {
            throw new IllegalArgumentException(
                    "No se encontro el usuario solicitado."
            );
        }

        if (user.isActive() == active) {
            throw new IllegalArgumentException(
                    active
                            ? "El usuario ya se encuentra activo."
                            : "El usuario ya se encuentra inactivo."
            );
        }

        // Impide desactivar la ultima cuenta administradora activa.
        if (!active && user.isAdmin()
                && userDAO.countActiveAdministrators() <= 1) {

            throw new IllegalStateException(
                    "No se puede desactivar el ultimo administrador activo."
            );
        }

        if (!userDAO.updateStatus(userId, active)) {
            throw new IllegalStateException(
                    "No fue posible actualizar el estado del usuario."
            );
        }
    }

    // Busca un usuario por su ID, sin importar si esta activo o inactivo.
    private User findUserById(int userId) throws SQLException {

        List<User> users = userDAO.findAll();

        for (User user : users) {
            if (user.getId() == userId) {
                return user;
            }
        }

        return null;
    }

    // Valida el nombre del usuario.
    private void validateName(String name) {

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del usuario es obligatorio."
            );
        }

        if (name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 100 caracteres."
            );
        }
    }

    // Valida el formato basico del correo electronico.
    private void validateEmail(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El correo electronico es obligatorio."
            );
        }

        String normalizedEmail = email.trim();

        if (normalizedEmail.length() > 100
                || !normalizedEmail.matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new IllegalArgumentException(
                    "El correo electronico no tiene un formato valido."
            );
        }
    }

    // Valida la contrasena antes de almacenarla.
    private void validatePassword(String password) {

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "La contrasena debe tener al menos 8 caracteres."
            );
        }

        if (password.getBytes(
                java.nio.charset.StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "La contrasena no puede superar los 72 bytes."
            );
        }
    }
}
