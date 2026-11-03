package com.frescuratotal.erp.inventory.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.LotSale;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PROCESO: Hace las consultas de trazabilidad: de que proveedor viene un
 * lote y a que clientes se les vendio.
 *
 * @author LUISA CAICEDO
 */
public class LotTraceabilityDAO {

    // id del estado de venta cancelada en la tabla estados_venta
    private static final int CANCELED_SALE_STATUS_ID = 5;

    // proveedor de un lote (vacio si no existe)
    public String findSupplierByLot(int lotId) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        String sql = "SELECT p.nombre "
                + "FROM proveedores p "
                + "INNER JOIN lotes_inventario li "
                + "ON p.id_proveedor = li.id_proveedor "
                + "WHERE li.id_lote = ?";

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("nombre");
                }
            }
        }

        return null;
    }

    // proveedor de cada lote con existencias en una ubicacion
    public Map<Integer, String> findSupplierNamesByLocation(
            String aisle,
            String shelf) throws SQLException {

        if (aisle == null || aisle.isBlank()
                || shelf == null || shelf.isBlank()) {
            throw new IllegalArgumentException(
                    "El pasillo y el estante son obligatorios.");
        }

        String sql = "SELECT li.id_lote, p.nombre "
                + "FROM lotes_inventario li "
                + "INNER JOIN proveedores p "
                + "ON li.id_proveedor = p.id_proveedor "
                + "WHERE li.pasillo = ? AND li.estante = ? "
                + "AND li.cantidad > 0";

        Map<Integer, String> suppliers = new LinkedHashMap<>();

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, aisle);
            statement.setString(2, shelf);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.put(resultSet.getInt("id_lote"),
                            resultSet.getString("nombre"));
                }
            }
        }

        return suppliers;
    }

    // ventas de un lote sin contar las canceladas
    public List<LotSale> findSalesByLot(int lotId) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        String sql = "SELECT c.nombre, c.documento, v.numero_venta, "
                + "v.fecha_venta, dv.cantidad_vendida, "
                + "ev.nombre AS estado_venta "
                + "FROM clientes c "
                + "INNER JOIN ventas v ON c.id_cliente = v.id_cliente "
                + "INNER JOIN detalles_venta dv ON v.id_venta = dv.id_venta "
                + "INNER JOIN estados_venta ev ON v.id_estado = ev.id_estado "
                + "WHERE dv.id_lote = ? "
                + "AND v.id_estado <> ? "
                + "ORDER BY v.fecha_venta ASC, c.nombre ASC";

        List<LotSale> sales = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);
            statement.setInt(2, CANCELED_SALE_STATUS_ID);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {

                    Timestamp saleDate = resultSet.getTimestamp("fecha_venta");

                    sales.add(new LotSale(
                            resultSet.getString("nombre"),
                            resultSet.getString("documento"),
                            resultSet.getString("numero_venta"),
                            saleDate == null
                                    ? null
                                    : saleDate.toLocalDateTime().toLocalDate(),
                            resultSet.getBigDecimal("cantidad_vendida"),
                            resultSet.getString("estado_venta")));
                }
            }
        }

        return sales;
    }
}
