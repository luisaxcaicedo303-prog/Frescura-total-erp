
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.model;

/**
 *
 * @author LUISA CAICEDO
 */

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registro de una merma (producto que se pierde)
 * Guarda de que lote salio, cuanto se perdio y por que
 */
public class WasteRecord {

    private int id;
    private int lotId;
    private Integer inspectionId;       // null si la merma no viene de una inspeccion
    private BigDecimal quantityLost;    // cantidad que se perdio
    private String reason;              // vencido o danado u otra razon
    private LocalDateTime registeredAt;
    private String user;                // quien la registro

    // registro vacio para llenarlo despues
    public WasteRecord() {
    }

    // getters y setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getLotId() { return lotId; }
    public void setLotId(int lotId) { this.lotId = lotId; }

    public Integer getInspectionId() { return inspectionId; }
    public void setInspectionId(Integer inspectionId) { this.inspectionId = inspectionId; }

    public BigDecimal getQuantityLost() { return quantityLost; }
    public void setQuantityLost(BigDecimal quantityLost) { this.quantityLost = quantityLost; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    public String getUser() { return user; }
    public void setUser(String user) { this.user = user; }

    @Override
    public String toString() {
        return "WasteRecord{id=" + id + ", lotId=" + lotId
                + ", quantityLost=" + quantityLost + ", reason=" + reason + "}";
    }
}