package com.frescuratotal.erp.logistics.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import com.frescuratotal.erp.logistics.model.Vehicle;
import com.frescuratotal.erp.logistics.model.VehicleStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Guarda y busca vehiculos en la tabla vehiculos. Tambien dice si
 * un vehiculo ya esta ocupado en una ruta que no ha terminado.
 *
 * @author LUISA CAICEDO
 */
public class VehicleDAO {

    // consulta base: el vehiculo y si esta en una ruta Planificada o En Transito
    private static final String SELECT_BASE =
            "SELECT v.id_vehiculo, v.placa, v.modelo, v.capacidad, v.estado, "
            + "EXISTS (SELECT 1 FROM asignaciones_entrega a "
            + "        JOIN rutas_entrega r ON r.id_ruta = a.id_ruta "
            + "        WHERE a.id_vehiculo = v.id_vehiculo AND r.estado IN (?, ?)) AS ocupado "
            + "FROM vehiculos v ";

    // LISTAR TODOS LOS VEHICULOS
    public List<Vehicle> findAll() throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return find(connection, SELECT_BASE + "ORDER BY v.placa");
        }
    }

    // BUSCAR UN VEHICULO POR ID (null si no existe)
    public Vehicle findById(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            List<Vehicle> list = find(connection, SELECT_BASE + "WHERE v.id_vehiculo = ?", id);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    // BUSCAR Y BLOQUEAR UN VEHICULO DENTRO DE LA OPERACION DE CREAR RUTA
    // (asi dos personas no lo asignan al mismo tiempo)
    public Vehicle findByIdForUpdate(Connection connection, int id) throws SQLException {
        List<Vehicle> list = find(connection,
                SELECT_BASE + "WHERE v.id_vehiculo = ? FOR UPDATE", id);
        return list.isEmpty() ? null : list.get(0);
    }

    // REVISAR SI YA EXISTE UNA PLACA
    public boolean plateExists(String plate) throws SQLException {
        String sql = "SELECT 1 FROM vehiculos WHERE placa = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, plate);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // GUARDAR UN VEHICULO NUEVO Y DEVOLVER SU ID
    public int insert(Vehicle vehicle) throws SQLException {

        String sql = "INSERT INTO vehiculos (placa, modelo, capacidad, estado) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, vehicle.getPlate());
            statement.setString(2, vehicle.getModel());
            statement.setBigDecimal(3, vehicle.getCapacity());
            statement.setString(4, vehicle.getStatus().getDbValue());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID del vehiculo.");
    }

    // CAMBIAR EL ESTADO DE UN VEHICULO (Activo, Inactivo, Mantenimiento)
    public boolean updateStatus(int id, VehicleStatus status) throws SQLException {
        String sql = "UPDATE vehiculos SET estado = ? WHERE id_vehiculo = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.getDbValue());
            statement.setInt(2, id);
            return statement.executeUpdate() > 0;
        }
    }

    // corre la consulta y arma la lista; los dos primeros ? son los estados de ruta activa
    private List<Vehicle> find(Connection connection, String sql,
            Object... parameters) throws SQLException {

        List<Vehicle> vehicles = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, RouteStatus.PLANNED.getDbValue());
            statement.setString(2, RouteStatus.IN_TRANSIT.getDbValue());
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 3, parameters[i]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Vehicle vehicle = new Vehicle();
                    vehicle.setId(resultSet.getInt("id_vehiculo"));
                    vehicle.setPlate(resultSet.getString("placa"));
                    vehicle.setModel(resultSet.getString("modelo"));
                    vehicle.setCapacity(resultSet.getBigDecimal("capacidad"));
                    vehicle.setStatus(VehicleStatus.fromDbValue(resultSet.getString("estado")));
                    vehicle.setOnActiveRoute(resultSet.getBoolean("ocupado"));
                    vehicles.add(vehicle);
                }
            }
        }

        return vehicles;
    }
}
