/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

/**
 *
 * @author SARA SOFIA
 */
import com.frescuratotal.erp.inventory.dao.ProductDAO;
import com.frescuratotal.erp.inventory.model.Product;
import java.sql.SQLException;
import java.util.List;
import java.math.BigDecimal;
import com.frescuratotal.erp.inventory.model.Product;

public class ProductDAOTest {

    public static void main(String[] args) throws SQLException {

        ProductDAO productDAO = new ProductDAO();

        // PRUEBA 1: consultar todos los productos
        System.out.println("===== PRUEBA 1: FIND ALL =====");

        List<Product> products = productDAO.findAll();

        System.out.println("Cantidad de productos: " + products.size());

        for (Product product : products) {
            System.out.println(product);
        }

        // PRUEBA 2: buscar un producto por ID
        System.out.println("\n===== PRUEBA 2: FIND BY ID =====");

        Product product = productDAO.findById(1);

        if (product != null) {
            System.out.println("Producto encontrado:");
            System.out.println(product);
        } else {
            System.out.println("No se encontro el producto.");
        }

        // PRUEBA 3: buscar productos por nombre
        System.out.println("\n===== PRUEBA 3: FIND BY NAME =====");

        List<Product> productsByName = productDAO.findByName("a");

        for (Product item : productsByName) {
            System.out.println(item);
        }

        // PRUEBA 4: buscar productos por categoria
        System.out.println("\n===== PRUEBA 4: FIND BY CATEGORY =====");

        List<Product> productsByCategory = productDAO.findByCategory(1);

        System.out.println("Productos de la categoria Frutas: "
                + productsByCategory.size());

        for (Product item : productsByCategory) {
            System.out.println(item);
        }
        
        // PRUEBA 5: insertar un producto
        System.out.println("\n===== PRUEBA 5: INSERTAR PRODUCTO =====");

        Product newProduct = new Product();

        newProduct.setName("PRODUCTO-TEST-0001");
        newProduct.setDescription("Producto temporal para probar ProductDAO");
        newProduct.setCategoryId(1);
        newProduct.setUnit("kg");
        newProduct.setBasePrice(new BigDecimal("2500.00"));

        int generatedId = productDAO.insert(newProduct);

        System.out.println("Producto insertado correctamente.");
        System.out.println("ID generado por MySQL: " + generatedId);

        // recuperar el producto insertado
        Product insertedProduct = productDAO.findById(generatedId);

        System.out.println("Producto recuperado de la base de datos:");
        System.out.println(insertedProduct);
        
                    // PRUEBA 6: actualizar un producto
        // PRUEBA 6: actualizar un producto
        System.out.println("\n===== PRUEBA 6: ACTUALIZAR PRODUCTO =====");

        // buscamos el producto que insertamos anteriormente
        Product productToUpdate = productDAO.findById(generatedId);

        if (productToUpdate != null) {

            // cambiamos el nombre y el precio del producto
            productToUpdate.setName("PRODUCTO-TEST-ACTUALIZADO");
            productToUpdate.setBasePrice(new BigDecimal("3000.00"));

            // guardamos los cambios en la base de datos
            boolean updated = productDAO.update(productToUpdate);

            if (updated) {
                System.out.println("Producto actualizado correctamente.");

                // consultamos nuevamente el producto
                Product updatedProduct = productDAO.findById(generatedId);

                if (updatedProduct != null) {
                    System.out.println("Producto después de actualizar:");
                    System.out.println(updatedProduct);
                    System.out.println("Nuevo precio: " + updatedProduct.getBasePrice());
                } else {
                    System.out.println("No se pudo recuperar el producto actualizado.");
                }

            } else {
                System.out.println("No se encontró el producto para actualizar.");
            }

        } else {
            System.out.println("No existe el producto con ID " + generatedId);
        }
    }
    

}
