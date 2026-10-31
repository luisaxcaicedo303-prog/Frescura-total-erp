/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

/**
 *
 * @author LUISA CAICEDO
 */
/**
 * Usuario del sistema con su rol (tablas usuarios y roles)
 */
public class User {

    public static final String ROLE_INSPECTOR = "Inspector";

    private int id;
    private String name;
    private String email;
    private String roleName;

    // usuario vacio para llenarlo despues
    public User() {
    }

    // un usuario es inspector si su rol se llama Inspector
    public boolean isInspector() {
        return ROLE_INSPECTOR.equalsIgnoreCase(roleName);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    @Override
    public String toString() {
        return "User{id=" + id + ", name=" + name + ", role=" + roleName + "}";
    }
}
