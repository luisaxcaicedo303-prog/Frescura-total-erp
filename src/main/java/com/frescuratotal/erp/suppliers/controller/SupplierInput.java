package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.common.controller.CancellableInput;
import com.frescuratotal.erp.suppliers.view.SupplierConsoleView;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de
 * proveedores. Si escribe 0 se cancela la operacion. Las lecturas comunes
 * vienen de CancellableInput.
 *
 * @author LUISA CAICEDO
 */
public class SupplierInput extends CancellableInput {

    private final SupplierConsoleView view;

    public SupplierInput(SupplierConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    @Override
    protected String ask(String fullPrompt) {
        return view.readLine(fullPrompt);
    }

    @Override
    protected void error(String message) {
        view.showError(message);
    }

    // Recuerda al usuario como volver al menu anterior.
    public void showReturnHint() {
        view.showMessage("Escriba 0 en cualquier dato para volver al menu anterior.");
        view.showMessage("");
    }

    // Texto al actualizar: Enter deja el valor actual sin cambios.
    public String readTextOrKeep(String prompt, String current) {
        String shown = (current == null || current.isBlank()) ? "-" : current;

        String value = ask(prompt + " [" + shown + "] (Enter para mantener, 0 para volver): ");
        checkCancel(value);

        return value.isEmpty() ? current : value;
    }

    // Confirmacion S/N antes de modificar datos.
    public boolean confirm(String message) {
        while (true) {
            String value = ask(message + " (S/N, 0 para volver): ");
            checkCancel(value);

            if (value.equalsIgnoreCase("S")) {
                return true;
            }

            if (value.equalsIgnoreCase("N")) {
                view.showMessage("Operacion no realizada.");
                return false;
            }

            error("Escriba S para confirmar o N para cancelar.");
        }
    }
}
