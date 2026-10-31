
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.service;

/**
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Revisa los lotes y les cambia el estado según su fecha de vencimiento.
 * Es el proceso que se simula una vez al día.
 */
public class LotExpirationService {

    private final LotDAO lotDAO;

    // Uso normal: crea su propio DAO.
    public LotExpirationService() {
        this(new LotDAO());
    }

    // El DAO llega desde afuera para facilitar las pruebas.
    public LotExpirationService(LotDAO lotDAO) {
        this.lotDAO = Objects.requireNonNull(
                lotDAO,
                "El LotDAO no puede ser null."
        );
    }

    /**
     * Determina el estado que corresponde a un lote
     * según los días que faltan para su vencimiento.
     *
     * Los lotes en cuarentena, vencidos o rechazados
     * conservan su estado.
     *
     * @param lot lote que se desea evaluar
     * @return estado correspondiente
     */
    public LotStatus calculateStatus(Lot lot) {

        Objects.requireNonNull(
                lot,
                "El lote no puede ser null."
        );

        if (lot.getStatus() == LotStatus.IN_QUARANTINE
                || lot.getStatus() == LotStatus.EXPIRED
                || lot.getStatus() == LotStatus.REJECTED) {

            return lot.getStatus();
        }

        if (lot.isExpired()) {
            return LotStatus.EXPIRED;
        }

        if (lot.isNearExpiry()) {
            return LotStatus.NEAR_EXPIRY;
        }

        return LotStatus.AVAILABLE;
    }

    /**
     * Revisa todos los lotes y actualiza los estados
     * que hayan cambiado según su fecha de vencimiento.
     *
     * Solo actualiza lotes que todavía estén en AVAILABLE
     * o NEAR_EXPIRY en la base de datos.
     *
     * @return lista de lotes cuyo estado fue actualizado
     * @throws SQLException si ocurre un error de base de datos
     */
    public List<Lot> updateStatuses() throws SQLException {

        List<Lot> changedLots = new ArrayList<>();

        for (Lot lot : lotDAO.findAll()) {

            LotStatus newStatus = calculateStatus(lot);

            // Solo intenta actualizar si el estado cambió.
            if (newStatus != lot.getStatus()) {

                boolean updated = lotDAO.updateStatusIfEligible(
                        lot.getId(),
                        newStatus
                );

                // Solo registra el cambio si la base de datos
                // confirmó que el lote seguía siendo elegible.
                if (updated) {
                    lot.setStatus(newStatus);
                    changedLots.add(lot);
                }
            }
        }

        return changedLots;
    }
}

