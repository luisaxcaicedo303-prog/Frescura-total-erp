package com.frescuratotal.erp.sales.controller;

import com.frescuratotal.erp.common.controller.CancellableInput;
import com.frescuratotal.erp.sales.model.CustomerType;
import com.frescuratotal.erp.sales.model.DocumentType;
import com.frescuratotal.erp.sales.view.SalesConsoleView;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * PROCESO: Lee y revisa lo que la persona escribe en el modulo de ventas.
 * Si escribe 0 en cualquier dato se cancela y vuelve atras. Las lecturas
 * comunes vienen de CancellableInput.
 *
 * @author LUISA CAICEDO
 */
public class SalesInput extends CancellableInput {

    private final SalesConsoleView view;   // pantallas de ventas

    // recibe la vista con la que lee y muestra mensajes
    public SalesInput(SalesConsoleView view) {
        this.view = Objects.requireNonNull(view);
    }

    // lee una linea con la vista de ventas
    @Override
    protected String ask(String fullPrompt) {
        return view.readLine(fullPrompt);
    }

    // muestra un error con la vista de ventas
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

    // cantidad mayor que cero; acepta 2.5 o 2,5
    public BigDecimal readQuantity(String prompt) {
        return readPositiveDecimal(prompt);
    }

    // muestra los tipos de documento y pide escoger uno
    public DocumentType readDocumentType() {
        view.showDocumentTypes();
        DocumentType[] types = DocumentType.values();
        while (true) {
            int option = readPositiveInt("Tipo de documento");
            if (option <= types.length) {
                return types[option - 1];
            }
            error("Elija un numero de la lista.");
        }
    }

    // muestra los tipos de cliente y pide escoger uno
    public CustomerType readCustomerType() {
        view.showCustomerTypes();
        while (true) {
            int option = readPositiveInt("Tipo de cliente");
            try {
                return CustomerType.fromId(option);
            } catch (IllegalArgumentException e) {
                error("Elija un numero de la lista.");
            }
        }
    }

    // confirmacion: S es si, cualquier otra cosa es no
    public boolean confirm(String message) {
        String value = ask(message + " (S/N): ");
        return value.equalsIgnoreCase("S");
    }
}
