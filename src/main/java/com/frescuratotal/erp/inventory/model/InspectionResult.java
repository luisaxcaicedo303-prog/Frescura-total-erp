

package com.frescuratotal.erp.inventory.model;

/**
 *
 * @author LUISA CAICEDO
 */


/**
 * Resultado de una inspeccion de calidad
 * Evita escribir "Aprobado" y "Rechazado" como texto suelto por todo el codigo
 */
public enum InspectionResult {
    APPROVED("Aprobado"),    // el lote vuelve a la venta
    REJECTED("Rechazado");   // el lote se convierte en merma

    // texto que se guarda en la columna resultado de inspecciones_calidad
    private final String dbValue;

    InspectionResult(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    // convierte el texto guardado en la base de datos en el enum
    public static InspectionResult fromDbValue(String dbValue) {
        for (InspectionResult value : values()) {
            if (value.dbValue.equals(dbValue)) {
                return value;
            }
        }
        throw new IllegalArgumentException(
                "El resultado debe ser Aprobado o Rechazado.");
    }
}