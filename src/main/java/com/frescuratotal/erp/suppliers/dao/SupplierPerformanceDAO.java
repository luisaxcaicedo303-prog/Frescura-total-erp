package com.frescuratotal.erp.suppliers.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.suppliers.model.SupplierPerformance;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Cuenta, por proveedor y por mes, cuantas entregas fueron
 * aprobadas, rechazadas o tuvieron problemas de calidad.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPerformanceDAO {

    // Una fila por lote con su ultimo resultado de inspeccion.
    // Cada lote cuenta una sola vez aunque tenga varias inspecciones
    private static final String LOT_FACTS =
            "SELECT l.id_lote, l.id_proveedor, l.fecha_ingreso, "
            + "(SELECT ic.resultado FROM inspecciones_calidad ic "
            + "WHERE ic.id_lote = l.id_lote "
            + "ORDER BY ic.fecha_inspeccion DESC, ic.id_inspeccion DESC "
            + "LIMIT 1) AS ultimo_resultado, "
            + "(SELECT COUNT(*) FROM inspecciones_calidad ic "
            + "WHERE ic.id_lote = l.id_lote "
            + "AND ic.resultado = 'Rechazado') AS rechazos, "
            + "(SELECT COUNT(*) FROM registro_cuarentena rc "
            + "WHERE rc.id_lote = l.id_lote) AS cuarentenas, "
            + "(SELECT COUNT(*) FROM registro_mermas rm "
            + "WHERE rm.id_lote = l.id_lote "
            + "AND rm.id_inspeccion IS NOT NULL) AS mermas_calidad "
            + "FROM lotes_inventario l ";

    // Conteos que se calculan sobre las filas de LOT_FACTS (alias x)
    private static final String COUNTS =
            "COUNT(x.id_lote) AS total_entregas, "
            + "COALESCE(SUM(CASE WHEN x.ultimo_resultado = 'Aprobado' "
            + "THEN 1 ELSE 0 END), 0) AS aprobadas, "
            + "COALESCE(SUM(CASE WHEN x.ultimo_resultado = 'Rechazado' "
            + "THEN 1 ELSE 0 END), 0) AS rechazadas, "
            + "COALESCE(SUM(CASE WHEN x.id_lote IS NOT NULL "
            + "AND x.ultimo_resultado IS NULL THEN 1 ELSE 0 END), 0) AS sin_inspeccion, "
            + "COALESCE(SUM(CASE WHEN x.rechazos > 0 OR x.cuarentenas > 0 "
            + "THEN 1 ELSE 0 END), 0) AS con_problemas, "
            + "COALESCE(SUM(x.cuarentenas + x.mermas_calidad), 0) AS incidentes ";

    // Consulta el desempeno de todos los proveedores en un periodo
    public List<SupplierPerformance> findAllPerformance(
            LocalDate from, LocalDate to) throws SQLException {

        return loadPerformance(null, from, to);
    }

    // Consulta el desempeno de un proveedor especifico en un periodo
    public SupplierPerformance findPerformanceBySupplier(
            int supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        List<SupplierPerformance> results = loadPerformance(supplierId, from, to);

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    // Consulta el desempeno de un proveedor mes por mes
    public List<SupplierPerformance> findMonthlyPerformance(
            int supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        List<Object> params = new ArrayList<>();

        // Solo lotes del proveedor y del periodo
        String where = "WHERE l.id_proveedor = ? ";
        params.add(supplierId);
        where += dateFilter(from, to, params);

        String sql = "SELECT DATE_FORMAT(x.fecha_ingreso, '%Y-%m') AS periodo, "
                + COUNTS
                + "FROM (" + LOT_FACTS + where + ") x "
                + "GROUP BY DATE_FORMAT(x.fecha_ingreso, '%Y-%m') "
                + "ORDER BY periodo";

        List<SupplierPerformance> months = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            bind(statement, params);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    SupplierPerformance month = mapCounts(resultSet);
                    month.setSupplierId(supplierId);
                    month.setPeriod(resultSet.getString("periodo"));
                    months.add(month);
                }
            }
        }

        return months;
    }

    // Obtiene los conteos de calidad y entregas de los proveedores
    private List<SupplierPerformance> loadPerformance(
            Integer supplierId, LocalDate from, LocalDate to)
            throws SQLException {

        List<Object> params = new ArrayList<>();

        // Las fechas filtran los lotes. Los proveedores sin lotes salen en cero
        String where = "WHERE 1 = 1 " + dateFilter(from, to, params);

        String sql = "SELECT pr.id_proveedor, pr.nombre, "
                + COUNTS
                + "FROM proveedores pr "
                + "LEFT JOIN (" + LOT_FACTS + where + ") x "
                + "ON x.id_proveedor = pr.id_proveedor ";

        // Agrega el filtro cuando se consulta un proveedor especifico
        if (supplierId != null) {
            sql += "WHERE pr.id_proveedor = ? ";
            params.add(supplierId);
        }

        sql += "GROUP BY pr.id_proveedor, pr.nombre ORDER BY pr.nombre";

        List<SupplierPerformance> performances = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            bind(statement, params);

            try (ResultSet resultSet = statement.executeQuery()) {

                // Recorre los resultados de cada proveedor
                while (resultSet.next()) {
                    SupplierPerformance performance = mapCounts(resultSet);
                    performance.setSupplierId(resultSet.getInt("id_proveedor"));
                    performance.setSupplierName(resultSet.getString("nombre"));
                    performances.add(performance);
                }
            }
        }

        return performances;
    }

    // Arma el filtro de fechas sobre la fecha de ingreso del lote
    private String dateFilter(LocalDate from, LocalDate to, List<Object> params) {
        StringBuilder filter = new StringBuilder();

        if (from != null) {
            filter.append("AND l.fecha_ingreso >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }

        if (to != null) {
            filter.append("AND l.fecha_ingreso < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }

        return filter.toString();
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

    // Lee los conteos de una fila y los guarda en el objeto
    private SupplierPerformance mapCounts(ResultSet resultSet)
            throws SQLException {

        SupplierPerformance performance = new SupplierPerformance();

        performance.setTotalDeliveries(resultSet.getInt("total_entregas"));
        performance.setApprovedDeliveries(resultSet.getInt("aprobadas"));
        performance.setRejectedDeliveries(resultSet.getInt("rechazadas"));
        performance.setPendingDeliveries(resultSet.getInt("sin_inspeccion"));
        performance.setQualityProblems(resultSet.getInt("con_problemas"));
        performance.setTotalIncidents(resultSet.getInt("incidentes"));

        return performance;
    }
}
