
package com.frescuratotal.erp.suppliers.model;

/**
 * PROCESO: Representa el resultado de evaluar a un proveedor: entregas
 * aprobadas y rechazadas, porcentaje y calificacion.
 *
 * @author LUISA CAICEDO
 */
public class SupplierPerformance {

    // Datos del proveedor evaluado
    private int supplierId;
    private String supplierName;

    // Cantidad de entregas realizadas por el proveedor
    private int totalDeliveries;

    // Cantidad de entregas con productos aprobados
    private int approvedDeliveries;

    // Cantidad de entregas con productos rechazados
    private int rejectedDeliveries;

    // Cantidad de entregas que todavia no tienen inspeccion
    private int pendingDeliveries;

    // Porcentaje de entregas aprobadas
    private double approvalPercentage;

    // Calificacion del proveedor segun su porcentaje
    private String rating;

    // Periodo evaluado (por ejemplo 2026-10). Vacio si es el total
    private String period;

    // Cantidad de entregas con rechazos o cuarentenas
    private int qualityProblems;

    // Cuarentenas y mermas por rechazo de calidad
    private int totalIncidents;

    // Crea una evaluacion sin datos iniciales
    public SupplierPerformance() {
    }

    // Devuelve el identificador del proveedor
    public int getSupplierId() {
        return supplierId;
    }

    // Guarda el identificador del proveedor
    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    // Devuelve el nombre del proveedor
    public String getSupplierName() {
        return supplierName;
    }

    // Guarda el nombre del proveedor
    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    // Devuelve la cantidad total de entregas
    public int getTotalDeliveries() {
        return totalDeliveries;
    }

    // Guarda la cantidad total de entregas
    public void setTotalDeliveries(int totalDeliveries) {
        this.totalDeliveries = totalDeliveries;
    }

    // Devuelve la cantidad de entregas aprobadas
    public int getApprovedDeliveries() {
        return approvedDeliveries;
    }

    // Guarda la cantidad de entregas aprobadas
    public void setApprovedDeliveries(int approvedDeliveries) {
        this.approvedDeliveries = approvedDeliveries;
    }

    // Devuelve la cantidad de entregas rechazadas
    public int getRejectedDeliveries() {
        return rejectedDeliveries;
    }

    // Guarda la cantidad de entregas rechazadas
    public void setRejectedDeliveries(int rejectedDeliveries) {
        this.rejectedDeliveries = rejectedDeliveries;
    }

    // Devuelve la cantidad de entregas sin inspeccion
    public int getPendingDeliveries() {
        return pendingDeliveries;
    }

    // Guarda la cantidad de entregas sin inspeccion
    public void setPendingDeliveries(int pendingDeliveries) {
        this.pendingDeliveries = pendingDeliveries;
    }

    // Devuelve la calificacion del proveedor
    public String getRating() {
        return rating;
    }

    // Guarda la calificacion del proveedor
    public void setRating(String rating) {
        this.rating = rating;
    }

    // Devuelve el periodo evaluado (vacio si es el total)
    public String getPeriod() {
        return period;
    }

    // Guarda el periodo evaluado
    public void setPeriod(String period) {
        this.period = period;
    }

    // Devuelve el porcentaje de entregas aprobadas
    public double getApprovalPercentage() {
        return approvalPercentage;
    }

    // Guarda el porcentaje de entregas aprobadas
    public void setApprovalPercentage(double approvalPercentage) {
        this.approvalPercentage = approvalPercentage;
    }

    // Devuelve la cantidad de entregas con problemas de calidad
    public int getQualityProblems() {
        return qualityProblems;
    }

    // Guarda la cantidad de entregas con problemas de calidad
    public void setQualityProblems(int qualityProblems) {
        this.qualityProblems = qualityProblems;
    }

    // Devuelve la cantidad de incidencias registradas
    public int getTotalIncidents() {
        return totalIncidents;
    }

    // Guarda la cantidad de incidencias registradas
    public void setTotalIncidents(int totalIncidents) {
        this.totalIncidents = totalIncidents;
    }

    // Muestra los resultados de la evaluacion del proveedor
    @Override
    public String toString() {
        return "SupplierPerformance{"
                + "supplierId=" + supplierId
                + ", supplierName='" + supplierName + '\''
                + ", totalDeliveries=" + totalDeliveries
                + ", approvedDeliveries=" + approvedDeliveries
                + ", rejectedDeliveries=" + rejectedDeliveries
                + ", pendingDeliveries=" + pendingDeliveries
                + ", approvalPercentage=" + approvalPercentage
                + ", rating='" + rating + '\''
                + ", period='" + period + '\''
                + ", qualityProblems=" + qualityProblems
                + ", totalIncidents=" + totalIncidents
                + '}';
    }
}
