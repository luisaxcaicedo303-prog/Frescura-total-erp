package com.frescuratotal.erp.inventory.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.ShelfAvailability;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PROCESO: Consulta la ubicacion dentro de la bodega: secciones, pasillos
 * y estantes con espacio libre.
 *
 * @author LUISA CAICEDO
 */
public class WarehouseLocationDAO {

    // busca la seccion que lleva el nombre de la categoria
    public Map<Integer, String> findSectionByCategory(String categoryName)
            throws SQLException {

        if (categoryName == null || categoryName.isBlank()) {
            throw new IllegalArgumentException(
                    "La categoria del producto es obligatoria.");
        }

        String sql = "SELECT id_seccion, nombre "
                + "FROM secciones_bodega "
                + "WHERE activa = 1 "
                + "AND LOWER(TRIM(nombre)) = LOWER(TRIM(?))";

        Map<Integer, String> section = new LinkedHashMap<>();

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, categoryName.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    section.put(
                            resultSet.getInt("id_seccion"),
                            resultSet.getString("nombre"));
                }
            }
        }

        return section;
    }

    // pasillos activos de una seccion (id y codigo)
    public Map<Integer, String> findAislesBySection(int sectionId)
            throws SQLException {

        if (sectionId <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar una seccion valida.");
        }

        String sql = "SELECT id_pasillo, codigo "
                + "FROM pasillos_bodega "
                + "WHERE id_seccion = ? "
                + "AND activo = 1 "
                + "ORDER BY codigo ASC";

        Map<Integer, String> aisles = new LinkedHashMap<>();

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    aisles.put(
                            resultSet.getInt("id_pasillo"),
                            resultSet.getString("codigo"));
                }
            }
        }

        return aisles;
    }

    // estantes activos de un pasillo con posiciones libres
    // los que tienen mas espacio salen primero
    public List<ShelfAvailability> findShelvesByAisle(int aisleId)
            throws SQLException {

        if (aisleId <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un pasillo valido.");
        }

        String sql = "SELECT e.id_estante, "
                + "e.codigo, "
                + "e.nombre, "
                + "e.capacidad_posiciones, "
                + "COALESCE(SUM(l.posiciones_ocupadas), 0) "
                + "AS posiciones_ocupadas, "
                + "(e.capacidad_posiciones - "
                + "COALESCE(SUM(l.posiciones_ocupadas), 0)) "
                + "AS posiciones_disponibles "
                + "FROM estantes_bodega e "
                + "LEFT JOIN lotes_inventario l "
                + "ON e.id_estante = l.id_estante "
                + "AND l.cantidad > 0 "
                + "WHERE e.id_pasillo = ? "
                + "AND e.activo = 1 "
                + "GROUP BY e.id_estante, e.codigo, e.nombre, "
                + "e.capacidad_posiciones "
                + "HAVING posiciones_disponibles > 0 "
                + "ORDER BY posiciones_disponibles DESC, e.codigo ASC";

        List<ShelfAvailability> shelves = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, aisleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    shelves.add(new ShelfAvailability(
                            resultSet.getInt("id_estante"),
                            resultSet.getString("codigo"),
                            resultSet.getString("nombre"),
                            resultSet.getInt("capacidad_posiciones"),
                            resultSet.getInt("posiciones_ocupadas"),
                            resultSet.getInt("posiciones_disponibles")));
                }
            }
        }

        return shelves;
    }
}
