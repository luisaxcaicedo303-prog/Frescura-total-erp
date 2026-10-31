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
import com.frescuratotal.erp.inventory.model.QualityInspection;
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
 * Lee y guarda inspecciones de calidad en la tabla inspecciones_calidad
 * El insert tiene una version que recibe la conexion para poder usarlo
 * dentro de una transaccion cuando el servicio lo necesite
 *
 * @author LUISA CAICEDO
 */
public class QualityInspectionDAO {

    // consulta base para no repetirla
    private static final String SELECT_ALL = "SELECT * FROM inspecciones_calidad";

    // guarda una inspeccion nueva y devuelve el id que le puso la base
    public int insert(QualityInspection inspection) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return insert(connection, inspection);
        }
    }

    // misma accion pero con una conexion que ya esta abierta
    public int insert(Connection connection, QualityInspection inspection) throws SQLException {
        validate(inspection);

        String sql = "INSERT INTO inspecciones_calidad "
                + "(id_lote, resultado, nombre_inspector, motivo_rechazo, notas, id_usuario) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, inspection.getLotId());
            statement.setString(2, inspection.getResult());
            statement.setString(3, inspection.getInspectorName());
            statement.setString(4, inspection.getRejectionReason());
            statement.setString(5, inspection.getNotes());

            // el usuario es opcional: si no existe se guarda NULL
            if (inspection.getUserId() != null) {
                statement.setInt(6, inspection.getUserId());
            } else {
                statement.setNull(6, Types.INTEGER);
            }

            statement.executeUpdate();

            // lee el id que genero la base
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    inspection.setId(generatedId);
                    return generatedId;
                }
            }
        }

        throw new SQLException("No se pudo obtener el ID de la inspeccion insertada.");
    }

    // todas las inspecciones, de la mas nueva a la mas vieja
    public List<QualityInspection> findAll() throws SQLException {
        String sql = SELECT_ALL + " ORDER BY fecha_inspeccion DESC";
        List<QualityInspection> inspections = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                inspections.add(mapRow(resultSet));
            }
        }

        return inspections;
    }

    // busca una inspeccion por su ID
    public QualityInspection findById(int inspectionId) throws SQLException {
        if (inspectionId <= 0) {
            throw new IllegalArgumentException("El ID de la inspeccion debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_inspeccion = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, inspectionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // todas las inspecciones realizadas a un lote
    public List<QualityInspection> findByLotId(int lotId) throws SQLException {
        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_lote = ? ORDER BY fecha_inspeccion DESC";
        List<QualityInspection> inspections = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    inspections.add(mapRow(resultSet));
                }
            }
        }

        return inspections;
    }

    // busca las inspecciones segun su resultado
    public List<QualityInspection> findByResult(String result) throws SQLException {
        validateResult(result);

        String sql = SELECT_ALL + " WHERE resultado = ? ORDER BY fecha_inspeccion DESC";
        List<QualityInspection> inspections = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, result);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    inspections.add(mapRow(resultSet));
                }
            }
        }

        return inspections;
    }

    // revisa que la inspeccion tenga los datos obligatorios
    private void validate(QualityInspection inspection) {
        if (inspection == null) {
            throw new IllegalArgumentException("La inspeccion no puede ser null.");
        }

        if (inspection.getLotId() <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        validateResult(inspection.getResult());

        if (inspection.getInspectorName() == null
                || inspection.getInspectorName().isBlank()
                || inspection.getInspectorName().length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre del inspector es obligatorio y no debe superar 100 caracteres.");
        }

        if ("Rechazado".equals(inspection.getResult())
                && (inspection.getRejectionReason() == null
                || inspection.getRejectionReason().isBlank())) {
            throw new IllegalArgumentException(
                    "El motivo del rechazo es obligatorio cuando el lote es rechazado.");
        }

        if (inspection.getUserId() != null && inspection.getUserId() <= 0) {
            throw new IllegalArgumentException("El ID del usuario debe ser valido.");
        }
    }

    // valida los valores permitidos por el ENUM de MySQL
    private void validateResult(String result) {
        if (!"Aprobado".equals(result) && !"Rechazado".equals(result)) {
            throw new IllegalArgumentException(
                    "El resultado debe ser Aprobado o Rechazado.");
        }
    }

    // convierte una fila de la base en un objeto QualityInspection
    private QualityInspection mapRow(ResultSet resultSet) throws SQLException {
        QualityInspection inspection = new QualityInspection();

        inspection.setId(resultSet.getInt("id_inspeccion"));
        inspection.setLotId(resultSet.getInt("id_lote"));
        inspection.setResult(resultSet.getString("resultado"));
        inspection.setInspectorName(resultSet.getString("nombre_inspector"));
        inspection.setRejectionReason(resultSet.getString("motivo_rechazo"));
        inspection.setNotes(resultSet.getString("notas"));

        // si id_usuario estaba en NULL, conserva null en el objeto
        int userId = resultSet.getInt("id_usuario");
        if (!resultSet.wasNull()) {
            inspection.setUserId(userId);
        }

        Timestamp inspectionDate = resultSet.getTimestamp("fecha_inspeccion");
        if (inspectionDate != null) {
            inspection.setInspectionDate(inspectionDate.toLocalDateTime());
        }

        return inspection;
    }
}
