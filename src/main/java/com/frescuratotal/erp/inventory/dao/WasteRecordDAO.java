/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.dao;

/**
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee y guarda mermas en la tabla registro_mermas
 * El insert tiene una version que recibe la conexion para poder usarlo
 * dentro de una transaccion cuando el servicio lo necesite
 *
 * @author LUISA CAICEDO
 */
public class WasteRecordDAO {

    // consulta base para no repetirla
    private static final String SELECT_ALL = "SELECT * FROM registro_mermas";

    // guarda una merma nueva y devuelve el id que le puso la base
    public int insert(WasteRecord record) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return insert(connection, record);
        }
    }

    // misma accion pero con una conexion que ya esta abierta
    public int insert(Connection connection, WasteRecord record) throws SQLException {
        validate(record);

        String sql = "INSERT INTO registro_mermas "
                + "(id_lote, id_inspeccion, cantidad_perdida, motivo, usuario_registro) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, record.getLotId());

            // la inspeccion es opcional: si no hay se guarda NULL
            if (record.getInspectionId() != null) {
                statement.setInt(2, record.getInspectionId());
            } else {
                statement.setNull(2, Types.INTEGER);
            }

            statement.setBigDecimal(3, record.getQuantityLost());
            statement.setString(4, record.getReason());
            statement.setString(5, record.getUser());

            statement.executeUpdate();

            // lee el id que genero la base
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    record.setId(generatedId);
                    return generatedId;
                }
            }
        }

        throw new SQLException("No se pudo obtener el ID de la merma insertada.");
    }

    // todas las mermas, de la mas nueva a la mas vieja
    public List<WasteRecord> findAll() throws SQLException {
        String sql = SELECT_ALL + " ORDER BY fecha_registro DESC";
        List<WasteRecord> records = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                records.add(mapRow(resultSet));
            }
        }

        return records;
    }

    // las mermas de un lote
    public List<WasteRecord> findByLotId(int lotId) throws SQLException {
        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_lote = ? ORDER BY fecha_registro DESC";
        List<WasteRecord> records = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    records.add(mapRow(resultSet));
                }
            }
        }

        return records;
    }

    // revisa que la merma tenga los datos obligatorios
    private void validate(WasteRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("La merma no puede ser null.");
        }

        if (record.getLotId() <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        if (record.getInspectionId() != null && record.getInspectionId() <= 0) {
            throw new IllegalArgumentException("El ID de la inspeccion debe ser valido.");
        }

        if (record.getQuantityLost() == null || record.getQuantityLost().signum() <= 0) {
            throw new IllegalArgumentException("La cantidad perdida debe ser mayor que cero.");
        }
        validateDecimal(record.getQuantityLost());

        if (record.getReason() == null || record.getReason().isBlank()) {
            throw new IllegalArgumentException("La razon de la merma es obligatoria.");
        }

        // el usuario es opcional pero no puede pasar de 100 caracteres
        if (record.getUser() != null && record.getUser().length() > 100) {
            throw new IllegalArgumentException("El usuario no debe superar 100 caracteres.");
        }
    }

    // la columna es DECIMAL(10,2): maximo 8 enteros y 2 decimales
    private void validateDecimal(BigDecimal value) {
        if (value.stripTrailingZeros().scale() > 2
                || value.abs().compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "La cantidad perdida debe tener maximo 8 enteros y 2 decimales.");
        }
    }

    // convierte una fila de la base en un objeto WasteRecord
    private WasteRecord mapRow(ResultSet resultSet) throws SQLException {
        WasteRecord record = new WasteRecord();

        record.setId(resultSet.getInt("id_registro"));
        record.setLotId(resultSet.getInt("id_lote"));

        // si la columna estaba en NULL, wasNull() lo detecta
        int inspectionId = resultSet.getInt("id_inspeccion");
        if (!resultSet.wasNull()) {
            record.setInspectionId(inspectionId);
        }

        record.setQuantityLost(resultSet.getBigDecimal("cantidad_perdida"));
        record.setReason(resultSet.getString("motivo"));
        record.setUser(resultSet.getString("usuario_registro"));

        Timestamp registered = resultSet.getTimestamp("fecha_registro");
        if (registered != null) {
            record.setRegisteredAt(registered.toLocalDateTime());
        }

        return record;
    }
}