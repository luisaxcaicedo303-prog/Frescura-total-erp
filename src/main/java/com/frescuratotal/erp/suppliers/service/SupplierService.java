package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.dao.SupplierDAO;
import com.frescuratotal.erp.suppliers.model.Supplier;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * PROCESO: Maneja las reglas del directorio de proveedores: revisa NIT,
 * correo y telefono, evita NIT repetidos y permite activar o desactivar.
 *
 * @author LUISA CAICEDO
 */
public class SupplierService {

    // El NIT puede llevar letras, numeros y guiones
    private static final Pattern NIT_PATTERN =
            Pattern.compile("^[A-Za-z0-9-]{5,20}$");

    // El telefono puede llevar numeros, espacios, + y guiones
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+() -]{7,20}$");

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SupplierDAO supplierDAO;

    // Recibe desde afuera lo que necesita.
    public SupplierService() {
        this(new SupplierDAO());
    }

    // Recibe desde afuera lo que necesita (sirve para las pruebas).
    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    // Registra un proveedor nuevo.
    public int registerSupplier(Supplier supplier) throws SQLException {

        validateSupplier(supplier);
        cleanSupplier(supplier);

        if (supplierDAO.nitExists(supplier.getNit())) {
            throw new IllegalStateException(
                    "Ya existe un proveedor con ese NIT."
            );
        }

        return supplierDAO.create(supplier);
    }

    // Consulta todos los proveedores.
    public List<Supplier> findAllSuppliers() throws SQLException {
        return supplierDAO.findAll();
    }

    // Busca proveedores por nombre o NIT.
    public List<Supplier> searchSuppliers(String searchTerm)
            throws SQLException {

        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return supplierDAO.findAll();
        }

        return supplierDAO.search(searchTerm.trim());
    }

    // Consulta un proveedor por su identificador.
    public Supplier findSupplierById(int supplierId) throws SQLException {

        if (supplierId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del proveedor no es valido."
            );
        }

        return supplierDAO.findById(supplierId);
    }

    // Consulta un proveedor por su NIT.
    public Supplier findSupplierByNit(String nit) throws SQLException {

        if (nit == null || nit.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe ingresar un NIT."
            );
        }

        return supplierDAO.findByNit(nit.trim());
    }

    // Actualiza los datos de un proveedor.
    public boolean updateSupplier(Supplier supplier) throws SQLException {

        validateSupplier(supplier);

        if (supplier.getId() <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del proveedor no es valido."
            );
        }

        cleanSupplier(supplier);

        Supplier existingSupplier = supplierDAO.findById(supplier.getId());

        if (existingSupplier == null) {
            throw new IllegalStateException(
                    "El proveedor no existe."
            );
        }

        if (supplierDAO.nitExists(supplier.getNit(), supplier.getId())) {
            throw new IllegalStateException(
                    "Otro proveedor ya tiene ese NIT."
            );
        }

        return supplierDAO.update(supplier);
    }

    // Activa o desactiva un proveedor.
    public boolean updateSupplierStatus(
            int supplierId,
            boolean active) throws SQLException {

        if (supplierId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del proveedor no es valido."
            );
        }

        Supplier supplier = supplierDAO.findById(supplierId);

        if (supplier == null) {
            throw new IllegalStateException(
                    "El proveedor no existe."
            );
        }

        return supplierDAO.updateStatus(supplierId, active);
    }

    // Verifica los datos del proveedor antes de guardarlos.
    public void validateSupplier(Supplier supplier) {

        if (supplier == null) {
            throw new IllegalArgumentException(
                    "Los datos del proveedor son obligatorios."
            );
        }

        String name = clean(supplier.getName());
        String nit = clean(supplier.getNit());
        String email = clean(supplier.getEmail());
        String phone = clean(supplier.getPhone());

        if (name == null) {
            throw new IllegalArgumentException(
                    "El nombre del proveedor es obligatorio."
            );
        }

        if (name.length() > 255) {
            throw new IllegalArgumentException(
                    "El nombre es muy largo (maximo 255 caracteres)."
            );
        }

        if (nit == null) {
            throw new IllegalArgumentException(
                    "El NIT del proveedor es obligatorio."
            );
        }

        if (!NIT_PATTERN.matcher(nit).matches()) {
            throw new IllegalArgumentException(
                    "El NIT solo puede tener letras, numeros y guiones "
                    + "(entre 5 y 20 caracteres)."
            );
        }

        if (email == null) {
            throw new IllegalArgumentException(
                    "El correo electronico es obligatorio."
            );
        }

        if (email.length() > 100
                || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "El correo electronico no tiene un formato valido."
            );
        }

        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException(
                    "El telefono solo puede tener numeros, espacios, + y guiones "
                    + "(entre 7 y 20 caracteres)."
            );
        }

        String contact = clean(supplier.getContactPerson());

        if (contact != null && contact.length() > 100) {
            throw new IllegalArgumentException(
                    "La persona de contacto es muy larga (maximo 100 caracteres)."
            );
        }
    }

    // Quita espacios sobrantes. Los datos opcionales vacios quedan en vacio.
    private void cleanSupplier(Supplier supplier) {
        supplier.setName(clean(supplier.getName()));
        supplier.setNit(clean(supplier.getNit()));
        supplier.setEmail(clean(supplier.getEmail()));
        supplier.setContactPerson(clean(supplier.getContactPerson()));
        supplier.setPhone(clean(supplier.getPhone()));
        supplier.setAddress(clean(supplier.getAddress()));
    }

    // Devuelve el texto sin espacios o vacio si queda vacio.
    private String clean(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();

        return trimmed.isEmpty() ? null : trimmed;
    }
}
