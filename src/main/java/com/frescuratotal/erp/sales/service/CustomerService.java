package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.sales.dao.CustomerDAO;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.CustomerType;
import com.frescuratotal.erp.sales.model.DocumentType;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * PROCESO: Reglas de los clientes: los datos obligatorios, que el documento
 * este bien escrito, que no se repita, y que sea mayorista o minorista.
 *
 * @author LUISA CAICEDO
 */
public class CustomerService {

    // diario del programa (logs/erp.log)
    private static final Logger LOG = AppLogger.get(CustomerService.class);

    // largos maximos que permiten las columnas de la tabla
    private static final int MAX_NAME = 255;
    private static final int MAX_EMAIL = 100;
    private static final int MAX_PHONE = 20;

    // como debe verse un correo y un telefono
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9 ()+-]{7,20}$");

    private final CustomerDAO customerDAO;

    // uso normal: crea su propio DAO
    public CustomerService() {
        this(new CustomerDAO());
    }

    // el DAO llega desde afuera para facilitar las pruebas
    public CustomerService(CustomerDAO customerDAO) {
        this.customerDAO = Objects.requireNonNull(customerDAO);
    }

    // revisa los datos, mira que no este repetido y lo guarda. Devuelve el id nuevo.
    public int registerCustomer(Customer customer) throws SQLException {

        validate(customer);

        if (customerDAO.existsByDocument(customer.getDocument())) {
            throw new IllegalStateException("Ya existe un cliente con el documento "
                    + customer.getDocument() + ".");
        }

        try {
            int id = customerDAO.insert(customer);
            LOG.info("Cliente registrado: id=" + id + ", documento=" + customer.getDocument());
            return id;

        } catch (SQLIntegrityConstraintViolationException e) {
            // otro usuario guardo el mismo documento un momentico antes
            throw new IllegalStateException("Ya existe un cliente con el documento "
                    + customer.getDocument() + ".", e);
        }
    }

    // busca un cliente por documento
    public Customer findByDocument(String document) throws SQLException {
        String value = clean(document);
        if (value == null) {
            throw new IllegalArgumentException("Debe escribir el numero de documento.");
        }
        return customerDAO.findByDocument(value);
    }

    // busca clientes por una parte del nombre
    public List<Customer> findByName(String text) throws SQLException {
        String value = clean(text);
        if (value == null || value.length() < 2) {
            throw new IllegalArgumentException("Escriba al menos 2 letras del nombre.");
        }
        return customerDAO.findByName(value);
    }

    // trae todos los clientes
    public List<Customer> findAll() throws SQLException {
        return customerDAO.findAll();
    }

    // limpia los textos y revisa cada dato; si algo esta mal avisa con un error
    void validate(Customer customer) {

        if (customer == null) {
            throw new IllegalArgumentException("Los datos del cliente son obligatorios.");
        }

        // quita espacios de sobra
        customer.setName(clean(customer.getName()));
        customer.setDocument(clean(customer.getDocument()));
        customer.setEmail(clean(customer.getEmail()));
        customer.setPhone(clean(customer.getPhone()));
        customer.setAddress(clean(customer.getAddress()));

        // nombre
        requireText(customer.getName(), "El nombre o razon social es obligatorio.");
        if (customer.getName().length() > MAX_NAME) {
            throw new IllegalArgumentException("El nombre no puede superar "
                    + MAX_NAME + " caracteres.");
        }

        // tipo y numero de documento
        DocumentType type = customer.getDocumentType();
        if (type == null) {
            throw new IllegalArgumentException("El tipo de documento es obligatorio.");
        }

        requireText(customer.getDocument(), "El numero de documento es obligatorio.");
        if (!type.isValidNumber(customer.getDocument())) {
            throw new IllegalArgumentException("Documento no valido para " + type.name()
                    + ": " + type.getFormatHint() + ".");
        }

        // correo (opcional, pero si lo escriben debe estar bien)
        if (customer.getEmail() != null
                && (customer.getEmail().length() > MAX_EMAIL
                    || !EMAIL.matcher(customer.getEmail()).matches())) {
            throw new IllegalArgumentException("El correo electronico no es valido.");
        }

        // telefono (opcional, pero si lo escriben debe estar bien)
        if (customer.getPhone() != null
                && (customer.getPhone().length() > MAX_PHONE
                    || !PHONE.matcher(customer.getPhone()).matches())) {
            throw new IllegalArgumentException(
                    "El telefono debe tener entre 7 y 20 caracteres (numeros, espacios, + - o parentesis).");
        }

        // la direccion sale en la factura y despues sirve para las entregas
        requireText(customer.getAddress(), "La direccion es obligatoria.");

        // falla si el tipo no es 1 (mayorista) o 2 (minorista)
        CustomerType.fromId(customer.getCustomerTypeId());
    }

    // si el texto esta vacio avisa con el mensaje
    private void requireText(String value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }

    // quita espacios de sobra; si queda vacio devuelve null
    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        return trimmed.isEmpty() ? null : trimmed;
    }
}
