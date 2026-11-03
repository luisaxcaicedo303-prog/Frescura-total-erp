package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.suppliers.view.SupplierConsoleView;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de
 * proveedores. Si escribe 0 se cancela la operacion.
 *
 * @author LUISA CAICEDO
 */
public class SupplierInput {

    private static final String CANCEL = "0";

    private final SupplierConsoleView view;

    public SupplierInput(SupplierConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    // Recuerda al usuario como volver al menu anterior.
    public void showReturnHint() {
        view.showMessage("Escriba 0 en cualquier dato para volver al menu anterior.");
        view.showMessage("");
    }

    // Opcion de un menu: aqui el 0 es una opcion mas (volver).
    public int readMenuOption() {
        while (true) {
            String value = view.readLine("Seleccione una opcion: ");

            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero valido.");
            }
        }
    }

    // Numero entero mayor que cero (por ejemplo, un ID).
    public int readPositiveInt(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver): ");
            checkCancel(value);

            try {
                int number = Integer.parseInt(value);

                if (number > 0) {
                    return number;
                }

                view.showError("El numero debe ser mayor que cero.");
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero entero valido.");
            }
        }
    }

    // Fecha opcional con formato AAAA-MM-DD. Enter devuelve vacio.
    public LocalDate readOptionalDate(String prompt) {
        while (true) {
            String value = view.readLine(prompt
                    + " (AAAA-MM-DD, Enter para omitir, 0 para volver): ");

            checkCancel(value);

            if (value.isEmpty()) {
                return null;
            }

            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                view.showError("Fecha no valida. Ejemplo: 2026-10-31");
            }
        }
    }

    // Texto que no puede quedar vacio.
    public String readRequiredText(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver): ");
            checkCancel(value);

            if (!value.isEmpty()) {
                return value;
            }

            view.showError("Este dato es obligatorio.");
        }
    }

    // Texto opcional: devuelve vacio si el usuario solo presiona Enter.
    public String readOptionalText(String prompt, String emptyMeaning) {
        String value = view.readLine(prompt
                + " (Enter para " + emptyMeaning + ", 0 para volver): ");
        checkCancel(value);

        return value.isEmpty() ? null : value;
    }

    // Texto al actualizar: Enter deja el valor actual sin cambios.
    public String readTextOrKeep(String prompt, String current) {
        String shown = (current == null || current.isBlank()) ? "-" : current;

        String value = view.readLine(prompt + " [" + shown
                + "] (Enter para mantener, 0 para volver): ");
        checkCancel(value);

        return value.isEmpty() ? current : value;
    }

    // Confirmacion S/N antes de modificar datos.
    public boolean confirm(String message) {
        while (true) {
            String value = view.readLine(message + " (S/N, 0 para volver): ");
            checkCancel(value);

            if (value.equalsIgnoreCase("S")) {
                return true;
            }

            if (value.equalsIgnoreCase("N")) {
                view.showMessage("Operacion no realizada.");
                return false;
            }

            view.showError("Escriba S para confirmar o N para cancelar.");
        }
    }

    private void checkCancel(String value) {
        if (CANCEL.equals(value)) {
            throw new OperationCancelledException();
        }
    }
}
