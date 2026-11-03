

package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * PROCESO: Revisa todos los lotes y cambia su estado segun los dias que
 * faltan para vencer: Proximo a vencer cuando quedan 7 dias o menos y
 * Vencido cuando ya paso la fecha. No toca los lotes en cuarentena ni los
 * rechazados.
 *
 * @author LUISA CAICEDO
 */
public class LotExpirationService {

    private final LotDAO lotDAO;

    // Uso normal: crea por si mismo lo que necesita.
    public LotExpirationService() {
        this(new LotDAO());
    }

    // Lo que necesita llega desde afuera para facilitar las pruebas.
    public LotExpirationService(LotDAO lotDAO) {
        this.lotDAO = Objects.requireNonNull(
                lotDAO,
                "El LotDAO no puede ser null."
        );
    }

    // Determina el estado que corresponde a un lote segun los dias que faltan para
    // su vencimiento.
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

    // Revisa todos los lotes y actualiza los estados que hayan cambiado segun su
    // fecha de vencimiento.
    public List<Lot> updateStatuses() throws SQLException {

        List<Lot> changedLots = new ArrayList<>();

        for (Lot lot : lotDAO.findAll()) {

            LotStatus newStatus = calculateStatus(lot);

            // Solo intenta actualizar si el estado cambio.
            if (newStatus != lot.getStatus()) {

                boolean updated = lotDAO.updateStatusIfEligible(
                        lot.getId(),
                        newStatus
                );

                // Solo registra el cambio si la base de datos
                // confirmo que el lote seguia siendo elegible.
                if (updated) {
                    lot.setStatus(newStatus);
                    changedLots.add(lot);
                }
            }
        }

        return changedLots;
    }
}
