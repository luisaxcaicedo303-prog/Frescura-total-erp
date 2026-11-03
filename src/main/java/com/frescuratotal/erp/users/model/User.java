
package com.frescuratotal.erp.users.model;

/**
 * PROCESO: Representa a una persona que usa el sistema, con su rol
 * (administrador, operario, inspector, vendedor o logistica).
 *
 * @author LUISA CAICEDO
 */
public class User {

    public static final String ROLE_ADMINISTRATOR = "Administrador";
    public static final String ROLE_INSPECTOR = "Inspector";
    public static final String ROLE_OPERATOR = "Operario";
    public static final String ROLE_SELLER = "Vendedor";
    public static final String ROLE_LOGISTICS = "Logistica";

    private int id;
    private String name;
    private String email;
    private String roleName;
    private boolean active;

    public User() {
    }

    public boolean isAdmin() {
        return hasRole(ROLE_ADMINISTRATOR);
    }

    public boolean isInspector() {
        return hasRole(ROLE_INSPECTOR);
    }

    public boolean isOperator() {
        return hasRole(ROLE_OPERATOR);
    }

    public boolean isSeller() {
        return hasRole(ROLE_SELLER);
    }

    public boolean isLogistics() {
        return hasRole(ROLE_LOGISTICS);
    }

    // Comprueba si el usuario tiene el rol indicado.
    private boolean hasRole(String role) {
        return role.equalsIgnoreCase(
                roleName == null ? "" : roleName.trim()
        );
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "User{id=" + id
                + ", name=" + name
                + ", email=" + email
                + ", role=" + roleName
                + ", active=" + active
                + "}";
    }
}
