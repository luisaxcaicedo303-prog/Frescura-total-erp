package com.frescuratotal.erp.sales.model;

/**
 * PROCESO: Lista los tipos de cliente que hay en la tabla tipos_cliente:
 * Mayorista y Minorista. Los numeros son los mismos de database.sql.
 *
 * @author LUISA CAICEDO
 */
public enum CustomerType {

    WHOLESALE(1, "Mayorista"),   // compra en grandes cantidades
    RETAIL(2, "Minorista");      // compra en pequenas cantidades

    private final int id;         // numero del tipo en la base de datos
    private final String label;   // nombre para mostrar

    CustomerType(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public int getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    // busca el tipo con el numero que viene de la base de datos
    public static CustomerType fromId(int id) {
        for (CustomerType type : values()) {
            if (type.id == id) {
                return type;
            }
        }
        throw new IllegalArgumentException("Tipo de cliente no valido: " + id);
    }
}
