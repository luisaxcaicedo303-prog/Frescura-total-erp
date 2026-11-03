
package com.frescuratotal.erp.sales.model;

import java.time.LocalDateTime;

/**
 * PROCESO: Representa un cliente de Frescura Total.
 * Permite diferenciar entre clientes mayoristas y minoristas.
 *
 * @author LUISA CAICEDO
 */
public class Customer {

    private int id;
    private String name;
    private String document;
    private String email;
    private String phone;
    private String address;
    private int customerTypeId;
    private String customerTypeName;
    private LocalDateTime registrationDate;

    public Customer() {
    }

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

    @Override
    public String toString() {
        return "Customer{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", document='" + document + '\''
                + ", customerType='" + customerTypeName + '\''
                + '}';
    }
}
