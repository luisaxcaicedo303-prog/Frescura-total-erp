
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java
 */
package com.frescuratotal.erp.inventory.dao;
/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;

import java.math.BigDecimal;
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
import java.util.UUID;

public class LotDAO {

    // consulta base para no repetirla
    private static final String SELECT_ALL =
            "SELECT * FROM lotes_inventario";

    // guarda un lote nuevo y devuelve el id que le puso la base
    public int insert(Lot lot) throws SQLException {

        // revisa que el lote tenga los datos necesarios antes de guardarlo
        if (lot == null) {
            throw new IllegalArgumentException("El lote no puede ser null.");
        }

        // genera un numero de lote si no se proporciono uno
        if (lot.getLotNumber() == null || lot.getLotNumber().isBlank()) {
            lot.setLotNumber(generateLotNumber());
        }

        // si no trae fecha de ingreso se usa la de ahora
        LocalDateTime entryDate = lot.getEntryDate() != null
                ? lot.getEntryDate()
                : LocalDateTime.now();

        // actualiza también el objeto Lot para que conserve la fecha
        // que se va a guardar en la base de datos y no quede en null
        lot.setEntryDate(entryDate);

        validate(lot);

        String sql = "INSERT INTO lotes_inventario "
                + "(numero_lote, id_producto, id_proveedor, fecha_ingreso, "
                + "fecha_vencimiento, cantidad_inicial, cantidad, "
                + "precio_compra, precio_venta, pasillo, estante, id_estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            /**
             * Los signos ? son espacios para los valores que vamos a enviar.
             * Con setString, setInt, setTimestamp, etc. colocamos cada dato
             * en su posición sin tener que unirlo directamente al SQL.
             */
            statement.setString(1, lot.getLotNumber());
            statement.setInt(2, lot.getProductId());
            statement.setInt(3, lot.getSupplierId());
            statement.setTimestamp(4, Timestamp.valueOf(entryDate));
            statement.setDate(5, Date.valueOf(lot.getExpirationDate()));
            statement.setBigDecimal(6, lot.getInitialQuantity());
            statement.setBigDecimal(7, lot.getQuantity());
            statement.setBigDecimal(8, lot.getPurchasePrice());
            statement.setBigDecimal(9, lot.getSalePrice());
            statement.setString(10, lot.getAisle());
            statement.setString(11, lot.getShelf());
            statement.setInt(12, lot.getStatus().getId());

            statement.executeUpdate();

            // lee el id que genero la base
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    lot.setId(generatedId);
                    return generatedId;
                }
            }
        }

        throw new SQLException("No se pudo obtener el ID del lote insertado.");
    }

    // todos los lotes ordenados por fecha de vencimiento (primero los que vencen antes)
    public List<Lot> findAll() throws SQLException {

        String sql = SELECT_ALL + " ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                lots.add(mapRow(resultSet));
            }
        }

        return lots;
    }

    // busca un lote por su id
    public Lot findById(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // busca un lote por su codigo unico
    public Lot findByLotNumber(String lotNumber) throws SQLException {

        if (lotNumber == null || lotNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "El numero de lote no puede estar vacio.");
        }

        String sql = SELECT_ALL + " WHERE numero_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, lotNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // lotes que tienen un estado (por ejemplo solo los vencidos)
    public List<Lot> findByStatus(LotStatus status) throws SQLException {

        if (status == null) {
            throw new IllegalArgumentException("El estado del lote no puede ser null.");
        }

        String sql = SELECT_ALL + " WHERE id_estado = ?";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, status.getId());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // cambia el estado de un lote y dice si lo encontro
    public boolean updateStatus(int lotId, LotStatus status) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        if (status == null) {
            throw new IllegalArgumentException("El estado del lote no puede ser null.");
        }

        String sql = "UPDATE lotes_inventario SET id_estado = ? WHERE id_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, status.getId());
            statement.setInt(2, lotId);

            return statement.executeUpdate() > 0;
        }
    }

    // busca lotes por pasillo y estante
    public List<Lot> findByLocation(String aisle, String shelf)
            throws SQLException {

        if (aisle == null || aisle.isBlank()
                || shelf == null || shelf.isBlank()) {
            throw new IllegalArgumentException(
                    "El pasillo y el estante son obligatorios.");
        }

        String sql = SELECT_ALL
                + " WHERE pasillo = ? AND estante = ?"
                + " ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, aisle);
            statement.setString(2, shelf);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // consulta los clientes que recibieron productos de un lote
    public List<String> findCustomersByLot(int lotId)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        String sql = "SELECT DISTINCT c.id_cliente, c.nombre, c.documento "
                + "FROM clientes c "
                + "INNER JOIN ventas v ON c.id_cliente = v.id_cliente "
                + "INNER JOIN detalles_venta dv ON v.id_venta = dv.id_venta "
                + "WHERE dv.id_lote = ? "
                + "ORDER BY c.nombre ASC";

        List<String> customers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {

                    String name = resultSet.getString("nombre");
                    String document = resultSet.getString("documento");

                    customers.add(name + " - " + document);
                }
            }
        }

        return customers;
    }

    // descuenta existencias sin permitir cantidades negativas
    public boolean decreaseQuantity(int lotId, BigDecimal quantity)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad a descontar debe ser mayor que cero.");
        }

        validateDecimal(quantity, "La cantidad a descontar");

        String sql = "UPDATE lotes_inventario "
                + "SET cantidad = cantidad - ? "
                + "WHERE id_lote = ? "
                + "AND cantidad >= ? "
                + "AND id_estado IN (?, ?) "
                + "AND fecha_vencimiento >= CURDATE()";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, quantity);
            statement.setInt(2, lotId);
            statement.setBigDecimal(3, quantity);
            statement.setInt(4, LotStatus.AVAILABLE.getId());
            statement.setInt(5, LotStatus.NEAR_EXPIRY.getId());

            return statement.executeUpdate() > 0;
        }
    }

    // genera un codigo unico para identificar cada lote
    private String generateLotNumber() {

        String year = String.valueOf(LocalDate.now().getYear());
        String uniqueCode = UUID.randomUUID().toString()
                .substring(0, 8)
                .toUpperCase();

        return "LOT-" + year + "-" + uniqueCode;
    }

    // revisa que el lote traiga los datos obligatorios antes de guardarlo
    private void validate(Lot lot) {

        if (lot == null) {
            throw new IllegalArgumentException("El lote no puede ser null.");
        }

        if (lot.getLotNumber() == null || lot.getLotNumber().isBlank()
                || lot.getLotNumber().length() > 50) {
            throw new IllegalArgumentException("El numero de lote es obligatorio y no debe superar 50 caracteres.");
        }

        if (lot.getProductId() <= 0 || lot.getSupplierId() <= 0) {
            throw new IllegalArgumentException("El producto y el proveedor deben tener IDs validos.");
        }

        if (lot.getEntryDate() == null) {
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria.");
        }

        if (lot.getExpirationDate() == null) {
            throw new IllegalArgumentException("La fecha de vencimiento es obligatoria.");
        }

        if (lot.getExpirationDate().isBefore(lot.getEntryDate().toLocalDate())) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento no puede ser anterior a la fecha de ingreso.");
        }

        if (lot.getStatus() == null) {
            throw new IllegalArgumentException("El estado del lote es obligatorio.");
        }

        // la cantidad inicial debe ser positiva y lo que queda no puede pasarse
        if (lot.getInitialQuantity() == null || lot.getQuantity() == null
                || lot.getInitialQuantity().signum() <= 0
                || lot.getQuantity().signum() < 0
                || lot.getQuantity().compareTo(lot.getInitialQuantity()) > 0) {
            throw new IllegalArgumentException("Las cantidades del lote no son validas.");
        }

        // al registrar un lote nuevo, la cantidad disponible debe ser igual a la recibida
        if (lot.getQuantity().compareTo(lot.getInitialQuantity()) != 0) {
            throw new IllegalArgumentException(
                    "La cantidad actual debe ser igual a la cantidad inicial al registrar un lote nuevo.");
        }

        validateDecimal(lot.getInitialQuantity(), "La cantidad inicial");
        validateDecimal(lot.getQuantity(), "La cantidad actual");

        if (lot.getPurchasePrice() == null || lot.getSalePrice() == null
                || lot.getPurchasePrice().signum() < 0
                || lot.getSalePrice().signum() < 0) {
            throw new IllegalArgumentException("Los precios no pueden ser null ni negativos.");
        }

        validateDecimal(lot.getPurchasePrice(), "El precio de compra");
        validateDecimal(lot.getSalePrice(), "El precio de venta");

        if (lot.getAisle() != null && lot.getAisle().length() > 50) {
            throw new IllegalArgumentException(
                    "El pasillo no debe superar 50 caracteres.");
        }

        if (lot.getShelf() != null && lot.getShelf().length() > 50) {
            throw new IllegalArgumentException(
                    "El estante no debe superar 50 caracteres.");
        }
    }

    // valida que el valor pueda almacenarse en una columna DECIMAL(10,2)
    private void validateDecimal(BigDecimal value, String fieldName) {

        if (value == null) {
            throw new IllegalArgumentException(fieldName + " no puede ser null.");
        }

        if (value.stripTrailingZeros().scale() > 2
                || value.abs().compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException(
                    fieldName + " debe tener máximo 8 enteros y 2 decimales.");
        }
    }

    // convierte una fila de la base en un objeto Lot
    private Lot mapRow(ResultSet resultSet) throws SQLException {

        Lot lot = new Lot();

        lot.setId(resultSet.getInt("id_lote"));
        lot.setLotNumber(resultSet.getString("numero_lote"));
        lot.setProductId(resultSet.getInt("id_producto"));
        lot.setSupplierId(resultSet.getInt("id_proveedor"));

        Timestamp entryTimestamp = resultSet.getTimestamp("fecha_ingreso");
        if (entryTimestamp != null) {
            lot.setEntryDate(entryTimestamp.toLocalDateTime());
        }

        Date expiration = resultSet.getDate("fecha_vencimiento");
        if (expiration != null) {
            lot.setExpirationDate(expiration.toLocalDate());
        }

        lot.setInitialQuantity(resultSet.getBigDecimal("cantidad_inicial"));
        lot.setQuantity(resultSet.getBigDecimal("cantidad"));
        lot.setPurchasePrice(resultSet.getBigDecimal("precio_compra"));
        lot.setSalePrice(resultSet.getBigDecimal("precio_venta"));
        lot.setAisle(resultSet.getString("pasillo"));
        lot.setShelf(resultSet.getString("estante"));
        lot.setStatus(LotStatus.fromId(resultSet.getInt("id_estado")));

        return lot;
    }
}
