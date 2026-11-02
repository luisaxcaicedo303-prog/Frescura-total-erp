package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.inventory.model.ShelfAvailability;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pantallas de la recepcion de mercancia: busqueda de productos,
 * proveedores y ubicacion en bodega (seccion, pasillo y estante).
 *
 * @author LUISA CAICEDO
 */
public class ReceivingView {

    private final InventoryConsoleView console;

    public ReceivingView(InventoryConsoleView console) {
        this.console = Objects.requireNonNull(console);
    }

    public void showSections(Map<Integer, String> sections) {

        List<String> rows = new ArrayList<>();

        if (sections == null || sections.isEmpty()) {
            rows.add("No existe una seccion activa para la categoria del producto.");
        } else {
            sections.forEach((id, name) ->
                    rows.add(String.format("%3d - %s", id, name)));
        }

        console.printPanel("SECCION DE BODEGA", rows);
    }

    public void showAisles(Map<Integer, String> aisles) {

        List<String> rows = new ArrayList<>();

        if (aisles == null || aisles.isEmpty()) {
            rows.add("No hay pasillos activos en esta seccion.");
        } else {
            aisles.forEach((id, code) ->
                    rows.add(String.format("%3d - %s", id, code)));
        }

        console.printPanel("PASILLOS DISPONIBLES", rows);
    }

    public void showShelves(List<ShelfAvailability> shelves) {

        List<String> rows = new ArrayList<>();

        if (shelves == null || shelves.isEmpty()) {
            rows.add("No hay estantes con posiciones disponibles en este pasillo.");
        } else {

            rows.add(String.format("%-6s %-15s %-20s %12s %12s %12s",
                    "ID", "CODIGO", "NOMBRE", "CAPACIDAD", "OCUPADAS", "DISPONIBLES"));

            rows.add("-".repeat(85));

            for (ShelfAvailability shelf : shelves) {
                rows.add(String.format("%-6s %-15s %-20s %12s %12s %12s",
                        shelf.getId(),
                        shelf.getCode(),
                        shelf.getName(),
                        shelf.getCapacity(),
                        shelf.getOccupied(),
                        shelf.getAvailable()));
            }

            rows.add("-".repeat(85));
            rows.add("Seleccione el ID del estante donde se almacenara el lote.");
        }

        console.printPanel("ESTANTES DISPONIBLES", rows);
    }

    public void showProducts(Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        if (productNames == null || productNames.isEmpty()) {
            rows.add("No hay productos registrados.");
        } else {
            productNames.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> rows.add(
                            String.format("%3d - %s", e.getKey(), e.getValue())));
        }

        console.printPanel("PRODUCTOS", rows);
    }

    /**
     * Muestra los productos encontrados en una pagina de resultados.
     */
    public void showProductSearchResults(
            Map<Integer, String> products,
            int page,
            boolean hasPrevious,
            boolean hasNext) {

        List<String> rows = new ArrayList<>();

        if (products == null || products.isEmpty()) {
            rows.add("No se encontraron productos con ese nombre.");
            rows.add("El producto debe registrarse primero en Gestion de productos.");
        } else {
            rows.add(String.format("%-10s %s", "ID", "PRODUCTO"));
            rows.add("-".repeat(55));

            products.forEach((id, name) ->
                    rows.add(String.format("%-10d %s", id, name)));

            rows.add("-".repeat(55));
            rows.add("Pagina: " + (page + 1));
            rows.add("Escriba el ID para seleccionar el producto.");

            if (hasPrevious) {
                rows.add("A - Pagina anterior");
            }
            if (hasNext) {
                rows.add("N - Pagina siguiente");
            }
        }

        rows.add("0 - Volver");
        console.printPanel("PRODUCTOS ENCONTRADOS", rows);
    }

    public void showSuppliers(Map<Integer, String> suppliers) {

        List<String> rows = new ArrayList<>();

        rows.add("Proveedores que suministran este producto:");

        if (suppliers == null || suppliers.isEmpty()) {
            rows.add("No hay proveedores asociados a este producto.");
        } else {
            suppliers.forEach((id, name) ->
                    rows.add(String.format("%3d - %s", id, name)));
        }

        console.printPanel("PROVEEDORES DEL PRODUCTO", rows);
    }
}