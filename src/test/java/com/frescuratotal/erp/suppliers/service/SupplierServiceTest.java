package com.frescuratotal.erp.suppliers.service;

import com.frescuratotal.erp.suppliers.model.Supplier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * PROCESO: Prueba las validaciones de los datos de un proveedor (nombre,
 * NIT, correo y telefono).
 *
 * @author LUISA CAICEDO
 */
class SupplierServiceTest {

    private final SupplierService service = new SupplierService();

    @Test
    void acceptsValidSupplier() {
        Supplier supplier = validSupplier();
        assertDoesNotThrow(() -> service.validateSupplier(supplier));
    }

    @Test
    void rejectsNullSupplier() {
        assertThrows(IllegalArgumentException.class,
                () -> service.validateSupplier(null));
    }

    @Test
    void rejectsBlankSupplierName() {
        Supplier supplier = validSupplier();
        supplier.setName("   ");
        assertThrows(IllegalArgumentException.class,
                () -> service.validateSupplier(supplier));
    }

    @Test
    void rejectsInvalidNit() {
        Supplier supplier = validSupplier();
        supplier.setNit("12");
        assertThrows(IllegalArgumentException.class,
                () -> service.validateSupplier(supplier));
    }

    @Test
    void rejectsInvalidEmail() {
        Supplier supplier = validSupplier();
        supplier.setEmail("correo-invalido");
        assertThrows(IllegalArgumentException.class,
                () -> service.validateSupplier(supplier));
    }

    @Test
    void rejectsInvalidPhone() {
        Supplier supplier = validSupplier();
        supplier.setPhone("telefono-no-valido");
        assertThrows(IllegalArgumentException.class,
                () -> service.validateSupplier(supplier));
    }

    private Supplier validSupplier() {
        Supplier supplier = new Supplier();
        supplier.setName("Frutas del Campo SAS");
        supplier.setNit("900123456-7");
        supplier.setEmail("contacto@frutascampo.com");
        supplier.setPhone("300 123 4567");
        supplier.setContactPerson("Maria Perez");
        supplier.setAddress("Bucaramanga");
        supplier.setActive(true);
        return supplier;
    }
}
