
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

import com.frescuratotal.erp.inventory.dao.ProductDAO;
import com.frescuratotal.erp.inventory.model.Product;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Pruebas de consultas del DAO de productos.
 * Estas pruebas no insertan ni modifican registros en la base de datos.
 *
 * @author SARA SOFIA
 */
public class ProductDAOTest {

    private ProductDAO productDAO;

    @BeforeEach
    void setUp() {
        // sin MySQL o sin datos cargados, la prueba se omite en vez de fallar
        assumeTrue(DatabaseAvailability.isAvailable(),
                DatabaseAvailability.skipMessage());
        productDAO = new ProductDAO();
    }

    @Test
    void testFindAll() throws SQLException {

        List<Product> products = productDAO.findAll();

        assertNotNull(products, "La lista de productos no debe ser null.");
        assertFalse(products.isEmpty(),
                "Debe existir al menos un producto registrado.");

        System.out.println("Cantidad de productos: " + products.size());

        for (Product product : products) {
            assertNotNull(product);
            assertNotNull(product.getName());
            System.out.println(product);
        }
    }

    @Test
    void testFindById() throws SQLException {

        Product product = productDAO.findById(1);

        assertNotNull(product, "Debe encontrarse el producto con ID 1.");
        assertEquals(1, product.getId());

        System.out.println("Producto encontrado: " + product);
    }

    @Test
    void testFindByName() throws SQLException {

        List<Product> products = productDAO.findByName("a");

        assertNotNull(products, "La consulta por nombre no debe devolver null.");

        System.out.println("Productos encontrados por nombre: "
                + products.size());

        for (Product product : products) {
            assertNotNull(product);
            assertNotNull(product.getName());
            System.out.println(product);
        }
    }

    @Test
    void testFindByCategory() throws SQLException {

        List<Product> products = productDAO.findByCategory(1);

        assertNotNull(products,
                "La consulta por categoría no debe devolver null.");

        System.out.println("Productos de la categoría 1: "
                + products.size());

        for (Product product : products) {
            assertNotNull(product);
            assertEquals(1, product.getCategoryId());
            System.out.println(product);
        }
    }
}