package com.frescuratotal.erp.inventory.controller;

/**
 * Se lanza cuando el usuario decide regresar al menu anterior
 * (escribe 0 en cualquier entrada cancelable).
 *
 * @author LUISA CAICEDO
 */
public class OperationCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperationCancelledException() {
        super("Operacion cancelada.");
    }
}