package com.frescuratotal.erp.inventory.model;

/**
 * Estante de bodega con su capacidad y sus posiciones libres.
 *
 * @author LUISA CAICEDO
 */
public class ShelfAvailability {

    private final int id;
    private final String code;
    private final String name;
    private final int capacity;
    private final int occupied;
    private final int available;

    public ShelfAvailability(int id, String code, String name,
            int capacity, int occupied, int available) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.capacity = capacity;
        this.occupied = occupied;
        this.available = available;
    }

    public int getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getOccupied() {
        return occupied;
    }

    public int getAvailable() {
        return available;
    }
}
