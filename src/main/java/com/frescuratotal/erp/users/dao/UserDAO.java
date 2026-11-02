

package com.frescuratotal.erp.users.dao;

/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.users.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Gestiona las consultas, autenticacion y administracion de usuarios.
 * Los usuarios inactivos no pueden iniciar sesion.
 */
public class UserDAO {

    private static final String SELECT_WITH_ROLE =
            "SELECT u.id_usuario, u.nombre, u.correo, "
            + "r.nombre_rol, u.estado "
            + "FROM usuarios u "
            + "INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE u.id_usuario = ? AND u.estado = TRUE";

    private static final String SELECT_BY_EMAIL =
            "SELECT u.id_usuario, u.nombre, u.correo, "
            + "u.contrasena, r.nombre_rol, u.estado "
            + "FROM usuarios u "
            + "INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE LOWER(u.correo) = LOWER(?) AND u.estado = TRUE";

    private static final String SELECT_ALL_USERS =
            "SELECT u.id_usuario, u.nombre, u.correo, "
            + "r.nombre_rol, u.estado "
            + "FROM usuarios u "
            + "INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "ORDER BY u.id_usuario";

    private static final String SELECT_USER_BY_EMAIL =
            "SELECT u.id_usuario, u.nombre, u.correo, "
            + "r.nombre_rol, u.estado "
            + "FROM usuarios u "
            + "INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE LOWER(u.correo) = LOWER(?)";

    // ------------------------------------------------------------
    // AUTENTICACION Y CONSULTAS DE USUARIOS
    // ------------------------------------------------------------

    // Busca un usuario activo por su ID.
    public User findActiveById(int id) throws SQLException {

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            return findActiveById(connection, id);
        }
    }

    // Realiza la busqueda utilizando una conexion existente.
    public User findActiveById(Connection connection, int id)
            throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException(
                    "La conexion no puede ser null."
            );
        }

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "El ID del usuario debe ser valido."
            );
        }

        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_WITH_ROLE)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    // Autentica un usuario activo mediante su correo y contrasena.
    public User authenticate(String email, String password)
            throws SQLException {

        if (email == null || email.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return null;
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_EMAIL)) {

            statement.setString(1, email.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    String passwordHash =
                            resultSet.getString("contrasena");

                    if (passwordHash != null
                            && BCrypt.checkpw(password, passwordHash)) {

                        return mapUser(resultSet);
                    }
                }
            }
        }

        return null;
    }

    // ------------------------------------------------------------
    // ADMINISTRACION DE USUARIOS
    // ------------------------------------------------------------

    // Consulta todos los usuarios, activos e inactivos.
    public List<User> findAll() throws SQLException {

        List<User> users = new ArrayList<>();

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(SELECT_ALL_USERS);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        }

        return users;
    }

    // Busca un usuario por su correo, independientemente de su estado.
    public User findByEmail(String email) throws SQLException {

        if (email == null || email.trim().isEmpty()) {
            return null;
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(SELECT_USER_BY_EMAIL)) {

            statement.setString(1, email.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    // Comprueba si un correo ya se encuentra registrado.
    public boolean emailExists(String email) throws SQLException {

        if (email == null || email.trim().isEmpty()) {
            return false;
        }

        String sql =
                "SELECT COUNT(*) FROM usuarios "
                + "WHERE LOWER(correo) = LOWER(?)";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setString(1, email.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Consulta todos los roles disponibles en el sistema.
    public Map<Integer, String> findAllRoles() throws SQLException {

        Map<Integer, String> roles = new LinkedHashMap<>();

        String sql =
                "SELECT id_rol, nombre_rol "
                + "FROM roles ORDER BY id_rol";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                roles.put(
                        resultSet.getInt("id_rol"),
                        resultSet.getString("nombre_rol")
                );
            }
        }

        return roles;
    }

    // Busca el identificador de un rol a partir de su nombre.
    public int findRoleIdByName(String roleName) throws SQLException {

        if (roleName == null || roleName.trim().isEmpty()) {
            return -1;
        }

        String sql =
                "SELECT id_rol FROM roles "
                + "WHERE LOWER(nombre_rol) = LOWER(?)";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setString(1, roleName.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt("id_rol");
                }
            }
        }

        return -1;
    }

    // Registra un usuario nuevo y almacena su contrasena con BCrypt.
    public int create(
            String name,
            String email,
            String password,
            int roleId) throws SQLException {

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del usuario es obligatorio."
            );
        }

        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El correo electronico es obligatorio."
            );
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "La contrasena es obligatoria."
            );
        }

        if (roleId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del rol debe ser valido."
            );
        }

        String passwordHash =
                BCrypt.hashpw(password, BCrypt.gensalt(12));

        String sql =
                "INSERT INTO usuarios "
                + "(nombre, correo, contrasena, id_rol, estado) "
                + "VALUES (?, ?, ?, ?, TRUE)";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                )) {

            statement.setString(1, name.trim());
            statement.setString(2, email.trim());
            statement.setString(3, passwordHash);
            statement.setInt(4, roleId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException(
                        "No fue posible registrar el usuario."
                );
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException(
                "El usuario fue registrado, pero no se pudo obtener su ID."
        );
    }

    // Actualiza el rol asignado a un usuario.
    public boolean updateRole(int userId, int roleId)
            throws SQLException {

        if (userId <= 0 || roleId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del usuario y del rol deben ser validos."
            );
        }

        String sql =
                "UPDATE usuarios SET id_rol = ? "
                + "WHERE id_usuario = ?";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setInt(1, roleId);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        }
    }

    // Activa o desactiva la cuenta de un usuario.
    public boolean updateStatus(int userId, boolean active)
            throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del usuario debe ser valido."
            );
        }

        String sql =
                "UPDATE usuarios SET estado = ? "
                + "WHERE id_usuario = ?";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        }
    }

    // Cuenta los usuarios activos que tienen el rol de administrador.
    public int countActiveAdministrators() throws SQLException {

        String sql =
                "SELECT COUNT(*) "
                + "FROM usuarios u "
                + "INNER JOIN roles r ON u.id_rol = r.id_rol "
                + "WHERE u.estado = TRUE "
                + "AND LOWER(r.nombre_rol) = LOWER(?)";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setString(
                    1,
                    User.ROLE_ADMINISTRATOR
            );

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }

        return 0;
    }

    // ------------------------------------------------------------
    // CONVERSION DE RESULTADOS
    // ------------------------------------------------------------

    // Convierte el resultado de una consulta en un objeto User.
    private User mapUser(ResultSet resultSet) throws SQLException {

        User user = new User();

        user.setId(resultSet.getInt("id_usuario"));
        user.setName(resultSet.getString("nombre"));
        user.setEmail(resultSet.getString("correo"));
        user.setRoleName(resultSet.getString("nombre_rol"));
        user.setActive(resultSet.getBoolean("estado"));

        return user;
    }
}
