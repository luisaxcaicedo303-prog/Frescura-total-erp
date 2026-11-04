package com.frescuratotal.erp.sales.model;

import java.time.LocalDateTime;

/**
 * PROCESO: Representa un cliente de Frescura Total.
 * Permite diferenciar entre clientes mayoristas y minoristas.
 *
 * @author LUISA CAICEDO
 */
public class Customer {

    private int id;                          // id_cliente
    private String name;                     // nombre o razon social
    private DocumentType documentType;       // tipo_documento (CC, NIT, ...)
    private String document;                 // numero de documento
    private String email;                    // correo (puede ir vacio)
    private String phone;                    // telefono (puede ir vacio)
    private String address;                  // direccion
    private int customerTypeId;              // 1 mayorista, 2 minorista
    private String customerTypeName;         // nombre del tipo para mostrarlo
    private LocalDateTime registrationDate;  // cuando se registro

    // cliente vacio para llenarlo despues
    public Customer() {
    }

    // dice si es mayorista o minorista (queda listo para precios distintos mas adelante)
    public CustomerType getCustomerType() {
        return customerTypeId > 0 ? CustomerType.fromId(customerTypeId) : null;
    }

    // getters y setters para leer y cambiar los datos

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }

    public String getDocument() {
        return document;
    }

    public void setDocument(String document) {
        this.document = document;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getCustomerTypeId() {
        return customerTypeId;
    }

    public void setCustomerTypeId(int customerTypeId) {
        this.customerTypeId = customerTypeId;
    }

    public String getCustomerTypeName() {
        return customerTypeName;
    }

    public void setCustomerTypeName(String customerTypeName) {
        this.customerTypeName = customerTypeName;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    // texto corto del cliente, sirve para revisar en pruebas
    @Override
    public String toString() {
        return "Customer{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", documentType=" + documentType
                + ", document='" + document + '\''
                + ", customerType='" + customerTypeName + '\''
                + '}';
    }
}
