package com.frescuratotal.erp.sales.model;

/**
 * PROCESO: Datos de Frescura Total que salen en la factura
 * (tabla informacion_empresa).
 *
 * @param name     nombre de la empresa
 * @param nit      NIT de la empresa
 * @param address  direccion
 * @param city     ciudad
 * @param phone    telefono
 * @param email    correo
 *
 * @author LUISA CAICEDO
 */
public record CompanyInfo(
        String name,
        String nit,
        String address,
        String city,
        String phone,
        String email) {
}
