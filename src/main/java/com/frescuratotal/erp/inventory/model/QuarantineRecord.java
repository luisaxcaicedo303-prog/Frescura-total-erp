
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
 * Registro de cuando un lote entra a cuarentena
 * Guarda el motivo y si el inspector ya lo resolvio
 */
public class QuarantineRecord {

    private int id;
    private int lotId;
    private String reason;                // por que se mando a cuarentena
    private String user;                  // quien lo registro
    private LocalDateTime registeredAt;
    private boolean resolved;             // true cuando el inspector ya decidio
    private LocalDateTime resolvedAt;
    private String resolutionNotes;

    // registro vacio para llenarlo despues
    public QuarantineRecord() {
    }

    // getters y setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getLotId() { return lotId; }
    public void setLotId(int lotId) { this.lotId = lotId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getUser() { return user; }
    public void setUser(String user) { this.user = user; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    @Override
    public String toString() {
        return "QuarantineRecord{id=" + id + ", lotId=" + lotId
                + ", reason=" + reason + ", resolved=" + resolved + "}";
    }
}
