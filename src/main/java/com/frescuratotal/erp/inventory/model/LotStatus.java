

package com.frescuratotal.erp.inventory.model;

/**
 * PROCESO: Lista los estados que puede tener un lote: Disponible, Proximo
 * a vencer, Vencido, En cuarentena y Rechazado.
 *
 * @author LUISA CAICEDO
 */
public enum LotStatus {

    AVAILABLE(1),      // disponible para vender
    NEAR_EXPIRY(2),    // le quedan 7 dias o menos
    EXPIRED(3),        // ya vencio
    IN_QUARANTINE(4),  // esperando revision
    REJECTED(5);       // rechazado por calidad, bloqueado para la venta

    // numero del estado en la base de datos
    private final int id;

    LotStatus(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    // busca el estado con el numero que viene de la base de datos
    public static LotStatus fromId(int id) {
        for (LotStatus status : values()) {
            if (status.id == id) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown lot status id: " + id);
    }
}
