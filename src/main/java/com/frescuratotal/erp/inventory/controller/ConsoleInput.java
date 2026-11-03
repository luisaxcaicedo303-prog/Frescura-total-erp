package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de
 * inventario (texto, numeros, fechas y si/no). Si escribe 0 se cancela la
 * operacion.
 *
 * @author LUISA CAICEDO
 */
public class ConsoleInput {

    private final InventoryConsoleView view;

    public ConsoleInput(InventoryConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    public void showReturnOption() {
        view.showMessage("0. Volver al menu de Inventarios y Calidad.");
        view.showMessage("Escriba 0 en la siguiente entrada para regresar.");
        view.showMessage("");
    }

    public String readRequiredText(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();
            if (!value.isEmpty()) return value;
            view.showError("Este dato es obligatorio.");
        }
    }

    public String readOptionalText(String prompt) {
        String value = view.readLine(prompt + " (Enter para omitir, 0 para volver)");
        if ("0".equals(value)) throw new OperationCancelledException();
        return value.isEmpty() ? null : value;
    }

    public int readInt(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero entero valido.");
            }
        }
    }

    public BigDecimal readDecimal(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                BigDecimal number = new BigDecimal(value.replace(',', '.'));
                if (number.compareTo(BigDecimal.ZERO) <= 0) {
                    view.showError("El valor debe ser mayor que cero.");
                    continue;
                }
                return number;
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero valido (ejemplo: 25.5).");
            }
        }
    }

    public LocalDate readDate(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                view.showError("Fecha invalida. Use el formato AAAA-MM-DD (ejemplo: 2026-12-31).");
            }
        }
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
