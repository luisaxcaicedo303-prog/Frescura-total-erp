package com.frescuratotal.erp.common.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * PROCESO: Lecturas de consola que comparten todos los modulos (texto,
 * enteros, decimales y fechas). En cualquier dato, escribir 0 cancela la
 * operacion con OperationCancelledException. Cada modulo hereda esta clase
 * y solo dice con que vista lee y muestra errores.
 *
 * @author LUISA CAICEDO
 */
public abstract class CancellableInput {

    protected static final String CANCEL = "0";

    // lee una linea con el mensaje ya armado
    protected abstract String ask(String fullPrompt);

    // muestra un error de validacion
    protected abstract void error(String message);

    // arma el mensaje: "Cantidad (0 para volver): "
    protected String prompt(String text, String hint) {
        return text + " (" + hint + "): ";
    }

    // Opcion de un menu: aqui el 0 es una opcion mas (volver).
    public int readMenuOption() {
        while (true) {
            String value = ask("Seleccione una opcion: ");
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                error("Escriba un numero valido.");
            }
        }
    }

    // Texto que no puede quedar vacio.
    public String readRequiredText(String text) {
        while (true) {
            String value = ask(prompt(text, "0 para volver"));
            checkCancel(value);
            if (!value.isEmpty()) {
                return value;
            }
            error("Este dato es obligatorio.");
        }
    }

    // Texto opcional: Enter devuelve null. emptyMeaning dice que pasa con Enter.
    public String readOptionalText(String text, String emptyMeaning) {
        String value = ask(prompt(text, "Enter para " + emptyMeaning + ", 0 para volver"));
        checkCancel(value);
        return value.isEmpty() ? null : value;
    }

    // Cualquier numero entero distinto de 0.
    public int readInt(String text) {
        while (true) {
            String value = ask(prompt(text, "0 para volver"));
            checkCancel(value);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                error("Escriba un numero entero valido.");
            }
        }
    }

    // Numero entero mayor que cero (por ejemplo, un ID).
    public int readPositiveInt(String text) {
        while (true) {
            int number = readInt(text);
            if (number > 0) {
                return number;
            }
            error("El numero debe ser mayor que cero.");
        }
    }

    // Decimal mayor que cero. Acepta 2.5 o 2,5.
    public BigDecimal readPositiveDecimal(String text) {
        while (true) {
            String value = ask(prompt(text, "0 para volver"));
            checkCancel(value);
            try {
                BigDecimal number = new BigDecimal(value.replace(',', '.'));
                if (number.signum() > 0) {
                    return number;
                }
                error("El valor debe ser mayor que cero.");
            } catch (NumberFormatException e) {
                error("Escriba un numero valido (ejemplo: 25.5).");
            }
        }
    }

    // Fecha obligatoria con formato AAAA-MM-DD.
    public LocalDate readDate(String text) {
        while (true) {
            String value = ask(prompt(text, "0 para volver"));
            checkCancel(value);
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                error("Fecha invalida. Use el formato AAAA-MM-DD (ejemplo: 2026-12-31).");
            }
        }
    }

    // Fecha opcional con formato AAAA-MM-DD. Enter devuelve null.
    public LocalDate readOptionalDate(String text) {
        while (true) {
            String value = ask(prompt(text, "AAAA-MM-DD, Enter para omitir, 0 para volver"));
            checkCancel(value);
            if (value.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                error("Fecha no valida. Ejemplo: 2026-10-31");
            }
        }
    }

    protected void checkCancel(String value) {
        if (CANCEL.equals(value)) {
            throw new OperationCancelledException();
        }
    }
}
