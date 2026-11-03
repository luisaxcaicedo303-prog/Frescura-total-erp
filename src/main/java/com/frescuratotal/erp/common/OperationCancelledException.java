package com.frescuratotal.erp.common;

/**
 * PROCESO: Avisa que la persona escribio 0 para cancelar lo que estaba
 * haciendo y volver al menu anterior.
 *
 * @author LUISA CAICEDO
 */
public class OperationCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperationCancelledException() {
        super("Operacion cancelada.");
    }
}
