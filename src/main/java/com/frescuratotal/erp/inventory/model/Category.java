
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.model;

/**
 *
 * @author LUISA CAICEDO
 */
public class Category {

    private int id;
    private String name;
    private String description;

    // constructor vacio para crear una categoria y llenarla despues
    public Category() {
    }

    // constructor con todos los datos de la categoria
    public Category(int id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return "Category{id=" + id
                + ", name=" + name
                + ", description=" + description + "}";
    }
}
