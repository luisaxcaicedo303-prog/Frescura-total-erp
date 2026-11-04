package com.frescuratotal.erp.sales.dao;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.DocumentType;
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
 * PROCESO: Guarda y busca clientes en la tabla clientes. Todas las
 * consultas usan signos ? para que nadie pueda meter SQL en los datos.
 *
 * @author LUISA CAICEDO
 */
public class CustomerDAO {

    // consulta base: trae el cliente con el nombre de su tipo (Mayorista o Minorista)
    private static final String SELECT_BASE =
            "SELECT c.id_cliente, c.nombre, c.tipo_documento, c.documento, "
            + "c.email, c.telefono, c.direccion, c.id_tipo, c.fecha_registro, "
            + "t.nombre AS tipo_nombre "
            + "FROM clientes c "
            + "JOIN tipos_cliente t ON t.id_tipo = c.id_tipo ";

    // GUARDAR UN CLIENTE NUEVO Y DEVOLVER SU ID
    public int insert(Customer customer) throws SQLException {

        String sql = "INSERT INTO clientes "
                + "(nombre, tipo_documento, documento, email, telefono, direccion, id_tipo) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, customer.getName());
            statement.setString(2, customer.getDocumentType().name());
            statement.setString(3, customer.getDocument());
            setNullableText(statement, 4, customer.getEmail());
            setNullableText(statement, 5, customer.getPhone());
            setNullableText(statement, 6, customer.getAddress());
            statement.setInt(7, customer.getCustomerTypeId());

            statement.executeUpdate();

            // MySQL devuelve el id que le puso al cliente
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("No se obtuvo el ID del cliente registrado.");
    }

    // REVISAR SI YA HAY UN CLIENTE CON ESE DOCUMENTO
    public boolean existsByDocument(String document) throws SQLException {

        String sql = "SELECT 1 FROM clientes WHERE documento = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, document);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // BUSCAR CLIENTE POR DOCUMENTO
    public Customer findByDocument(String document) throws SQLException {
        return findOne(SELECT_BASE + "WHERE c.documento = ?", document);
    }

    // BUSCAR CLIENTE POR ID
    public Customer findById(int id) throws SQLException {
        return findOne(SELECT_BASE + "WHERE c.id_cliente = ?", id);
    }

    // BUSCAR CLIENTES QUE TENGAN ESE TEXTO EN EL NOMBRE
    public List<Customer> findByName(String text) throws SQLException {
        return findMany(SELECT_BASE + "WHERE c.nombre LIKE ? ORDER BY c.nombre",
                "%" + escapeLike(text) + "%");
    }

    // LISTAR TODOS LOS CLIENTES EN ORDEN ALFABETICO
    public List<Customer> findAll() throws SQLException {
        return findMany(SELECT_BASE + "ORDER BY c.nombre");
    }

    // devuelve el primer cliente que encuentre o null si no hay
    private Customer findOne(String sql, Object parameter) throws SQLException {
        List<Customer> customers = findMany(sql, parameter);
        return customers.isEmpty() ? null : customers.get(0);
    }

    // corre la consulta con sus datos y arma la lista de clientes
    private List<Customer> findMany(String sql, Object... parameters) throws SQLException {

        List<Customer> customers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    customers.add(mapRow(resultSet));
                }
            }
        }

        return customers;
    }

    // CONVERTIR UNA FILA DE LA BASE DE DATOS EN UN CLIENTE
    // (InvoiceDAO tambien la usa para leer el cliente de la factura igual)
    static Customer mapRow(ResultSet resultSet) throws SQLException {

        Customer customer = new Customer();
        customer.setId(resultSet.getInt("id_cliente"));
        customer.setName(resultSet.getString("nombre"));
        customer.setDocumentType(DocumentType.fromCode(resultSet.getString("tipo_documento")));
        customer.setDocument(resultSet.getString("documento"));
        customer.setEmail(resultSet.getString("email"));
        customer.setPhone(resultSet.getString("telefono"));
        customer.setAddress(resultSet.getString("direccion"));
        customer.setCustomerTypeId(resultSet.getInt("id_tipo"));
        customer.setCustomerTypeName(resultSet.getString("tipo_nombre"));

        Timestamp registered = resultSet.getTimestamp("fecha_registro");
        if (registered != null) {
            customer.setRegistrationDate(registered.toLocalDateTime());
        }

        return customer;
    }

    // si el texto viene vacio guarda NULL en vez de un texto en blanco
    private void setNullableText(PreparedStatement statement, int index, String value)
            throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    // para que % y _ escritos por el usuario se busquen tal cual
    private String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
