package com.frescuratotal.erp.logistics.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.logistics.model.DeliveryRoute;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import com.frescuratotal.erp.logistics.model.RouteStop;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Guarda y busca las rutas de entrega (rutas_entrega), su
 * vehiculo y conductor (asignaciones_entrega) y sus pedidos (ventas_ruta).
 * Los metodos que reciben una Connection trabajan dentro de una operacion
 * que se guarda completa o no se guarda.
 *
 * @author LUISA CAICEDO
 */
public class RouteDAO {

    // consulta base: la ruta con su ultima asignacion y cuantos pedidos lleva y entrego
    private static final String SELECT_ROUTE =
            "SELECT r.id_ruta, r.nombre_ruta, r.fecha_creacion, r.usuario_creacion, "
            + "r.hora_salida_estimada, r.hora_llegada_estimada, r.hora_salida_real, "
            + "r.hora_llegada_real, r.estado, ve.placa, co.nombre AS conductor, "
            + "(SELECT COUNT(*) FROM ventas_ruta vr WHERE vr.id_ruta = r.id_ruta) AS pedidos, "
            + "(SELECT COUNT(*) FROM ventas_ruta vr WHERE vr.id_ruta = r.id_ruta "
            + " AND vr.fecha_entrega IS NOT NULL) AS entregados "
            + "FROM rutas_entrega r "
            + "LEFT JOIN asignaciones_entrega a ON a.id_asignacion = "
            + "    (SELECT MAX(a2.id_asignacion) FROM asignaciones_entrega a2 "
            + "     WHERE a2.id_ruta = r.id_ruta) "
            + "LEFT JOIN vehiculos ve ON ve.id_vehiculo = a.id_vehiculo "
            + "LEFT JOIN conductores co ON co.id_conductor = a.id_conductor ";

    // ------------------------------------------------------------ consultas

    // LISTAR RUTAS (las mas nuevas primero)
    public List<DeliveryRoute> findAll() throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ROUTE + "ORDER BY r.fecha_creacion DESC, r.id_ruta DESC")) {
            return mapRoutes(statement);
        }
    }

    // LISTAR RUTAS DE UN ESTADO
    public List<DeliveryRoute> findByStatus(RouteStatus status) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ROUTE + "WHERE r.estado = ? ORDER BY r.fecha_creacion, r.id_ruta")) {
            statement.setString(1, status.getDbValue());
            return mapRoutes(statement);
        }
    }

    // BUSCAR UNA RUTA POR ID (null si no existe)
    public DeliveryRoute findById(int routeId) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ROUTE + "WHERE r.id_ruta = ?")) {
            statement.setInt(1, routeId);
            List<DeliveryRoute> routes = mapRoutes(statement);
            return routes.isEmpty() ? null : routes.get(0);
        }
    }

    // PEDIDOS DE UNA RUTA EN SU ORDEN DE ENTREGA
    public List<RouteStop> findStops(int routeId) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return findStops(connection, routeId);
        }
    }

    // pedidos de una ruta usando una conexion que ya esta abierta
    public List<RouteStop> findStops(Connection connection, int routeId) throws SQLException {

        String sql = "SELECT vr.id, vr.id_ruta, vr.id_venta, v.numero_venta, c.nombre AS cliente, "
                + "vr.orden_entrega, vr.direccion_destino, v.monto_total, e.nombre AS estado, "
                + "vr.fecha_entrega, vr.recibido_por, vr.observaciones "
                + "FROM ventas_ruta vr "
                + "JOIN ventas v ON v.id_venta = vr.id_venta "
                + "JOIN clientes c ON c.id_cliente = v.id_cliente "
                + "JOIN estados_venta e ON e.id_estado = v.id_estado "
                + "WHERE vr.id_ruta = ? "
                + "ORDER BY vr.orden_entrega, vr.id";

        List<RouteStop> stops = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    stops.add(new RouteStop(
                            resultSet.getInt("id"),
                            resultSet.getInt("id_ruta"),
                            resultSet.getInt("id_venta"),
                            resultSet.getString("numero_venta"),
                            resultSet.getString("cliente"),
                            resultSet.getInt("orden_entrega"),
                            resultSet.getString("direccion_destino"),
                            resultSet.getBigDecimal("monto_total"),
                            resultSet.getString("estado"),
                            toDateTime(resultSet.getTimestamp("fecha_entrega")),
                            resultSet.getString("recibido_por"),
                            resultSet.getString("observaciones")));
                }
            }
        }

        return stops;
    }

    // ------------------------------------------------------------ dentro de la operacion

    // BLOQUEAR UNA RUTA Y DEVOLVER SU ESTADO (null si no existe)
    public RouteStatus lockRoute(Connection connection, int routeId) throws SQLException {
        String sql = "SELECT estado FROM rutas_entrega WHERE id_ruta = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? RouteStatus.fromDbValue(resultSet.getString(1)) : null;
            }
        }
    }

    // GUARDAR UNA RUTA NUEVA (queda Planificada) Y DEVOLVER SU ID
    public int insertRoute(Connection connection, String name, String user,
            LocalDateTime createdAt, LocalDateTime estimatedDeparture,
            LocalDateTime estimatedArrival) throws SQLException {

        String sql = "INSERT INTO rutas_entrega (nombre_ruta, fecha_creacion, usuario_creacion, "
                + "hora_salida_estimada, hora_llegada_estimada, estado) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, name);
            statement.setTimestamp(2, Timestamp.valueOf(createdAt));
            statement.setString(3, user);
            setNullableTime(statement, 4, estimatedDeparture);
            setNullableTime(statement, 5, estimatedArrival);
            statement.setString(6, RouteStatus.PLANNED.getDbValue());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID de la ruta.");
    }

    // GUARDAR QUE VEHICULO Y QUE CONDUCTOR VAN EN LA RUTA
    public void insertAssignment(Connection connection, int routeId, int vehicleId, int driverId,
            String user, LocalDateTime assignedAt, String notes) throws SQLException {

        String sql = "INSERT INTO asignaciones_entrega (id_ruta, id_vehiculo, id_conductor, "
                + "fecha_asignacion, usuario_asignacion, notas) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            statement.setInt(2, vehicleId);
            statement.setInt(3, driverId);
            statement.setTimestamp(4, Timestamp.valueOf(assignedAt));
            statement.setString(5, user);
            if (notes == null || notes.isBlank()) {
                statement.setNull(6, Types.VARCHAR);
            } else {
                statement.setString(6, notes);
            }
            statement.executeUpdate();
        }
    }

    // AGREGAR UN PEDIDO A LA RUTA CON SU ORDEN DE ENTREGA Y SU DIRECCION
    public void insertStop(Connection connection, int routeId, int saleId, int order,
            String address) throws SQLException {

        String sql = "INSERT INTO ventas_ruta (id_ruta, id_venta, orden_entrega, direccion_destino) "
                + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            statement.setInt(2, saleId);
            statement.setInt(3, order);
            statement.setString(4, address);
            statement.executeUpdate();
        }
    }

    // CAMBIAR EL ESTADO DE LA RUTA. Si se pasa una hora de salida o de
    // llegada real, tambien la guarda.
    public void updateStatus(Connection connection, int routeId, RouteStatus status,
            LocalDateTime actualDeparture, LocalDateTime actualArrival) throws SQLException {

        String sql = "UPDATE rutas_entrega SET estado = ?, "
                + "hora_salida_real = COALESCE(?, hora_salida_real), "
                + "hora_llegada_real = COALESCE(?, hora_llegada_real) "
                + "WHERE id_ruta = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.getDbValue());
            setNullableTime(statement, 2, actualDeparture);
            setNullableTime(statement, 3, actualArrival);
            statement.setInt(4, routeId);
            statement.executeUpdate();
        }
    }

    // MARCAR UN PEDIDO DE LA RUTA COMO ENTREGADO (solo si no estaba entregado)
    public boolean markDelivered(Connection connection, int routeId, int saleId,
            LocalDateTime deliveredAt, String receivedBy, String notes) throws SQLException {

        String sql = "UPDATE ventas_ruta SET fecha_entrega = ?, recibido_por = ?, observaciones = ? "
                + "WHERE id_ruta = ? AND id_venta = ? AND fecha_entrega IS NULL";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(deliveredAt));
            statement.setString(2, receivedBy);
            if (notes == null || notes.isBlank()) {
                statement.setNull(3, Types.VARCHAR);
            } else {
                statement.setString(3, notes);
            }
            statement.setInt(4, routeId);
            statement.setInt(5, saleId);
            return statement.executeUpdate() > 0;
        }
    }

    // CUANTOS PEDIDOS DE LA RUTA FALTAN POR ENTREGAR
    public int countPending(Connection connection, int routeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM ventas_ruta WHERE id_ruta = ? AND fecha_entrega IS NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    // QUITAR TODOS LOS PEDIDOS DE UNA RUTA (al cancelarla vuelven al panel)
    public int deleteStops(Connection connection, int routeId) throws SQLException {
        String sql = "DELETE FROM ventas_ruta WHERE id_ruta = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, routeId);
            return statement.executeUpdate();
        }
    }

    // ------------------------------------------------------------ ayudas

    // corre la consulta de rutas y arma la lista
    private List<DeliveryRoute> mapRoutes(PreparedStatement statement) throws SQLException {

        List<DeliveryRoute> routes = new ArrayList<>();

        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                DeliveryRoute route = new DeliveryRoute();
                route.setId(resultSet.getInt("id_ruta"));
                route.setName(resultSet.getString("nombre_ruta"));
                route.setCreatedAt(toDateTime(resultSet.getTimestamp("fecha_creacion")));
                route.setCreatedBy(resultSet.getString("usuario_creacion"));
                route.setEstimatedDeparture(toDateTime(resultSet.getTimestamp("hora_salida_estimada")));
                route.setEstimatedArrival(toDateTime(resultSet.getTimestamp("hora_llegada_estimada")));
                route.setActualDeparture(toDateTime(resultSet.getTimestamp("hora_salida_real")));
                route.setActualArrival(toDateTime(resultSet.getTimestamp("hora_llegada_real")));
                route.setStatus(RouteStatus.fromDbValue(resultSet.getString("estado")));
                route.setVehiclePlate(resultSet.getString("placa"));
                route.setDriverName(resultSet.getString("conductor"));
                route.setTotalStops(resultSet.getInt("pedidos"));
                route.setDeliveredStops(resultSet.getInt("entregados"));
                routes.add(route);
            }
        }

        return routes;
    }

    // convierte la fecha de la base de datos (puede venir vacia)
    private LocalDateTime toDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    // guarda una fecha y hora o NULL si viene vacia
    private void setNullableTime(PreparedStatement statement, int index, LocalDateTime value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.TIMESTAMP);
        } else {
            statement.setTimestamp(index, Timestamp.valueOf(value));
        }
    }
}
