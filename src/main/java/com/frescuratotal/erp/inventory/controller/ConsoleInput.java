package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.common.controller.CancellableInput;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de
 * inventario (texto, numeros, fechas y si/no). Si escribe 0 se cancela la
 * operacion. Las lecturas comunes vienen de CancellableInput.
 *
 * @author LUISA CAICEDO
 */
public class ConsoleInput extends CancellableInput {

    private final InventoryConsoleView view;

    public ConsoleInput(InventoryConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    // la vista de inventario agrega ": " al leer
    @Override
    protected String ask(String fullPrompt) {
        return view.readLine(fullPrompt);
    }

    @Override
    protected String prompt(String text, String hint) {
        return text + " (" + hint + ")";
    }

    @Override
    protected void error(String message) {
        view.showError(message);
    }

    public void showReturnOption() {
        view.showMessage("0. Volver al menu de Inventarios y Calidad.");
        view.showMessage("Escriba 0 en la siguiente entrada para regresar.");
        view.showMessage("");
    }

    // Texto opcional: Enter lo omite.
    public String readOptionalText(String prompt) {
        return readOptionalText(prompt, "omitir");
    }

    // Decimal mayor que cero (cantidades y precios).
    public BigDecimal readDecimal(String prompt) {
        return readPositiveDecimal(prompt);
    }

    // Solicita confirmacion antes de ejecutar una operacion que modifica datos.
    public boolean confirm(String message) {
        while (true) {
            int option = readInt(message + " (1 = Si, 2 = No)");
            if (option == 1) return true;
            if (option == 2) {
                view.showMessage("Operacion no realizada.");
                return false;
            }
            view.showError("Seleccione 1 para confirmar o 2 para cancelar.");
        }
    }
}
