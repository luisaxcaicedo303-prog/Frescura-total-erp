package com.frescuratotal.erp.sales.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.sales.model.CompanyInfo;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.InvoiceData;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleSummary;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Habla con la base de datos para las facturas: numero de
 * factura, la fila de facturas, los datos de la empresa y todo lo que se
 * necesita para imprimir una factura.
 *
 * @author LUISA CAICEDO
 */
public class InvoiceDAO {

    // las facturas se numeran FAC-2026-0001, FAC-2026-0002 ...
    private static final String INVOICE_PREFIX = "FAC-";

    // SIGUIENTE NUMERO DE FACTURA (se bloquea dentro de la operacion de la venta)
    public String nextInvoiceNumber(Connection connection, int year) throws SQLException {
        return SalesDAO.nextNumber(connection, "facturas", "numero_factura", INVOICE_PREFIX, year);
    }

    // DATOS DE LA EMPRESA: la primera fila de informacion_empresa
    public CompanyInfo findCompany(Connection connection) throws SQLException {

        String sql = "SELECT nombre_empresa, nit, direccion, ciudad, telefono, email "
                + "FROM informacion_empresa ORDER BY id_empresa LIMIT 1";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return new CompanyInfo(
                        resultSet.getString("nombre_empresa"),
                        resultSet.getString("nit"),
                        resultSet.getString("direccion"),
                        resultSet.getString("ciudad"),
                        resultSet.getString("telefono"),
                        resultSet.getString("email"));
            }
        }

        // no hay empresa registrada
        return null;
    }

    // GUARDAR LA FACTURA Y DEVOLVER SU ID
    public int insert(Connection connection, int saleId, String invoiceNumber, String cufe,
            String qrContent, LocalDateTime issuedAt, SaleSummary summary) throws SQLException {

        String sql = "INSERT INTO facturas (id_venta, numero_factura, cufe, enlace_qr, "
                + "fecha_emision, subtotal, total_descuento, monto_impuesto, monto_total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, saleId);
            statement.setString(2, invoiceNumber);
            statement.setString(3, cufe);
            statement.setString(4, qrContent);
            statement.setTimestamp(5, Timestamp.valueOf(issuedAt));
            statement.setBigDecimal(6, summary.subtotal());
            statement.setBigDecimal(7, summary.discountTotal());
            statement.setBigDecimal(8, summary.taxTotal());
            statement.setBigDecimal(9, summary.total());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID de la factura.");
    }

    // BUSCAR UNA FACTURA POR SU NUMERO (FAC-...) O POR EL NUMERO DE LA VENTA (VEN-...)
    public InvoiceData findByInvoiceOrSaleNumber(String number) throws SQLException {

        String sql = "SELECT f.id_factura, f.numero_factura, f.cufe, f.enlace_qr, "
                + "f.fecha_emision, f.subtotal, f.total_descuento, f.monto_impuesto, "
                + "f.monto_total, v.id_venta, v.numero_venta, v.fecha_venta, "
                + "v.usuario_registro, "
                + "c.id_cliente, c.nombre, c.tipo_documento, c.documento, c.email, "
                + "c.telefono, c.direccion, c.id_tipo, c.fecha_registro, "
                + "t.nombre AS tipo_nombre "
                + "FROM facturas f "
                + "JOIN ventas v ON v.id_venta = f.id_venta "
                + "JOIN clientes c ON c.id_cliente = v.id_cliente "
                + "JOIN tipos_cliente t ON t.id_tipo = c.id_tipo "
                + "WHERE f.numero_factura = ? OR v.numero_venta = ? "
                + "ORDER BY f.id_factura LIMIT 1";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, number);
            statement.setString(2, number);

            try (ResultSet resultSet = statement.executeQuery()) {

                // no existe esa factura
                if (!resultSet.next()) {
                    return null;
                }

                Customer customer = CustomerDAO.mapRow(resultSet);
                int saleId = resultSet.getInt("id_venta");

                // junta la factura con la empresa, el cliente y las lineas
                return new InvoiceData(
                        resultSet.getInt("id_factura"),
                        resultSet.getString("numero_factura"),
                        resultSet.getString("cufe"),
                        resultSet.getString("enlace_qr"),
                        resultSet.getTimestamp("fecha_emision").toLocalDateTime(),
                        saleId,
                        resultSet.getString("numero_venta"),
                        resultSet.getTimestamp("fecha_venta").toLocalDateTime(),
                        resultSet.getString("usuario_registro"),
                        findCompany(connection),
                        customer,
                        findLines(connection, saleId),
                        resultSet.getBigDecimal("subtotal"),
                        resultSet.getBigDecimal("total_descuento"),
                        resultSet.getBigDecimal("monto_impuesto"),
                        resultSet.getBigDecimal("monto_total"));
            }
        }
    }

    // LINEAS DE LA VENTA CON EL LOTE Y EL PRODUCTO DE DONDE SALIERON
    private List<SaleLine> findLines(Connection connection, int saleId) throws SQLException {

        String sql = "SELECT d.id_lote, l.numero_lote, p.id_producto, p.nombre, "
                + "p.unidad_medida, d.cantidad_vendida, d.precio_unitario, "
                + "d.descuento_aplicado, d.monto_descuento, d.tasa_impuesto, "
                + "d.monto_impuesto, d.subtotal, d.total_linea "
                + "FROM detalles_venta d "
                + "JOIN lotes_inventario l ON l.id_lote = d.id_lote "
                + "JOIN productos p ON p.id_producto = l.id_producto "
                + "WHERE d.id_venta = ? "
                + "ORDER BY d.id_detalle";

        List<SaleLine> lines = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    SaleLine line = new SaleLine();
                    line.setLotId(resultSet.getInt("id_lote"));
                    line.setLotNumber(resultSet.getString("numero_lote"));
                    line.setProductId(resultSet.getInt("id_producto"));
                    line.setProductName(resultSet.getString("nombre"));
                    line.setUnit(resultSet.getString("unidad_medida"));
                    line.setQuantity(resultSet.getBigDecimal("cantidad_vendida"));
                    line.setUnitPrice(resultSet.getBigDecimal("precio_unitario"));
                    line.setDiscountRate(resultSet.getBigDecimal("descuento_aplicado"));
                    line.setDiscountAmount(resultSet.getBigDecimal("monto_descuento"));
                    line.setTaxRate(resultSet.getBigDecimal("tasa_impuesto"));
                    line.setTaxAmount(resultSet.getBigDecimal("monto_impuesto"));
                    line.setSubtotal(resultSet.getBigDecimal("subtotal"));
                    line.setLineTotal(resultSet.getBigDecimal("total_linea"));
                    lines.add(line);
                }
            }
        }

        return lines;
    }
}
