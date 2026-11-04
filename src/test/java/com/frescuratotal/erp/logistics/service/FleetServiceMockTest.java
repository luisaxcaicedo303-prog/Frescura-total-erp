package com.frescuratotal.erp.logistics.service;

import com.frescuratotal.erp.logistics.dao.DriverDAO;
import com.frescuratotal.erp.logistics.dao.VehicleDAO;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.Vehicle;
import com.frescuratotal.erp.logistics.model.VehicleStatus;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PROCESO: Prueba las reglas de vehiculos y conductores con datos
 * simulados, sin base de datos.
 *
 * @author LUISA CAICEDO
 */
class FleetServiceMockTest {

    private VehicleDAO vehicleDAO;
    private DriverDAO driverDAO;
    private FleetService service;

    // antes de cada prueba crea DAOs simulados nuevos
    @BeforeEach
    void setUp() {
        vehicleDAO = mock(VehicleDAO.class);
        driverDAO = mock(DriverDAO.class);
        service = new FleetService(vehicleDAO, driverDAO);
    }

    // arma un vehiculo de prueba
    private Vehicle vehicle(int id, VehicleStatus status, boolean onRoute) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setPlate("WKP31" + id);
        vehicle.setCapacity(new BigDecimal("2500"));
        vehicle.setStatus(status);
        vehicle.setOnActiveRoute(onRoute);
        return vehicle;
    }

    // arma un conductor de prueba
    private Driver driver(int id, boolean active, boolean onRoute) {
        Driver driver = new Driver();
        driver.setId(id);
        driver.setName("Conductor " + id);
        driver.setLicenseNumber("C2-1000000" + id);
        driver.setActive(active);
        driver.setOnActiveRoute(onRoute);
        return driver;
    }

    // registra un vehiculo y deja la placa en mayusculas y sin guion
    @Test
    void registraVehiculoConPlacaNormalizada() throws SQLException {
        when(vehicleDAO.plateExists("ABC123")).thenReturn(false);
        when(vehicleDAO.insert(any(Vehicle.class))).thenReturn(11);

        assertEquals(11, service.registerVehicle("abc-123", "Chevrolet NHR", new BigDecimal("2000")));
    }

    // no registra placas repetidas
    @Test
    void noRegistraPlacaRepetida() throws SQLException {
        when(vehicleDAO.plateExists("WKP312")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.registerVehicle("WKP312", "Chevrolet", new BigDecimal("2000")));
        verify(vehicleDAO, never()).insert(any(Vehicle.class));
    }

    // no acepta placas mal escritas ni capacidad cero
    @Test
    void noAceptaDatosMalosDeVehiculo() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registerVehicle("12ABC", "Chevrolet", new BigDecimal("2000")));
        assertThrows(IllegalArgumentException.class,
                () -> service.registerVehicle("ABC123", "Chevrolet", BigDecimal.ZERO));
    }

    // no deja mandar al taller un vehiculo que esta en ruta
    @Test
    void noSacaDeServicioVehiculoEnRuta() throws SQLException {
        when(vehicleDAO.findById(1)).thenReturn(vehicle(1, VehicleStatus.ACTIVE, true));

        assertThrows(IllegalStateException.class,
                () -> service.changeVehicleStatus(1, VehicleStatus.MAINTENANCE));
        verify(vehicleDAO, never()).updateStatus(anyInt(), any());
    }

    // solo muestra como disponibles los vehiculos activos y libres
    @Test
    void soloVehiculosActivosYLibresEstanDisponibles() throws SQLException {
        when(vehicleDAO.findAll()).thenReturn(List.of(
                vehicle(1, VehicleStatus.ACTIVE, false),
                vehicle(2, VehicleStatus.ACTIVE, true),
                vehicle(3, VehicleStatus.MAINTENANCE, false)));

        List<Vehicle> available = service.findAvailableVehicles();

        assertEquals(1, available.size());
        assertEquals(1, available.get(0).getId());
    }

    // registra un conductor y no acepta licencias repetidas
    @Test
    void registraConductorYNoRepiteLicencia() throws SQLException {
        when(driverDAO.licenseExists("C2-55555555")).thenReturn(false);
        when(driverDAO.insert(any(Driver.class))).thenReturn(12);
        assertEquals(12, service.registerDriver("Pedro Gomez", "c2-55555555", "3001234567", null));

        when(driverDAO.licenseExists("C2-10234567")).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.registerDriver("Otro", "C2-10234567", null, null));
    }

    // no deja desactivar un conductor que esta en ruta
    @Test
    void noDesactivaConductorEnRuta() throws SQLException {
        when(driverDAO.findById(4)).thenReturn(driver(4, true, true));

        assertThrows(IllegalStateException.class, () -> service.changeDriverActive(4, false));
        verify(driverDAO, never()).updateActive(anyInt(), anyBoolean());
    }
}
