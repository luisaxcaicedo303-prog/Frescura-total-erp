/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

/**
 *
 * @author SARA SOFIA
 */

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Lee usuarios ACTIVOS junto con su rol (los inactivos se tratan como inexistentes)
 * Tiene una version que recibe la conexion para usarla dentro de una transaccion
 */
public class UserDAO {

    private static final String SELECT_WITH_ROLE =
            "SELECT u.id_usuario, u.nombre, u.correo, r.nombre_rol "
            + "FROM usuarios u INNER JOIN roles r ON u.id_rol = r.id_rol "
            + "WHERE u.id_usuario = ? AND u.estado = TRUE";

    // busca un usuario ACTIVO por su id (null si no existe o esta inactivo)
    public User findActiveById(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return findActiveById(connection, id);
        }
    }

    // misma busqueda con una conexion que ya esta abierta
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
                    User user = new User();
                    user.setId(resultSet.getInt("id_usuario"));
                    user.setName(resultSet.getString("nombre"));
                    user.setEmail(resultSet.getString("correo"));
                    user.setRoleName(resultSet.getString("nombre_rol"));

                    return user;
                }
            }
        }

        return null;
    }
}
