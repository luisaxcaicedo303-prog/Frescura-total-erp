package com.frescuratotal.erp.suppliers.view;

import com.frescuratotal.erp.suppliers.model.SupplierProduct;
import java.math.BigDecimal;
import java.util.List;

/**
 * PROCESO: Muestra en pantalla el catalogo de productos de los
 * proveedores.
 *
 * @author LUISA CAICEDO
 */
public class SupplierCatalogView {

    private static final int TABLE_WIDTH = 78;

    // Productos que suministra un proveedor.
    public void showProductsBySupplier(String supplierName,
            List<SupplierProduct> products) {

        if (products == null || products.isEmpty()) {
            System.out.println("El proveedor " + supplierName
                    + " no tiene productos asociados.");
            return;
        }

        System.out.println("Proveedor: " + supplierName);
        System.out.println();
        System.out.println(String.format("%-6s %-28s %-18s %-8s %s",
                "ID", "PRODUCTO", "CATEGORIA", "UNIDAD", "PRECIO BASE"));
        System.out.println("-".repeat(TABLE_WIDTH));

        for (SupplierProduct product : products) {
            System.out.println(String.format("%-6d %-28s %-18s %-8s %s",
                    product.getProductId(),
                    cut(product.getProductName(), 28),
                    cut(product.getCategoryName(), 18),
                    cut(product.getUnitOfMeasure(), 8),
                    formatPrice(product.getBasePrice())));
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + products.size() + " producto(s).");
    }

    // Proveedores activos que ofrecen un producto.
    public void showSuppliersByProduct(List<SupplierProduct> suppliers) {

        if (suppliers == null || suppliers.isEmpty()) {
            System.out.println(
                    "No se encontraron proveedores activos para este producto.");
            return;
        }

        System.out.println(String.format("%-14s %-28s %-6s %s",
                "ID PROVEEDOR", "PROVEEDOR", "ID", "PRODUCTO"));
        System.out.println("-".repeat(TABLE_WIDTH));

        for (SupplierProduct item : suppliers) {
            System.out.println(String.format("%-14d %-28s %-6d %s",
                    item.getSupplierId(),
                    cut(item.getSupplierName(), 28),
                    item.getProductId(),
                    cut(item.getProductName(), 26)));
        }

        System.out.println("-".repeat(TABLE_WIDTH));
        System.out.println("Total: " + suppliers.size() + " resultado(s).");
    }

    private String formatPrice(BigDecimal price) {
        return price == null ? "-" : "$" + price.stripTrailingZeros().toPlainString();
    }

    private String cut(String text, int max) {
        if (text == null) {
            return "-";
        }
        return text.length() > max ? text.substring(0, max - 2) + ".." : text;
    }
}
