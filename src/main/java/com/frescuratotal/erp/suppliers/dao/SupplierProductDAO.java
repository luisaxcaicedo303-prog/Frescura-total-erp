package com.frescuratotal.erp.suppliers.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.suppliers.model.SupplierProduct;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Consulta y cambia en la base de datos los productos que
 * suministra cada proveedor.
 *
 * @author LUISA CAICEDO
 */
public class SupplierProductDAO {

    // Consulta base del catalogo: proveedor, producto y su categoria
    private static final String CATALOG_SELECT =
            "SELECT pp.id_proveedor, pp.id_producto, "
            + "p.nombre AS nombre_producto, pr.nombre AS nombre_proveedor, "
            + "c.nombre AS nombre_categoria, p.unidad_medida, p.precio_base "
            + "FROM productos_proveedor pp "
            + "INNER JOIN productos p ON pp.id_producto = p.id_producto "
            + "INNER JOIN proveedores pr ON pp.id_proveedor = pr.id_proveedor "
            + "INNER JOIN categorias_producto c ON p.id_categoria = c.id_categoria ";

    // Consulta todos los productos que suministra un proveedor
    public List<SupplierProduct> findProductsBySupplier(int supplierId)
            throws SQLException {

        String sql = CATALOG_SELECT
                + "WHERE pp.id_proveedor = ? "
                + "ORDER BY p.nombre";

        List<SupplierProduct> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(mapSupplierProduct(resultSet));
                }
            }
        }

        return products;
    }

    // Consulta los proveedores activos que pueden suministrar un producto
    public List<SupplierProduct> findSuppliersByProduct(int productId)
            throws SQLException {

        String sql = CATALOG_SELECT
                + "WHERE pp.id_producto = ? AND pr.activo = TRUE "
                + "ORDER BY pr.nombre";

        List<SupplierProduct> suppliers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.add(mapSupplierProduct(resultSet));
                }
            }
        }

        return suppliers;
    }

    // Consulta los proveedores activos y productos que coinciden con una busqueda
    public List<SupplierProduct> searchByProductName(String productName)
            throws SQLException {

        String sql = CATALOG_SELECT
                + "WHERE p.nombre LIKE ? AND pr.activo = TRUE "
                + "ORDER BY p.nombre, pr.nombre";

        List<SupplierProduct> results = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + productName.trim() + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    results.add(mapSupplierProduct(resultSet));
                }
            }
        }

        return results;
    }

    // Asocia un producto con un proveedor
    public boolean addProductToSupplier(int supplierId, int productId)
            throws SQLException {

        String sql = "INSERT INTO productos_proveedor "
                + "(id_proveedor, id_producto) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);
            statement.setInt(2, productId);

            return statement.executeUpdate() > 0;
        }
    }

    // Quita un producto del catalogo de un proveedor
    public boolean removeProductFromSupplier(int supplierId, int productId)
            throws SQLException {

        String sql = "DELETE FROM productos_proveedor "
                + "WHERE id_proveedor = ? AND id_producto = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);
            statement.setInt(2, productId);

            return statement.executeUpdate() > 0;
        }
    }

    // Devuelve el nombre de un producto o vacio si no existe
    public String findProductName(int productId) throws SQLException {
        String sql = "SELECT nombre FROM productos WHERE id_producto = ?";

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

    // Comprueba si un producto ya esta asociado con un proveedor
    public boolean productIsAssociated(int supplierId, int productId)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM productos_proveedor "
                + "WHERE id_proveedor = ? AND id_producto = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);
            statement.setInt(2, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Cuenta solamente los proveedores activos que ofrecen un producto.
    // Se utiliza para evitar dejar un producto sin proveedores disponibles.
    public int countActiveSuppliersByProduct(int productId) throws SQLException {

        String sql = "SELECT COUNT(*) FROM productos_proveedor pp "
                + "INNER JOIN proveedores pr "
                + "ON pp.id_proveedor = pr.id_proveedor "
                + "WHERE pp.id_producto = ? AND pr.activo = TRUE";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }

        return 0;
    }

    // Cuenta los lotes que un proveedor ya entrego de un producto
    public int countLotsBySupplierAndProduct(int supplierId, int productId)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM lotes_inventario "
                + "WHERE id_proveedor = ? AND id_producto = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, supplierId);
            statement.setInt(2, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }

        return 0;
    }

    // Convierte los resultados de la consulta en un objeto SupplierProduct
    private SupplierProduct mapSupplierProduct(ResultSet resultSet)
            throws SQLException {

        SupplierProduct supplierProduct = new SupplierProduct();

        supplierProduct.setSupplierId(resultSet.getInt("id_proveedor"));
        supplierProduct.setProductId(resultSet.getInt("id_producto"));
        supplierProduct.setSupplierName(resultSet.getString("nombre_proveedor"));
        supplierProduct.setProductName(resultSet.getString("nombre_producto"));
        supplierProduct.setCategoryName(resultSet.getString("nombre_categoria"));
        supplierProduct.setUnitOfMeasure(resultSet.getString("unidad_medida"));
        supplierProduct.setBasePrice(resultSet.getBigDecimal("precio_base"));

        return supplierProduct;
    }
}
