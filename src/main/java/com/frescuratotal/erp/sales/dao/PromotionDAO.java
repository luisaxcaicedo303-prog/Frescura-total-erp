package com.frescuratotal.erp.sales.dao;

import com.frescuratotal.erp.sales.model.Promotion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * PROCESO: Lee las promociones activas de la tabla promociones. El 50 % de
 * los lotes proximos a vencer esta guardado ahi, asi que se cambia en la
 * base de datos y no hay que tocar el codigo.
 *
 * @author LUISA CAICEDO
 */
public class PromotionDAO {

    // PROMOCIONES ACTIVAS Y VIGENTES EN LA FECHA QUE SE PIDE
    // usa la conexion de la venta para leer dentro de la misma operacion
    public List<Promotion> findActive(Connection connection, LocalDate date)
            throws SQLException {

        String sql = "SELECT id_promocion, nombre, tasa_descuento, "
                + "aplica_estado_lote, aplica_categoria_producto "
                + "FROM promociones "
                + "WHERE activa = TRUE "
                + "AND (fecha_inicio IS NULL OR fecha_inicio <= ?) "
                + "AND (fecha_fin IS NULL OR fecha_fin >= ?) "
                + "ORDER BY tasa_descuento DESC, id_promocion ASC";

        List<Promotion> promotions = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(date));
            statement.setDate(2, Date.valueOf(date));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    // las dos ultimas columnas pueden venir vacias (NULL)
                    promotions.add(new Promotion(
                            resultSet.getInt("id_promocion"),
                            resultSet.getString("nombre"),
                            resultSet.getBigDecimal("tasa_descuento"),
                            resultSet.getObject("aplica_estado_lote", Integer.class),
                            resultSet.getObject("aplica_categoria_producto", Integer.class)));
                }
            }
        }

        return promotions;
    }
}
