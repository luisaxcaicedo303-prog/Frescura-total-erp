package com.frescuratotal.erp.logistics.model;

/**
 * PROCESO: Lista los estados de un vehiculo (columna vehiculos.estado).
 * Solo los vehiculos Activos se pueden asignar a una ruta.
 *
 * @author LUISA CAICEDO
 */
public enum VehicleStatus {

    ACTIVE("Activo"),                // listo para salir a rutas
    INACTIVE("Inactivo"),            // no se usa
    MAINTENANCE("Mantenimiento");    // en el taller

    private final String dbValue;   // texto que se guarda en la base de datos

    VehicleStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    // busca el estado con el texto que viene de la base de datos
    public static VehicleStatus fromDbValue(String value) {
        for (VehicleStatus status : values()) {
            if (status.dbValue.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Estado de vehiculo no valido: " + value);
    }
}
