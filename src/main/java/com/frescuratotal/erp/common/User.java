
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

/**
 *
 * @author LUISA CAICEDO
 */

/**
 * Representa un usuario del sistema y su rol.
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

    private boolean hasRole(String role) {
        return role.equalsIgnoreCase(roleName == null ? "" : roleName.trim());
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

    @Override
    public String toString() {
        return "User{id=" + id + ", name=" + name
                + ", role=" + roleName + "}";
    }
}
