
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.common.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.mindrot.jbcrypt.BCrypt;


/**
 * Gestiona las consultas de usuarios y su autenticacion.
 * Los usuarios inactivos no pueden iniciar sesion.
 */
public class UserDAO {

    private static final String SELECT_WITH_ROLE =
            "SELECT u.id_usuario, u.nombre, u.correo, r.nombre_rol "
            + "FROM usuarios u INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE u.id_usuario = ? AND u.estado = TRUE";

    private static final String SELECT_BY_EMAIL =
            "SELECT u.id_usuario, u.nombre, u.correo, "
            + "u.contrasena, r.nombre_rol "
            + "FROM usuarios u "
            + "INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE LOWER(u.correo) = LOWER(?) AND u.estado = TRUE";

    // Busca un usuario activo por su ID.
    public User findActiveById(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return findActiveById(connection, id);
        }
    }

    // Misma busqueda utilizando una conexion existente.
    public User findActiveById(Connection connection, int id) throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        if (id <= 0) {
            throw new IllegalArgumentException("El ID del usuario debe ser valido.");
        }

        try (PreparedStatement statement = connection.prepareStatement(SELECT_WITH_ROLE)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    // Autentica un usuario activo mediante correo y contrasena.
    public User authenticate(String email, String password) throws SQLException {

        if (email == null || email.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return null;
        }

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_EMAIL)) {

            statement.setString(1, email.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    String passwordHash = resultSet.getString("contrasena");

                    if (passwordHash != null
                            && BCrypt.checkpw(password, passwordHash)) {

                        return mapUser(resultSet);
                    }
                }
            }
        }

        return null;
    }

    // Convierte el resultado de la consulta en un objeto User.
    private User mapUser(ResultSet resultSet) throws SQLException {

        User user = new User();

        user.setId(resultSet.getInt("id_usuario"));
        user.setName(resultSet.getString("nombre"));
        user.setEmail(resultSet.getString("correo"));
        user.setRoleName(resultSet.getString("nombre_rol"));

        return user;
    }
}
