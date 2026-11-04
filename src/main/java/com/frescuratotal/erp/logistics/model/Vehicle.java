package com.frescuratotal.erp.logistics.model;

import java.math.BigDecimal;

/**
 * PROCESO: Representa un vehiculo de la bodega (tabla vehiculos).
 *
 * @author LUISA CAICEDO
 */
public class Vehicle {

    private int id;                  // id_vehiculo
    private String plate;            // placa, ej. WKP312
    private String model;            // marca y modelo
    private BigDecimal capacity;     // capacidad en kg o unidades
    private VehicleStatus status;    // Activo, Inactivo o Mantenimiento
    private boolean onActiveRoute;   // true si ya esta en una ruta Planificada o En Transito

    // vehiculo vacio para llenarlo despues
    public Vehicle() {
    }

    // se puede asignar a una ruta si esta Activo y no esta ocupado en otra
    public boolean isAvailable() {
        return status == VehicleStatus.ACTIVE && !onActiveRoute;
    }

    // getters y setters para leer y cambiar los datos

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public BigDecimal getCapacity() { return capacity; }
    public void setCapacity(BigDecimal capacity) { this.capacity = capacity; }

    public VehicleStatus getStatus() { return status; }
    public void setStatus(VehicleStatus status) { this.status = status; }

    public boolean isOnActiveRoute() { return onActiveRoute; }
    public void setOnActiveRoute(boolean onActiveRoute) { this.onActiveRoute = onActiveRoute; }
}
