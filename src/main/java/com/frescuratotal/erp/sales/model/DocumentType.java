package com.frescuratotal.erp.sales.model;

import java.util.regex.Pattern;

/**
 * PROCESO: Lista los tipos de documento que puede tener un cliente
 * (columna clientes.tipo_documento). Cada tipo sabe como debe verse su
 * numero para revisar que este bien escrito.
 *
 * @author LUISA CAICEDO
 */
public enum DocumentType {

    CC("Cedula de ciudadania", "^\\d{5,10}$", "solo numeros, entre 5 y 10 digitos"),
    CE("Cedula de extranjeria", "^\\d{6,10}$", "solo numeros, entre 6 y 10 digitos"),
    NIT("NIT", "^\\d{8,10}-\\d$", "numero y digito de verificacion, ej. 900123456-7"),
    PP("Pasaporte", "^[A-Za-z0-9]{5,15}$", "letras y numeros, entre 5 y 15 caracteres"),
    TI("Tarjeta de identidad", "^\\d{10,11}$", "solo numeros, 10 u 11 digitos");

    private final String description;   // nombre completo del documento
    private final Pattern format;       // como debe verse el numero
    private final String formatHint;    // ayuda que se le muestra al usuario

    DocumentType(String description, String regex, String formatHint) {
        this.description = description;
        this.format = Pattern.compile(regex);
        this.formatHint = formatHint;
    }

    public String getDescription() {
        return description;
    }

    public String getFormatHint() {
        return formatHint;
    }

    // revisa si el numero tiene la forma correcta para este tipo
    public boolean isValidNumber(String number) {
        return number != null && format.matcher(number).matches();
    }

    // convierte el texto guardado en la base de datos (CC, NIT, ...) en el tipo
    public static DocumentType fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("El tipo de documento es obligatorio.");
        }
        return DocumentType.valueOf(code.trim().toUpperCase());
    }
}
