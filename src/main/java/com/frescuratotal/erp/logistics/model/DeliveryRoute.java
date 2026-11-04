package com.frescuratotal.erp.logistics.model;

import java.time.LocalDateTime;

/**
 * PROCESO: Una ruta de entrega (tabla rutas_entrega) con el vehiculo y el
 * conductor que tiene asignados y cuantos pedidos lleva.
 *
 * @author LUISA CAICEDO
 */
public class DeliveryRoute {

    private int id;                            // id_ruta
    private String name;                       // nombre de la ruta
    private LocalDateTime createdAt;           // cuando se creo
    private String createdBy;                  // usuario que la creo
    private LocalDateTime estimatedDeparture;  // salida estimada (puede ir vacia)
    private LocalDateTime estimatedArrival;    // llegada estimada (puede ir vacia)
    private LocalDateTime actualDeparture;     // cuando salio de verdad
    private LocalDateTime actualArrival;       // cuando termino de verdad
    private RouteStatus status;                // estado de la ruta
    private String vehiclePlate;               // placa del vehiculo asignado
    private String driverName;                 // conductor asignado
    private int totalStops;                    // pedidos que lleva
    private int deliveredStops;                // pedidos ya entregados

    // ruta vacia para llenarla despues
    public DeliveryRoute() {
    }

    // pedidos que faltan por entregar
    public int getPendingStops() {
        return totalStops - deliveredStops;
    }

    // getters y setters para leer y cambiar los datos

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getEstimatedDeparture() { return estimatedDeparture; }
    public void setEstimatedDeparture(LocalDateTime value) { this.estimatedDeparture = value; }

    public LocalDateTime getEstimatedArrival() { return estimatedArrival; }
    public void setEstimatedArrival(LocalDateTime value) { this.estimatedArrival = value; }

    public LocalDateTime getActualDeparture() { return actualDeparture; }
    public void setActualDeparture(LocalDateTime value) { this.actualDeparture = value; }

    public LocalDateTime getActualArrival() { return actualArrival; }
    public void setActualArrival(LocalDateTime value) { this.actualArrival = value; }

    public RouteStatus getStatus() { return status; }
    public void setStatus(RouteStatus status) { this.status = status; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }

    public int getTotalStops() { return totalStops; }
    public void setTotalStops(int totalStops) { this.totalStops = totalStops; }

    public int getDeliveredStops() { return deliveredStops; }
    public void setDeliveredStops(int deliveredStops) { this.deliveredStops = deliveredStops; }
}
