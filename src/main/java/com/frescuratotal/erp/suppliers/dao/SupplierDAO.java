
package com.frescuratotal.erp.suppliers.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.suppliers.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Guarda y consulta los proveedores en la base de datos.
 *
 * @author LUISA CAICEDO
 */
public class SupplierDAO {

    // Registra un proveedor nuevo y devuelve su identificador
    public int create(Supplier supplier) throws SQLException {

        String sql = "INSERT INTO proveedores "
                + "(nombre, nit, persona_contacto, email, telefono, direccion, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, supplier.getName());
            statement.setString(2, supplier.getNit());
            statement.setString(3, supplier.getContactPerson());
            statement.setString(4, supplier.getEmail());
            statement.setString(5, supplier.getPhone());
            statement.setString(6, supplier.getAddress());
            statement.setBoolean(7, supplier.isActive());

            statement.executeUpdate();

            // Recupera el identificador generado por la base de datos
            try (ResultSet resultSet = statement.getGeneratedKeys()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }

        return -1;
    }

    // Consulta todos los proveedores registrados
    public List<Supplier> findAll() throws SQLException {

        String sql = "SELECT * FROM proveedores ORDER BY nombre";

        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            // Recorre los resultados y los convierte en objetos Supplier
            while (resultSet.next()) {
                suppliers.add(mapSupplier(resultSet));
            }
        }

        return suppliers;
    }

    // Busca un proveedor por su identificador
    public Supplier findById(int id) throws SQLException {

        String sql = "SELECT * FROM proveedores WHERE id_proveedor = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapSupplier(resultSet);
                }
            }
        }

        return null;
    }

    // Busca proveedores por nombre o NIT
    public List<Supplier> search(String searchTerm) throws SQLException {

        String sql = "SELECT * FROM proveedores "
                + "WHERE nombre LIKE ? OR nit LIKE ? "
                + "ORDER BY nombre";

        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchValue = "%" + searchTerm.trim() + "%";

            statement.setString(1, searchValue);
            statement.setString(2, searchValue);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.add(mapSupplier(resultSet));
                }
            }
        }

        return suppliers;
    }

    // Busca un proveedor por su NIT
    public Supplier findByNit(String nit) throws SQLException {

        String sql = "SELECT * FROM proveedores WHERE nit = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nit);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapSupplier(resultSet);
                }
            }
        }

        return null;
    }

    // Comprueba si un NIT ya esta registrado
    public boolean nitExists(String nit) throws SQLException {

        String sql = "SELECT COUNT(*) FROM proveedores WHERE nit = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nit);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Comprueba si otro proveedor tiene el mismo NIT
    public boolean nitExists(String nit, int supplierId) throws SQLException {

        String sql = "SELECT COUNT(*) FROM proveedores "
                + "WHERE nit = ? AND id_proveedor <> ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nit);
            statement.setInt(2, supplierId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Actualiza los datos de un proveedor
    public boolean update(Supplier supplier) throws SQLException {

        String sql = "UPDATE proveedores SET "
                + "nombre = ?, nit = ?, persona_contacto = ?, "
                + "email = ?, telefono = ?, direccion = ? "
                + "WHERE id_proveedor = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, supplier.getName());
            statement.setString(2, supplier.getNit());
            statement.setString(3, supplier.getContactPerson());
            statement.setString(4, supplier.getEmail());
            statement.setString(5, supplier.getPhone());
            statement.setString(6, supplier.getAddress());
            statement.setInt(7, supplier.getId());

            return statement.executeUpdate() > 0;
        }
    }

    // Activa o desactiva un proveedor
    public boolean updateStatus(int supplierId, boolean active) throws SQLException {

        String sql = "UPDATE proveedores SET activo = ? "
                + "WHERE id_proveedor = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setInt(2, supplierId);

            return statement.executeUpdate() > 0;
        }
    }

    // Convierte los datos de la base de datos en un objeto Supplier
    private Supplier mapSupplier(ResultSet resultSet) throws SQLException {

        Supplier supplier = new Supplier();

        supplier.setId(resultSet.getInt("id_proveedor"));
        supplier.setName(resultSet.getString("nombre"));
        supplier.setNit(resultSet.getString("nit"));
        supplier.setContactPerson(resultSet.getString("persona_contacto"));
        supplier.setEmail(resultSet.getString("email"));
        supplier.setPhone(resultSet.getString("telefono"));
        supplier.setAddress(resultSet.getString("direccion"));
        supplier.setActive(resultSet.getBoolean("activo"));

        // Convierte la fecha de la base de datos al formato de Java
        Timestamp registrationDate = resultSet.getTimestamp("fecha_registro");

        if (registrationDate != null) {
            supplier.setRegistrationDate(registrationDate.toLocalDateTime());
        }

        return supplier;
    }
}
