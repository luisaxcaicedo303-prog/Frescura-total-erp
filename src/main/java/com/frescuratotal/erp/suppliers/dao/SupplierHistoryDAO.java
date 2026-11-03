package com.frescuratotal.erp.suppliers.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.suppliers.model.SupplierDelivery;
import com.frescuratotal.erp.suppliers.model.SupplierPurchaseSummary;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Consulta en la base de datos las entregas de cada proveedor y
 * el resumen de lo que se le ha comprado.
 *
 * @author LUISA CAICEDO
 */
public class SupplierHistoryDAO {

    // Consulta base de entregas. Incluye el resultado de la ultima inspeccion
    private static final String DELIVERY_SELECT =
            "SELECT l.id_lote, l.numero_lote, "
            + "l.id_proveedor, pr.nombre AS nombre_proveedor, "
            + "l.id_producto, p.nombre AS nombre_producto, "
            + "l.cantidad_inicial, l.fecha_ingreso, l.precio_compra, "
            + "(SELECT ic.resultado FROM inspecciones_calidad ic "
            + "WHERE ic.id_lote = l.id_lote "
            + "ORDER BY ic.fecha_inspeccion DESC, ic.id_inspeccion DESC "
            + "LIMIT 1) AS ultima_calidad "
            + "FROM lotes_inventario l "
            + "INNER JOIN proveedores pr ON l.id_proveedor = pr.id_proveedor "
            + "INNER JOIN productos p ON l.id_producto = p.id_producto ";

    // Consulta todas las entregas registradas en el inventario
    public List<SupplierDelivery> findAllDeliveries() throws SQLException {
        return findDeliveries(null, null, null, null);
    }

    // Consulta todas las entregas realizadas por un proveedor
    public List<SupplierDelivery> findDeliveriesBySupplier(int supplierId)
            throws SQLException {

        return findDeliveries(supplierId, null, null, null);
    }

    // Consulta entregas con filtros opcionales (vacio significa sin filtro)
    public List<SupplierDelivery> findDeliveries(Integer supplierId,
            Integer productId, LocalDate from, LocalDate to)
            throws SQLException {

        StringBuilder sql = new StringBuilder(DELIVERY_SELECT);
        List<Object> params = new ArrayList<>();

        sql.append("WHERE 1 = 1 ");

        if (supplierId != null) {
            sql.append("AND l.id_proveedor = ? ");
            params.add(supplierId);
        }

        if (productId != null) {
            sql.append("AND l.id_producto = ? ");
            params.add(productId);
        }

        // El rango incluye todo el dia final (hasta antes del dia siguiente)
        if (from != null) {
            sql.append("AND l.fecha_ingreso >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }

        if (to != null) {
            sql.append("AND l.fecha_ingreso < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }

        sql.append("ORDER BY l.fecha_ingreso DESC, l.id_lote DESC");

        List<SupplierDelivery> deliveries = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            bind(statement, params);

            try (ResultSet resultSet = statement.executeQuery()) {

                // Recorre las entregas encontradas
                while (resultSet.next()) {
                    deliveries.add(mapDelivery(resultSet));
                }
            }
        }

        return deliveries;
    }

    // Consulta la informacion de una entrega por el identificador del lote
    public SupplierDelivery findDeliveryByLotId(int lotId) throws SQLException {

        String sql = DELIVERY_SELECT + "WHERE l.id_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapDelivery(resultSet);
                }
            }
        }

        return null;
    }

    // Resume las compras por proveedor. Con supplierId trae solo ese proveedor
    // (aunque no tenga entregas). Sin supplierId trae los que si tienen entregas
    public List<SupplierPurchaseSummary> findPurchaseSummaries(
            Integer supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        StringBuilder sql = new StringBuilder();
        List<Object> params = new ArrayList<>();

        sql.append("SELECT pr.id_proveedor, pr.nombre, ")
           .append("COUNT(l.id_lote) AS total_entregas, ")
           .append("COUNT(DISTINCT l.id_producto) AS productos, ")
           .append("COALESCE(SUM(l.cantidad_inicial * l.precio_compra), 0) AS total_comprado, ")
           .append("MIN(l.fecha_ingreso) AS primera, ")
           .append("MAX(l.fecha_ingreso) AS ultima ")
           .append("FROM proveedores pr ")
           .append("LEFT JOIN lotes_inventario l ON l.id_proveedor = pr.id_proveedor ");

        // Las fechas se filtran al unir las tablas para no perder proveedores sin entregas
        if (from != null) {
            sql.append("AND l.fecha_ingreso >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }

        if (to != null) {
            sql.append("AND l.fecha_ingreso < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }

        if (supplierId != null) {
            sql.append("WHERE pr.id_proveedor = ? ");
            params.add(supplierId);
        }

        sql.append("GROUP BY pr.id_proveedor, pr.nombre ");

        if (supplierId == null) {
            sql.append("HAVING COUNT(l.id_lote) > 0 ");
        }

        sql.append("ORDER BY total_comprado DESC, pr.nombre");

        List<SupplierPurchaseSummary> summaries = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            bind(statement, params);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    summaries.add(mapSummary(resultSet));
                }
            }
        }

        return summaries;
    }

    // Envia los parametros a la consulta en el mismo orden en que se agregaron
    private void bind(PreparedStatement statement, List<Object> params)
            throws SQLException {

        for (int i = 0; i < params.size(); i++) {
            Object value = params.get(i);

            if (value instanceof Timestamp) {
                statement.setTimestamp(i + 1, (Timestamp) value);
            } else {
                statement.setInt(i + 1, (Integer) value);
            }
        }
    }

    // Convierte los datos encontrados en un objeto SupplierDelivery
    private SupplierDelivery mapDelivery(ResultSet resultSet)
            throws SQLException {

        SupplierDelivery delivery = new SupplierDelivery();

        delivery.setLotId(resultSet.getInt("id_lote"));
        delivery.setLotNumber(resultSet.getString("numero_lote"));
        delivery.setSupplierId(resultSet.getInt("id_proveedor"));
        delivery.setSupplierName(resultSet.getString("nombre_proveedor"));
        delivery.setProductId(resultSet.getInt("id_producto"));
        delivery.setProductName(resultSet.getString("nombre_producto"));
        delivery.setInitialQuantity(resultSet.getBigDecimal("cantidad_inicial"));
        delivery.setPurchasePrice(resultSet.getBigDecimal("precio_compra"));
        delivery.setQualityResult(resultSet.getString("ultima_calidad"));

        // Guarda fecha y hora de ingreso
        Timestamp receptionDate = resultSet.getTimestamp("fecha_ingreso");

        if (receptionDate != null) {
            delivery.setReceptionDate(receptionDate.toLocalDateTime());
        }

        return delivery;
    }

    // Convierte los datos encontrados en un objeto SupplierPurchaseSummary
    private SupplierPurchaseSummary mapSummary(ResultSet resultSet)
            throws SQLException {

        SupplierPurchaseSummary summary = new SupplierPurchaseSummary();

        summary.setSupplierId(resultSet.getInt("id_proveedor"));
        summary.setSupplierName(resultSet.getString("nombre"));
        summary.setTotalDeliveries(resultSet.getInt("total_entregas"));
        summary.setDistinctProducts(resultSet.getInt("productos"));
        summary.setTotalSpent(resultSet.getBigDecimal("total_comprado"));

        Timestamp first = resultSet.getTimestamp("primera");
        Timestamp last = resultSet.getTimestamp("ultima");

        LocalDateTime firstDate = first == null ? null : first.toLocalDateTime();
        LocalDateTime lastDate = last == null ? null : last.toLocalDateTime();

        summary.setFirstDelivery(firstDate);
        summary.setLastDelivery(lastDate);

        return summary;
    }
}
