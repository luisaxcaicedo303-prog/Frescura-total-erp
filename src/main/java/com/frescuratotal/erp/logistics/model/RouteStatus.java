package com.frescuratotal.erp.logistics.model;

/**
 * PROCESO: Lista los estados que puede tener una ruta de entrega
 * (columna rutas_entrega.estado). El texto es el mismo que se guarda en la
 * base de datos.
 *
 * @author LUISA CAICEDO
 */
public enum RouteStatus {

    PLANNED("Planificada"),        // creada, todavia no sale de la bodega
    IN_TRANSIT("En Transito"),     // el camion ya salio
    COMPLETED("Completada"),       // se entregaron todos los pedidos
    CANCELLED("Cancelada");        // se cancelo antes de salir

    private final String dbValue;   // texto que se guarda en la base de datos

    RouteStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    // busca el estado con el texto que viene de la base de datos
    public static RouteStatus fromDbValue(String value) {
        for (RouteStatus status : values()) {
            if (status.dbValue.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Estado de ruta no valido: " + value);
    }
}
