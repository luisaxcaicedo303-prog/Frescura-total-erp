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
import com.frescuratotal.erp.inventory.model.QuarantineRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee y guarda registros en la tabla registro_cuarentena
 * Los metodos que cambian datos tienen una version que recibe la conexion,
 * para poder usarlos dentro de una transaccion cuando el servicio lo necesite
 */
public class QuarantineRecordDAO {

    // consulta base para no repetirla
    private static final String SELECT_ALL = "SELECT * FROM registro_cuarentena";

    // guarda un registro nuevo y devuelve el id que le puso la base
    public int insert(QuarantineRecord record) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return insert(connection, record);
        }
    }

    // misma accion pero con una conexion que ya esta abierta
    public int insert(Connection connection, QuarantineRecord record) throws SQLException {
        validate(record);

        String sql = "INSERT INTO registro_cuarentena (id_lote, motivo, usuario) "
                + "VALUES (?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, record.getLotId());
            statement.setString(2, record.getReason());
            statement.setString(3, record.getUser());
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

        throw new SQLException("No se pudo obtener el ID del registro de cuarentena.");
    }

    // todos los registros de un lote, del mas nuevo al mas viejo
    public List<QuarantineRecord> findByLotId(int lotId) throws SQLException {
        checkLotId(lotId);

        String sql = SELECT_ALL + " WHERE id_lote = ? ORDER BY fecha_registro DESC";
        List<QuarantineRecord> records = new ArrayList<>();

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

    // el registro que todavia espera al inspector (o null si no hay)
    public QuarantineRecord findActiveByLotId(int lotId) throws SQLException {
        checkLotId(lotId);

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return queryActiveByLotId(connection, lotId, false);
        }
    }

    // busca Y BLOQUEA el registro (FOR UPDATE) usando la conexion de una transaccion
    // solo tiene sentido dentro de una transaccion abierta
    public QuarantineRecord findActiveByLotIdForUpdate(Connection connection, int lotId)
            throws SQLException {
        checkLotId(lotId);

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        return queryActiveByLotId(connection, lotId, true);
    }

    // consulta comun; solo agrega FOR UPDATE cuando se pide
    private QuarantineRecord queryActiveByLotId(Connection connection, int lotId,
            boolean lock) throws SQLException {
        String sql = SELECT_ALL + " WHERE id_lote = ? AND resuelta = FALSE "
                + "ORDER BY fecha_registro DESC LIMIT 1" + (lock ? " FOR UPDATE" : "");

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // marca un registro como resuelto y dice si lo encontro
    public boolean resolve(int recordId, String notes) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return resolve(connection, recordId, notes);
        }
    }

    // misma accion pero con una conexion que ya esta abierta
    public boolean resolve(Connection connection, int recordId, String notes) throws SQLException {
        if (recordId <= 0) {
            throw new IllegalArgumentException("El ID del registro debe ser valido.");
        }

        // solo cierra registros que siguen abiertos
        String sql = "UPDATE registro_cuarentena "
                + "SET resuelta = TRUE, fecha_resolucion = NOW(), notas_resolucion = ? "
                + "WHERE id_registro = ? AND resuelta = FALSE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, notes);
            statement.setInt(2, recordId);
            return statement.executeUpdate() > 0;
        }
    }

    // revisa que el registro tenga los datos obligatorios
    private void validate(QuarantineRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("El registro no puede ser null.");
        }
        checkLotId(record.getLotId());

        if (record.getReason() == null || record.getReason().isBlank()) {
            throw new IllegalArgumentException("El motivo de la cuarentena es obligatorio.");
        }
        if (record.getUser() == null || record.getUser().isBlank()
                || record.getUser().length() > 100) {
            throw new IllegalArgumentException(
                    "El usuario es obligatorio y no debe superar 100 caracteres.");
        }
    }

    private void checkLotId(int lotId) {
        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }
    }

    // convierte una fila de la base en un objeto QuarantineRecord
    private QuarantineRecord mapRow(ResultSet resultSet) throws SQLException {
        QuarantineRecord record = new QuarantineRecord();

        record.setId(resultSet.getInt("id_registro"));
        record.setLotId(resultSet.getInt("id_lote"));
        record.setReason(resultSet.getString("motivo"));
        record.setUser(resultSet.getString("usuario"));
        record.setResolved(resultSet.getBoolean("resuelta"));
        record.setResolutionNotes(resultSet.getString("notas_resolucion"));

        Timestamp registered = resultSet.getTimestamp("fecha_registro");
        if (registered != null) {
            record.setRegisteredAt(registered.toLocalDateTime());
        }

        Timestamp resolvedAt = resultSet.getTimestamp("fecha_resolucion");
        if (resolvedAt != null) {
            record.setResolvedAt(resolvedAt.toLocalDateTime());
        }

        return record;
    }
}