package com.frescuratotal.erp.logistics.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.logistics.model.DispatchOrder;
import com.frescuratotal.erp.sales.model.SaleStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Lee los pedidos del panel de despachos (ventas En Preparacion
 * que no estan en ninguna ruta) y cambia el estado de las ventas.
 *
 * @author LUISA CAICEDO
 */
public class DispatchDAO {

    // consulta base: venta En Preparacion sin ruta, con su cliente y su carga
    private static final String SELECT_BASE =
            "SELECT v.id_venta, v.numero_venta, v.fecha_venta, c.nombre AS cliente, "
            + "c.direccion, v.monto_total, "
            + "(SELECT COUNT(*) FROM detalles_venta d WHERE d.id_venta = v.id_venta) AS lineas, "
            + "(SELECT COALESCE(SUM(d.cantidad_vendida), 0) FROM detalles_venta d "
            + " WHERE d.id_venta = v.id_venta) AS carga "
            + "FROM ventas v "
            + "JOIN clientes c ON c.id_cliente = v.id_cliente "
            + "WHERE v.id_estado = ? "
            + "AND NOT EXISTS (SELECT 1 FROM ventas_ruta vr WHERE vr.id_venta = v.id_venta) ";

    // PEDIDOS DEL PANEL DE DESPACHOS (los mas viejos primero)
    public List<DispatchOrder> findPendingOrders() throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return find(connection, SELECT_BASE + "ORDER BY v.fecha_venta, v.id_venta");
        }
    }

    // BUSCAR Y BLOQUEAR UN PEDIDO DEL PANEL DENTRO DE LA OPERACION DE CREAR RUTA
    // devuelve null si la venta ya no esta en el panel (otro la asigno o cambio de estado)
    public DispatchOrder findPendingOrderForUpdate(Connection connection, int saleId)
            throws SQLException {
        List<DispatchOrder> list = find(connection,
                SELECT_BASE + "AND v.id_venta = ? FOR UPDATE", saleId);
        return list.isEmpty() ? null : list.get(0);
    }

    // CAMBIAR EL ESTADO DE UNA VENTA SOLO SI ESTA EN EL ESTADO QUE SE ESPERA
    // (si alguien ya la cambio, no hace nada y devuelve false)
    public boolean updateSaleStatus(Connection connection, int saleId, SaleStatus expected,
            SaleStatus next) throws SQLException {

        String sql = "UPDATE ventas SET id_estado = ? WHERE id_venta = ? AND id_estado = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, next.getId());
            statement.setInt(2, saleId);
            statement.setInt(3, expected.getId());
            return statement.executeUpdate() > 0;
        }
    }

    // corre la consulta y arma la lista; el primer ? es el estado En Preparacion
    private List<DispatchOrder> find(Connection connection, String sql, Object... parameters)
            throws SQLException {

        List<DispatchOrder> orders = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, SaleStatus.IN_PREPARATION.getId());
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 2, parameters[i]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    orders.add(new DispatchOrder(
                            resultSet.getInt("id_venta"),
                            resultSet.getString("numero_venta"),
                            resultSet.getTimestamp("fecha_venta").toLocalDateTime(),
                            resultSet.getString("cliente"),
                            resultSet.getString("direccion"),
                            resultSet.getBigDecimal("monto_total"),
                            resultSet.getInt("lineas"),
                            resultSet.getBigDecimal("carga")));
                }
            }
        }

        return orders;
    }
}
