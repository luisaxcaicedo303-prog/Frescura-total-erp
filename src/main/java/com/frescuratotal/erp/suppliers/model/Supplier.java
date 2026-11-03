
package com.frescuratotal.erp.suppliers.model;

import java.time.LocalDateTime;

/**
 * PROCESO: Representa un proveedor con sus datos de contacto y si esta
 * activo.
 *
 * @author LUISA CAICEDO
 */
public class Supplier {

    // Datos principales del proveedor
    private int id;
    private String name;
    private String nit;
    private String contactPerson;
    private String email;
    private String phone;
    private String address;
    private boolean active;
    private LocalDateTime registrationDate;

    // Crea un proveedor sin datos iniciales
    public Supplier() {
    }

    // Devuelve el identificador del proveedor
    public int getId() {
        return id;
    }

    // Guarda el identificador del proveedor
    public void setId(int id) {
        this.id = id;
    }

    // Devuelve el nombre del proveedor
    public String getName() {
        return name;
    }

    // Guarda el nombre del proveedor
    public void setName(String name) {
        this.name = name;
    }

    // Devuelve el NIT del proveedor
    public String getNit() {
        return nit;
    }

    // Guarda el NIT del proveedor
    public void setNit(String nit) {
        this.nit = nit;
    }

    // Devuelve el nombre de la persona de contacto
    public String getContactPerson() {
        return contactPerson;
    }

    // Guarda el nombre de la persona de contacto
    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    // Devuelve el correo electronico del proveedor
    public String getEmail() {
        return email;
    }

    // Guarda el correo electronico del proveedor
    public void setEmail(String email) {
        this.email = email;
    }

    // Devuelve el telefono del proveedor
    public String getPhone() {
        return phone;
    }

    // Guarda el telefono del proveedor
    public void setPhone(String phone) {
        this.phone = phone;
    }

    // Devuelve la direccion del proveedor
    public String getAddress() {
        return address;
    }

    // Guarda la direccion del proveedor
    public void setAddress(String address) {
        this.address = address;
    }

    // Indica si el proveedor esta activo
    public boolean isActive() {
        return active;
    }

    // Cambia el estado del proveedor
    public void setActive(boolean active) {
        this.active = active;
    }

    // Devuelve la fecha en que se registro el proveedor
    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    // Guarda la fecha de registro del proveedor
    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    // Muestra los datos del proveedor en forma de texto
    @Override
    public String toString() {
        return "Supplier{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", nit='" + nit + '\''
                + ", contactPerson='" + contactPerson + '\''
                + ", email='" + email + '\''
                + ", phone='" + phone + '\''
                + ", address='" + address + '\''
                + ", active=" + active
                + ", registrationDate=" + registrationDate
                + '}';
    }
}
