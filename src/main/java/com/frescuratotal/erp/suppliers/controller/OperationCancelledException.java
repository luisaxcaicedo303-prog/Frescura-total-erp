package com.frescuratotal.erp.suppliers.controller;

/**
 * Se lanza cuando el usuario escribe 0 en un dato del modulo de
 * proveedores y compras para regresar al menu anterior.
 *
 * @author LUISA CAICEDO
 */
public class OperationCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperationCancelledException() {
        super("Operacion cancelada.");
    }
}
