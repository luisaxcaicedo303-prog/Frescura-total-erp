

package com.frescuratotal.erp.inventory.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Lee de la base de datos las categorias de producto (frutas,
 * lacteos, etc.).
 *
 * @author LUISA CAICEDO
 */
public class CategoryDAO {

    // consulta base para no repetirla
    private static final String SELECT_ALL =
            "SELECT * FROM categorias_producto";

    // consulta todas las categorias
    public List<Category> findAll() throws SQLException {

        List<Category> categories = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ALL + " ORDER BY nombre ASC");
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                categories.add(mapRow(resultSet));
            }
        }

        return categories;
    }

    // busca una categoria por su id
    public Category findById(int id) throws SQLException {

        String sql = SELECT_ALL + " WHERE id_categoria = ?";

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

    // busca categorias por su nombre
    public List<Category> findByName(String name) throws SQLException {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la categoria no puede estar vacio.");
        }

        String sql = SELECT_ALL + " WHERE nombre LIKE ?";

        List<Category> categories = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + name + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    categories.add(mapRow(resultSet));
                }
            }
        }

        return categories;
    }

    // convierte una fila de la base en un objeto Category
    private Category mapRow(ResultSet resultSet) throws SQLException {

        Category category = new Category();

        category.setId(resultSet.getInt("id_categoria"));
        category.setName(resultSet.getString("nombre"));
        category.setDescription(resultSet.getString("descripcion"));

        return category;
    }
}
