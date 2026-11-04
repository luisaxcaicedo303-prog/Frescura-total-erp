package com.frescuratotal.erp.logistics.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Guarda y busca conductores en la tabla conductores. Tambien dice
 * si un conductor ya esta ocupado en una ruta que no ha terminado.
 *
 * @author LUISA CAICEDO
 */
public class DriverDAO {

    // consulta base: el conductor y si esta en una ruta Planificada o En Transito
    private static final String SELECT_BASE =
            "SELECT c.id_conductor, c.nombre, c.numero_licencia, c.telefono, c.email, c.activo, "
            + "EXISTS (SELECT 1 FROM asignaciones_entrega a "
            + "        JOIN rutas_entrega r ON r.id_ruta = a.id_ruta "
            + "        WHERE a.id_conductor = c.id_conductor AND r.estado IN (?, ?)) AS ocupado "
            + "FROM conductores c ";

    // LISTAR TODOS LOS CONDUCTORES
    public List<Driver> findAll() throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return find(connection, SELECT_BASE + "ORDER BY c.nombre");
        }
    }

    // BUSCAR UN CONDUCTOR POR ID (null si no existe)
    public Driver findById(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            List<Driver> list = find(connection, SELECT_BASE + "WHERE c.id_conductor = ?", id);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    // BUSCAR Y BLOQUEAR UN CONDUCTOR DENTRO DE LA OPERACION DE CREAR RUTA
    public Driver findByIdForUpdate(Connection connection, int id) throws SQLException {
        List<Driver> list = find(connection,
                SELECT_BASE + "WHERE c.id_conductor = ? FOR UPDATE", id);
        return list.isEmpty() ? null : list.get(0);
    }

    // REVISAR SI YA EXISTE UNA LICENCIA
    public boolean licenseExists(String licenseNumber) throws SQLException {
        String sql = "SELECT 1 FROM conductores WHERE numero_licencia = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, licenseNumber);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // GUARDAR UN CONDUCTOR NUEVO Y DEVOLVER SU ID
    public int insert(Driver driver) throws SQLException {

        String sql = "INSERT INTO conductores (nombre, numero_licencia, telefono, email, activo) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, driver.getName());
            statement.setString(2, driver.getLicenseNumber());
            setNullableText(statement, 3, driver.getPhone());
            setNullableText(statement, 4, driver.getEmail());
            statement.setBoolean(5, driver.isActive());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID del conductor.");
    }

    // ACTIVAR O DESACTIVAR UN CONDUCTOR
    public boolean updateActive(int id, boolean active) throws SQLException {
        String sql = "UPDATE conductores SET activo = ? WHERE id_conductor = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, active);
            statement.setInt(2, id);
            return statement.executeUpdate() > 0;
        }
    }

    // corre la consulta y arma la lista; los dos primeros ? son los estados de ruta activa
    private List<Driver> find(Connection connection, String sql, Object... parameters)
            throws SQLException {

        List<Driver> drivers = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, RouteStatus.PLANNED.getDbValue());
            statement.setString(2, RouteStatus.IN_TRANSIT.getDbValue());
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 3, parameters[i]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Driver driver = new Driver();
                    driver.setId(resultSet.getInt("id_conductor"));
                    driver.setName(resultSet.getString("nombre"));
                    driver.setLicenseNumber(resultSet.getString("numero_licencia"));
                    driver.setPhone(resultSet.getString("telefono"));
                    driver.setEmail(resultSet.getString("email"));
                    driver.setActive(resultSet.getBoolean("activo"));
                    driver.setOnActiveRoute(resultSet.getBoolean("ocupado"));
                    drivers.add(driver);
                }
            }
        }

        return drivers;
    }

    // si el texto viene vacio guarda NULL
    private void setNullableText(PreparedStatement statement, int index, String value)
            throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
