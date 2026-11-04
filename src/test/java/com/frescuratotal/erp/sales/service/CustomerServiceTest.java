package com.frescuratotal.erp.sales.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.CustomerType;
import com.frescuratotal.erp.sales.model.DocumentType;
import org.junit.jupiter.api.Test;

/**
 * PROCESO: Prueba las validaciones de clientes. No necesita base de datos.
 *
 * @author LUISA CAICEDO
 */
class CustomerServiceTest {

    // lo que se prueba
    private final CustomerService service = new CustomerService();

    // arma un cliente mayorista con todos los datos bien
    private Customer validWholesaler() {
        Customer customer = new Customer();
        customer.setName("  Supermercado   La Cosecha  ");
        customer.setDocumentType(DocumentType.NIT);
        customer.setDocument("900555123-4");
        customer.setEmail("compras@lacosecha.com.co");
        customer.setPhone("(601) 555-1234");
        customer.setAddress("Calle 10 #20-30, Bogota");
        customer.setCustomerTypeId(CustomerType.WHOLESALE.getId());
        return customer;
    }

    // acepta un mayorista correcto y le quita los espacios de sobra al nombre
    @Test
    void acceptsAValidWholesaler() {
        Customer customer = validWholesaler();
        assertDoesNotThrow(() -> service.validate(customer));
        assertEquals("Supermercado La Cosecha", customer.getName());
    }

    // acepta un minorista sin correo ni telefono
    @Test
    void acceptsAValidRetailerWithoutOptionalData() {
        Customer customer = validWholesaler();
        customer.setDocumentType(DocumentType.CC);
        customer.setDocument("1098765432");
        customer.setEmail("   ");
        customer.setPhone(null);
        customer.setCustomerTypeId(CustomerType.RETAIL.getId());

        assertDoesNotThrow(() -> service.validate(customer));
        assertNull(customer.getEmail());
    }

    // no acepta datos obligatorios vacios
    @Test
    void rejectsEmptyRequiredFields() {
        Customer noName = validWholesaler();
        noName.setName("   ");
        assertThrows(IllegalArgumentException.class, () -> service.validate(noName));

        Customer noDocument = validWholesaler();
        noDocument.setDocument("");
        assertThrows(IllegalArgumentException.class, () -> service.validate(noDocument));

        Customer noAddress = validWholesaler();
        noAddress.setAddress(null);
        assertThrows(IllegalArgumentException.class, () -> service.validate(noAddress));

        Customer noType = validWholesaler();
        noType.setDocumentType(null);
        assertThrows(IllegalArgumentException.class, () -> service.validate(noType));
    }

    // no acepta documentos mal escritos
    @Test
    void rejectsDocumentWithWrongFormat() {
        Customer nitWithoutDigit = validWholesaler();
        nitWithoutDigit.setDocument("900555123");
        assertThrows(IllegalArgumentException.class, () -> service.validate(nitWithoutDigit));

        Customer ccWithLetters = validWholesaler();
        ccWithLetters.setDocumentType(DocumentType.CC);
        ccWithLetters.setDocument("10AB99");
        assertThrows(IllegalArgumentException.class, () -> service.validate(ccWithLetters));
    }

    // no acepta correo, telefono o tipo de cliente malos
    @Test
    void rejectsBadEmailPhoneOrCustomerType() {
        Customer badEmail = validWholesaler();
        badEmail.setEmail("compras.lacosecha.com");
        assertThrows(IllegalArgumentException.class, () -> service.validate(badEmail));

        Customer badPhone = validWholesaler();
        badPhone.setPhone("12ab");
        assertThrows(IllegalArgumentException.class, () -> service.validate(badPhone));

        Customer badType = validWholesaler();
        badType.setCustomerTypeId(7);
        assertThrows(IllegalArgumentException.class, () -> service.validate(badType));
    }
}
