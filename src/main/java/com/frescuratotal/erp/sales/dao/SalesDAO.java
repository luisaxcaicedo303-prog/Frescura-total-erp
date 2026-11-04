package com.frescuratotal.erp.sales.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SaleStatus;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SellableLot;
import com.frescuratotal.erp.sales.model.SellableProduct;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Habla con la base de datos para todo lo de ventas: productos y
 * lotes que se pueden vender (en orden FEFO), numeros de venta y las filas
 * de ventas y detalles_venta. Los metodos que reciben una Connection
 * trabajan dentro de la misma operacion de la venta.
 *
 * @author LUISA CAICEDO
 */
public class SalesDAO {

    // misma regla que usa LotDAO.decreaseQuantity: estado 1 o 2, con cantidad y sin vencer
    private static final String SELLABLE_CONDITION =
            "l.id_estado IN (?, ?) AND l.cantidad > 0 AND l.fecha_vencimiento >= ? ";

    // las ventas se numeran VEN-2026-0001, VEN-2026-0002 ...
    private static final String SALE_PREFIX = "VEN-";

    // PRODUCTOS QUE TIENEN AL MENOS UN LOTE PARA VENDER
    public List<SellableProduct> findSellableProducts(LocalDate today) throws SQLException {

        String sql = "SELECT p.id_producto, p.nombre, p.unidad_medida, c.nombre AS categoria, "
                + "SUM(l.cantidad) AS disponible, COUNT(*) AS lotes, "
                + "MIN(l.fecha_vencimiento) AS proximo_vencimiento, "
                + "SUM(CASE WHEN l.id_estado = ? THEN 1 ELSE 0 END) AS lotes_promocion "
                + "FROM lotes_inventario l "
                + "JOIN productos p ON p.id_producto = l.id_producto "
                + "JOIN categorias_producto c ON c.id_categoria = p.id_categoria "
                + "WHERE " + SELLABLE_CONDITION
                + "GROUP BY p.id_producto, p.nombre, p.unidad_medida, c.nombre "
                + "ORDER BY p.nombre";

        List<SellableProduct> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, LotStatus.NEAR_EXPIRY.getId());
            setSellableParameters(statement, 2, today);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(new SellableProduct(
                            resultSet.getInt("id_producto"),
                            resultSet.getString("nombre"),
                            resultSet.getString("unidad_medida"),
                            resultSet.getString("categoria"),
                            resultSet.getBigDecimal("disponible"),
                            resultSet.getInt("lotes"),
                            resultSet.getDate("proximo_vencimiento").toLocalDate(),
                            resultSet.getInt("lotes_promocion")));
                }
            }
        }

        return products;
    }

    // LOTES QUE SE PUEDEN VENDER DE UN PRODUCTO (solo para mirar, sin bloquear nada)
    public List<SellableLot> findSellableLots(int productId, LocalDate today)
            throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return findSellableLots(connection, productId, today);
        }
    }

    // LOTES QUE SE PUEDEN VENDER DE UN PRODUCTO EN ORDEN FEFO:
    // primero el que vence mas pronto
    public List<SellableLot> findSellableLots(Connection connection, int productId,
            LocalDate today) throws SQLException {

        String sql = "SELECT l.id_lote, l.numero_lote, l.fecha_vencimiento, l.cantidad, "
                + "l.precio_venta, l.id_estado, p.id_producto, p.nombre, "
                + "p.unidad_medida, c.id_categoria, c.tasa_iva "
                + "FROM lotes_inventario l "
                + "JOIN productos p ON p.id_producto = l.id_producto "
                + "JOIN categorias_producto c ON c.id_categoria = p.id_categoria "
                + "WHERE l.id_producto = ? AND " + SELLABLE_CONDITION
                + "ORDER BY l.fecha_vencimiento ASC, l.id_lote ASC";

        List<SellableLot> lots = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            setSellableParameters(statement, 2, today);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapLot(resultSet));
                }
            }
        }

        return lots;
    }

    // BLOQUEAR LOS LOTES DE UN PRODUCTO (SELECT ... FOR UPDATE)
    // quedan bloqueados hasta que la venta se guarde o se deshaga, asi dos
    // vendedores no pueden vender las mismas unidades al mismo tiempo
    public void lockLotsOfProduct(Connection connection, int productId) throws SQLException {

        String sql = "SELECT id_lote FROM lotes_inventario "
                + "WHERE id_producto = ? ORDER BY id_lote FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    // con solo leer las filas ya quedan bloqueadas
                }
            }
        }
    }

    // SIGUIENTE NUMERO DE VENTA: VEN-ANIO-NNNN
    // se bloquea la ultima fila para que no salgan numeros repetidos; ademas
    // la columna numero_venta es UNIQUE por si acaso
    public String nextSaleNumber(Connection connection, int year) throws SQLException {
        return nextNumber(connection, "ventas", "numero_venta", SALE_PREFIX, year);
    }

    // GUARDAR EL ENCABEZADO DE LA VENTA (tabla ventas) Y DEVOLVER SU ID
    public int insertSale(Connection connection, String saleNumber, int customerId,
            LocalDateTime saleDate, SaleSummary summary, SaleStatus status,
            String sellerName) throws SQLException {

        String sql = "INSERT INTO ventas (numero_venta, id_cliente, fecha_venta, subtotal, "
                + "total_descuento, total_impuesto, monto_total, id_estado, usuario_registro) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, saleNumber);
            statement.setInt(2, customerId);
            statement.setTimestamp(3, Timestamp.valueOf(saleDate));
            statement.setBigDecimal(4, summary.subtotal());
            statement.setBigDecimal(5, summary.discountTotal());
            statement.setBigDecimal(6, summary.taxTotal());
            statement.setBigDecimal(7, summary.total());
            statement.setInt(8, status.getId());
            statement.setString(9, sellerName);

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID de la venta.");
    }

    // GUARDAR UNA LINEA DE LA VENTA (un lote) EN detalles_venta
    public void insertSaleLine(Connection connection, int saleId, SaleLine line)
            throws SQLException {

        String sql = "INSERT INTO detalles_venta (id_venta, id_lote, cantidad_vendida, "
                + "precio_unitario, descuento_aplicado, monto_descuento, tasa_impuesto, "
                + "monto_impuesto, subtotal, total_linea) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);
            statement.setInt(2, line.getLotId());
            statement.setBigDecimal(3, line.getQuantity());
            statement.setBigDecimal(4, line.getUnitPrice());
            statement.setBigDecimal(5, line.getDiscountRate());
            statement.setBigDecimal(6, line.getDiscountAmount());
            statement.setBigDecimal(7, line.getTaxRate());
            statement.setBigDecimal(8, line.getTaxAmount());
            statement.setBigDecimal(9, line.getSubtotal());
            statement.setBigDecimal(10, line.getLineTotal());

            statement.executeUpdate();
        }
    }

    // VENTAS QUE ESTAN EN UN ESTADO (por ejemplo las Registradas para mandarlas a despacho)
    public List<SaleRecord> findSalesByStatus(SaleStatus status) throws SQLException {

        String sql = "SELECT v.id_venta, v.numero_venta, v.fecha_venta, c.nombre AS cliente, "
                + "v.monto_total, e.nombre AS estado, f.numero_factura, v.usuario_registro "
                + "FROM ventas v "
                + "JOIN clientes c ON c.id_cliente = v.id_cliente "
                + "JOIN estados_venta e ON e.id_estado = v.id_estado "
                + "LEFT JOIN facturas f ON f.id_venta = v.id_venta "
                + "WHERE v.id_estado = ? "
                + "ORDER BY v.fecha_venta, v.id_venta";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, status.getId());
            return mapSaleRecords(statement);
        }
    }

    // CAMBIAR EL ESTADO DE UNA VENTA POR SU NUMERO, SOLO SI ESTA EN EL ESTADO QUE SE ESPERA
    // (si alguien ya la cambio, no hace nada y devuelve false)
    public boolean updateStatusByNumber(String saleNumber, SaleStatus expected, SaleStatus next)
            throws SQLException {

        String sql = "UPDATE ventas SET id_estado = ? WHERE numero_venta = ? AND id_estado = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, next.getId());
            statement.setString(2, saleNumber);
            statement.setInt(3, expected.getId());
            return statement.executeUpdate() > 0;
        }
    }

    // ULTIMAS VENTAS CON SU NUMERO DE FACTURA
    public List<SaleRecord> findRecentSales(int limit) throws SQLException {

        String sql = "SELECT v.id_venta, v.numero_venta, v.fecha_venta, c.nombre AS cliente, "
                + "v.monto_total, e.nombre AS estado, f.numero_factura, v.usuario_registro "
                + "FROM ventas v "
                + "JOIN clientes c ON c.id_cliente = v.id_cliente "
                + "JOIN estados_venta e ON e.id_estado = v.id_estado "
                + "LEFT JOIN facturas f ON f.id_venta = v.id_venta "
                + "ORDER BY v.fecha_venta DESC, v.id_venta DESC "
                + "LIMIT ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            return mapSaleRecords(statement);
        }
    }

    // TODAS LAS VENTAS (PARA EL REPORTE EN CSV)
    // trae todas las ventas, de la mas vieja a la mas nueva
    public List<SaleRecord> findAllSales() throws SQLException {

        String sql = "SELECT v.id_venta, v.numero_venta, v.fecha_venta, c.nombre AS cliente, "
                + "v.monto_total, e.nombre AS estado, f.numero_factura, v.usuario_registro "
                + "FROM ventas v "
                + "JOIN clientes c ON c.id_cliente = v.id_cliente "
                + "JOIN estados_venta e ON e.id_estado = v.id_estado "
                + "LEFT JOIN facturas f ON f.id_venta = v.id_venta "
                + "ORDER BY v.fecha_venta, v.id_venta";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return mapSaleRecords(statement);
        }
    }

    // corre la consulta de ventas y arma la lista
    private List<SaleRecord> mapSaleRecords(PreparedStatement statement) throws SQLException {

        List<SaleRecord> sales = new ArrayList<>();

        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                sales.add(new SaleRecord(
                        resultSet.getInt("id_venta"),
                        resultSet.getString("numero_venta"),
                        resultSet.getTimestamp("fecha_venta").toLocalDateTime(),
                        resultSet.getString("cliente"),
                        resultSet.getBigDecimal("monto_total"),
                        resultSet.getString("estado"),
                        resultSet.getString("numero_factura"),
                        resultSet.getString("usuario_registro")));
            }
        }

        return sales;
    }

    // ARMA EL SIGUIENTE NUMERO: PREFIJO-ANIO-0001, PREFIJO-ANIO-0002 ...
    // lo usan las ventas y las facturas
    static String nextNumber(Connection connection, String table, String column,
            String prefix, int year) throws SQLException {

        String yearPrefix = prefix + year + "-";

        // la tabla y la columna son fijas en este paquete, nunca las escribe el usuario
        String sql = "SELECT " + column + " FROM " + table
                + " WHERE " + column + " LIKE ?"
                + " ORDER BY CHAR_LENGTH(" + column + ") DESC, " + column + " DESC"
                + " LIMIT 1 FOR UPDATE";

        int next = 1;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, yearPrefix + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    // toma el numero del final y le suma 1
                    String last = resultSet.getString(1);
                    try {
                        next = Integer.parseInt(last.substring(yearPrefix.length())) + 1;
                    } catch (NumberFormatException e) {
                        throw new SQLException("Numero con formato inesperado: " + last, e);
                    }
                }
            }
        }

        return yearPrefix + String.format("%04d", next);
    }

    // pone los tres datos de "se puede vender": estados 1 y 2 y la fecha de hoy
    private void setSellableParameters(PreparedStatement statement, int firstIndex,
            LocalDate today) throws SQLException {
        statement.setInt(firstIndex, LotStatus.AVAILABLE.getId());
        statement.setInt(firstIndex + 1, LotStatus.NEAR_EXPIRY.getId());
        statement.setDate(firstIndex + 2, Date.valueOf(today));
    }

    // CONVERTIR UNA FILA EN UN LOTE VENDIBLE
    private SellableLot mapLot(ResultSet resultSet) throws SQLException {

        SellableLot lot = new SellableLot();
        lot.setLotId(resultSet.getInt("id_lote"));
        lot.setLotNumber(resultSet.getString("numero_lote"));
        lot.setExpirationDate(resultSet.getDate("fecha_vencimiento").toLocalDate());
        lot.setQuantity(resultSet.getBigDecimal("cantidad"));
        lot.setSalePrice(resultSet.getBigDecimal("precio_venta"));
        lot.setStatus(LotStatus.fromId(resultSet.getInt("id_estado")));
        lot.setProductId(resultSet.getInt("id_producto"));
        lot.setProductName(resultSet.getString("nombre"));
        lot.setUnit(resultSet.getString("unidad_medida"));
        lot.setCategoryId(resultSet.getInt("id_categoria"));
        lot.setTaxRate(resultSet.getBigDecimal("tasa_iva"));
        return lot;
    }
}
