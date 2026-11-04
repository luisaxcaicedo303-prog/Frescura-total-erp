package com.frescuratotal.erp.logistics.controller;

import com.frescuratotal.erp.common.controller.CancellableInput;
import com.frescuratotal.erp.logistics.model.VehicleStatus;
import com.frescuratotal.erp.logistics.view.LogisticsConsoleView;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de
 * logistica. Si escribe 0 en cualquier dato se cancela y vuelve atras.
 * Las lecturas comunes vienen de CancellableInput.
 *
 * @author LUISA CAICEDO
 */
public class LogisticsInput extends CancellableInput {

    // formato para escribir fecha y hora: 2026-11-04 07:30
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LogisticsConsoleView view;   // pantallas de logistica

    // recibe la vista con la que lee y muestra mensajes
    public LogisticsInput(LogisticsConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    // lee una linea con la vista de logistica
    @Override
    protected String ask(String fullPrompt) {
        return view.readLine(fullPrompt);
    }

    // muestra un error con la vista de logistica
    @Override
    protected void error(String message) {
        view.showError(message);
    }

    // recuerda como volver al menu anterior
    public void showReturnHint() {
        view.showMessage("Escriba 0 en cualquier dato para volver al menu anterior.");
        view.showMessage("");
    }

    // texto opcional: si solo presiona Enter devuelve null
    public String readOptionalText(String prompt) {
        return readOptionalText(prompt, "omitir");
    }

    // varios IDs separados por coma, ej. 54,56,57. No deja repetidos.
    public List<Integer> readIdList(String prompt) {
        while (true) {
            String value = ask(prompt(prompt, "separados por coma, 0 para volver"));
            checkCancel(value);
            try {
                List<Integer> ids = new ArrayList<>();
                for (String part : value.split(",")) {
                    if (!part.isBlank()) {
                        int id = Integer.parseInt(part.trim());
                        if (id <= 0) {
                            throw new NumberFormatException();
                        }
                        if (ids.contains(id)) {
                            error("El ID " + id + " esta repetido.");
                            ids = null;
                            break;
                        }
                        ids.add(id);
                    }
                }
                if (ids != null && !ids.isEmpty()) {
                    return ids;
                }
                if (ids != null) {
                    error("Escriba al menos un ID.");
                }
            } catch (NumberFormatException e) {
                error("Escriba numeros mayores que cero separados por coma. Ejemplo: 54,56");
            }
        }
    }

    // fecha y hora opcional (AAAA-MM-DD HH:MM). Enter devuelve null.
    public LocalDateTime readOptionalDateTime(String prompt) {
        while (true) {
            String value = ask(prompt(prompt, "AAAA-MM-DD HH:MM, Enter para omitir, 0 para volver"));
            checkCancel(value);
            if (value.isEmpty()) {
                return null;
            }
            try {
                return LocalDateTime.parse(value, DATE_TIME);
            } catch (DateTimeParseException e) {
                error("Fecha y hora no validas. Ejemplo: 2026-11-04 07:30");
            }
        }
    }

    // muestra los estados de vehiculo y pide escoger uno
    public VehicleStatus readVehicleStatus() {
        VehicleStatus[] values = VehicleStatus.values();
        for (int i = 0; i < values.length; i++) {
            view.showMessage("  " + (i + 1) + ". " + values[i].getDbValue());
        }
        while (true) {
            int option = readPositiveInt("Nuevo estado");
            if (option <= values.length) {
                return values[option - 1];
            }
            error("Elija un numero de la lista.");
        }
    }

    // confirmacion S/N; el 0 tambien cancela
    public boolean confirm(String message) {
        while (true) {
            String value = ask(message + " (S/N, 0 para volver): ");
            checkCancel(value);
            if (value.equalsIgnoreCase("S")) {
                return true;
            }
            if (value.equalsIgnoreCase("N")) {
                return false;
            }
            error("Escriba S para confirmar o N para cancelar.");
        }
    }
}
