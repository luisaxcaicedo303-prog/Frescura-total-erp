
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.model;

/**
 *
 * @author LUISA CAICEDO
 */

import java.time.LocalDateTime;

/**
 * Registro de una inspeccion de calidad de un lote
 * Guarda el resultado de la revision realizada por el inspector
 */
public class QualityInspection {

    private int id;
    private int lotId;
    private LocalDateTime inspectionDate;
    private String result;               // Aprobado o Rechazado
    private String inspectorName;
    private String rejectionReason;      // motivo si el lote fue rechazado
    private String notes;
    private Integer userId;              // puede ser null si no hay usuario asociado

    // registro vacio para llenarlo despues
    public QualityInspection() {
    }

    // getters y setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getLotId() {
        return lotId;
    }

    public void setLotId(int lotId) {
        this.lotId = lotId;
    }

    public LocalDateTime getInspectionDate() {
        return inspectionDate;
    }

    public void setInspectionDate(LocalDateTime inspectionDate) {
        this.inspectionDate = inspectionDate;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getInspectorName() {
        return inspectorName;
    }

    public void setInspectorName(String inspectorName) {
        this.inspectorName = inspectorName;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    @Override
    public String toString() {
        return "QualityInspection{id=" + id
                + ", lotId=" + lotId
                + ", result=" + result
                + ", inspectorName=" + inspectorName + "}";
    }
}
