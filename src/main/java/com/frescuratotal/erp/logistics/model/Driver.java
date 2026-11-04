package com.frescuratotal.erp.logistics.model;

/**
 * PROCESO: Representa un conductor de la bodega (tabla conductores).
 *
 * @author LUISA CAICEDO
 */
public class Driver {

    private int id;                  // id_conductor
    private String name;             // nombre completo
    private String licenseNumber;    // numero de licencia de conduccion
    private String phone;            // telefono (puede ir vacio)
    private String email;            // correo (puede ir vacio)
    private boolean active;          // true si trabaja actualmente
    private boolean onActiveRoute;   // true si ya esta en una ruta Planificada o En Transito

    // conductor vacio para llenarlo despues
    public Driver() {
    }

    // se puede asignar a una ruta si esta activo y no esta ocupado en otra
    public boolean isAvailable() {
        return active && !onActiveRoute;
    }

    // getters y setters para leer y cambiar los datos

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public boolean isOnActiveRoute() { return onActiveRoute; }
    public void setOnActiveRoute(boolean onActiveRoute) { this.onActiveRoute = onActiveRoute; }
}
