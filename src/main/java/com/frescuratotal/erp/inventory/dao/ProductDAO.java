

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
import com.frescuratotal.erp.inventory.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProductDAO {

    private static final String SELECT_ALL =
            "SELECT * FROM productos";

    public int insert(Product product) throws SQLException {

        validate(product);

        String sql = "INSERT INTO productos "
                + "(nombre, descripcion, id_categoria, unidad_medida, precio_base) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, product.getName());
            statement.setString(2, product.getDescription());
            statement.setInt(3, product.getCategoryId());
            statement.setString(4, product.getUnit());
            statement.setBigDecimal(5, product.getBasePrice());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    product.setId(generatedId);
                    return generatedId;
                }
            }
        }

        throw new SQLException(
                "No se pudo obtener el ID del producto insertado."
        );
    }

    public List<Product> findAll() throws SQLException {

        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ALL + " ORDER BY nombre ASC");
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                products.add(mapRow(resultSet));
            }
        }

        return products;
    }

    public Product findById(int id) throws SQLException {

        String sql = SELECT_ALL + " WHERE id_producto = ?";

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

    public List<Product> findByName(String name) throws SQLException {

        String sql = SELECT_ALL + " WHERE nombre LIKE ?";

        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + name + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(mapRow(resultSet));
                }
            }
        }

        return products;
    }

    public List<Product> findByCategory(int categoryId) throws SQLException {

        String sql = SELECT_ALL + " WHERE id_categoria = ?";

        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, categoryId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(mapRow(resultSet));
                }
            }
        }

        return products;
    }

    /**
     * Consulta el nombre de la categoría de un producto.
     */
    public String findCategoryNameByProduct(int productId)
            throws SQLException {

        String sql = "SELECT c.nombre "
                + "FROM productos p "
                + "INNER JOIN categorias_producto c "
                + "ON p.id_categoria = c.id_categoria "
                + "WHERE p.id_producto = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("nombre");
                }
            }
        }

        return null;
    }

    /**
     * Comprueba que un proveedor esté activo y asociado
     * al producto indicado.
     */
    public boolean existsActiveSupplierProduct(
            int supplierId,
            int productId) throws SQLException {

        if (supplierId <= 0 || productId <= 0) {
            return false;
        }

        String sql = "SELECT 1 "
                + "FROM productos_proveedor pp "
                + "INNER JOIN proveedores p "
                + "ON pp.id_proveedor = p.id_proveedor "
                + "WHERE pp.id_proveedor = ? "
                + "AND pp.id_producto = ? "
                + "AND p.activo = TRUE "
                + "LIMIT 1";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);
            statement.setInt(2, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    /**
     * Proveedores ACTIVOS que suministran un producto (id -> nombre),
     * ordenados por nombre. Usa la tabla productos_proveedor.
     */
    public Map<Integer, String> findActiveSuppliersByProduct(int productId)
            throws SQLException {

        if (productId <= 0) {
            throw new IllegalArgumentException("El ID del producto debe ser valido.");
        }

        String sql = "SELECT p.id_proveedor, p.nombre "
                + "FROM productos_proveedor pp "
                + "INNER JOIN proveedores p "
                + "ON pp.id_proveedor = p.id_proveedor "
                + "WHERE pp.id_producto = ? "
                + "AND p.activo = TRUE "
                + "ORDER BY p.nombre ASC";

        Map<Integer, String> suppliers = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.put(resultSet.getInt("id_proveedor"),
                            resultSet.getString("nombre"));
                }
            }
        }

        return suppliers;
    }

    public boolean update(Product product) throws SQLException {

        validate(product);

        if (product.getId() <= 0) {
            throw new IllegalArgumentException(
                    "El ID del producto debe ser valido."
            );
        }

        String sql = "UPDATE productos SET nombre = ?, descripcion = ?, "
                + "id_categoria = ?, unidad_medida = ?, precio_base = ? "
                + "WHERE id_producto = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, product.getName());
            statement.setString(2, product.getDescription());
            statement.setInt(3, product.getCategoryId());
            statement.setString(4, product.getUnit());
            statement.setBigDecimal(5, product.getBasePrice());
            statement.setInt(6, product.getId());

            return statement.executeUpdate() > 0;
        }
    }

    private void validate(Product product) {

        if (product == null) {
            throw new IllegalArgumentException(
                    "El producto no puede ser null."
            );
        }

        if (product.getName() == null || product.getName().isBlank()
                || product.getName().length() > 255) {
            throw new IllegalArgumentException(
                    "El nombre es obligatorio y no debe superar 255 caracteres."
            );
        }

        if (product.getCategoryId() <= 0) {
            throw new IllegalArgumentException(
                    "La categoria debe tener un ID valido."
            );
        }

        if (product.getUnit() == null || product.getUnit().isBlank()
                || product.getUnit().length() > 20) {
            throw new IllegalArgumentException(
                    "La unidad de medida es obligatoria y no debe superar 20 caracteres."
            );
        }

        if (product.getBasePrice() != null
                && product.getBasePrice().signum() < 0) {
            throw new IllegalArgumentException(
                    "El precio base no puede ser negativo."
            );
        }
    }

    private Product mapRow(ResultSet resultSet) throws SQLException {

        Product product = new Product();

        product.setId(resultSet.getInt("id_producto"));
        product.setName(resultSet.getString("nombre"));
        product.setDescription(resultSet.getString("descripcion"));
        product.setCategoryId(resultSet.getInt("id_categoria"));
        product.setUnit(resultSet.getString("unidad_medida"));
        product.setBasePrice(resultSet.getBigDecimal("precio_base"));

        return product;
    }
}
