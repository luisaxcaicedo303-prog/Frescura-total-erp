package com.frescuratotal.erp.logistics.service;

import com.frescuratotal.erp.logistics.model.DispatchOrder;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import com.frescuratotal.erp.users.model.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * PROCESO: Prueba las reglas de las rutas que no necesitan base de datos:
 * datos de la ruta, estados permitidos y carga de los pedidos.
 *
 * @author LUISA CAICEDO
 */
class LogisticsServiceTest {

    // lo que se prueba
    private final LogisticsService service = new LogisticsService();

    // usuario de logistica de prueba
    private final User user = logisticsUser();

    private static User logisticsUser() {
        User user = new User();
        user.setName("Andres Felipe Castro");
        user.setRoleName(User.ROLE_LOGISTICS);
        return user;
    }

    // acepta una ruta con nombre, pedidos y horas en orden
    @Test
    void aceptaRutaCorrecta() {
        assertDoesNotThrow(() -> service.validateRouteRequest("Ruta Norte", List.of(54, 55),
                LocalDateTime.of(2026, 11, 4, 7, 0), LocalDateTime.of(2026, 11, 4, 15, 0), user));
    }

    // no acepta ruta sin nombre, sin pedidos o con pedidos repetidos
    @Test
    void noAceptaRutaIncompleta() {
        assertThrows(IllegalArgumentException.class,
                () -> service.validateRouteRequest(null, List.of(54), null, null, user));
        assertThrows(IllegalArgumentException.class,
                () -> service.validateRouteRequest("Ruta", List.of(), null, null, user));
        assertThrows(IllegalArgumentException.class,
                () -> service.validateRouteRequest("Ruta", List.of(54, 54), null, null, user));
    }

    // la llegada estimada no puede ser antes de la salida
    @Test
    void llegadaDebeSerDespuesDeLaSalida() {
        assertThrows(IllegalArgumentException.class, () -> service.validateRouteRequest("Ruta",
                List.of(54), LocalDateTime.of(2026, 11, 4, 15, 0),
                LocalDateTime.of(2026, 11, 4, 7, 0), user));
    }

    // solo se puede hacer cada paso si la ruta esta en el estado correcto
    @Test
    void revisaElEstadoDeLaRuta() {
        assertDoesNotThrow(() -> service.requireStatus(RouteStatus.PLANNED, RouteStatus.PLANNED, "iniciar"));
        assertThrows(IllegalStateException.class,
                () -> service.requireStatus(RouteStatus.COMPLETED, RouteStatus.PLANNED, "iniciar"));
        assertThrows(IllegalStateException.class,
                () -> service.requireStatus(RouteStatus.PLANNED, RouteStatus.IN_TRANSIT, "registrar entregas en"));
        assertThrows(IllegalArgumentException.class,
                () -> service.requireStatus(null, RouteStatus.PLANNED, "iniciar"));
    }

    // suma bien la carga de los pedidos
    @Test
    void sumaLaCargaDeLosPedidos() {
        DispatchOrder a = new DispatchOrder(1, "VEN-1", LocalDateTime.now(), "A", "Calle 1",
                BigDecimal.TEN, 1, new BigDecimal("22.5"));
        DispatchOrder b = new DispatchOrder(2, "VEN-2", LocalDateTime.now(), "B", "Calle 2",
                BigDecimal.TEN, 2, new BigDecimal("100"));

        assertEquals(0, new BigDecimal("122.5").compareTo(service.totalLoad(List.of(a, b))));
    }
}
