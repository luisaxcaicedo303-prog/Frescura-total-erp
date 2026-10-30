/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.model;

import java.math.BigDecimal;

/**
 * Un producto de la bodega
 *
 * @author Luisa Fernanda Caicedo Florez
 */
public class Product {

    private int id;
    private String name;
    private String description;
    private int categoryId;
    private String unit;           // kg o litro o unidad
    private BigDecimal basePrice;  // BigDecimal para que el dinero no se descuadre

    // producto vacio para llenarlo despues
    public Product() {
    }

    // producto con todos los datos
    public Product(int id, String name, String description,
                   int categoryId, String unit, BigDecimal basePrice) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.categoryId = categoryId;
        this.unit = unit;
        this.basePrice = basePrice;
    }

    // getters y setters para leer y cambiar los datos
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }

    @Override
    public String toString() {
        return "Product{id=" + id + ", name=" + name + ", unit=" + unit + "}";
    }
}
