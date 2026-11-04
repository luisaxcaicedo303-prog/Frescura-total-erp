package com.frescuratotal.erp.logistics.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.logistics.dao.DriverDAO;
import com.frescuratotal.erp.logistics.dao.VehicleDAO;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.Vehicle;
import com.frescuratotal.erp.logistics.model.VehicleStatus;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * PROCESO: Reglas de la flota: registrar vehiculos y conductores, revisar
 * que sus datos esten bien y cambiar su estado sin afectar una ruta que
 * este en curso.
 *
 * @author LUISA CAICEDO
 */
public class FleetService {

    // diario del programa (logs/erp.log)
    private static final Logger LOG = AppLogger.get(FleetService.class);

    // placa colombiana: 3 letras y 3 numeros (carros) o 3 letras, 2 numeros y una letra (motos)
    private static final Pattern PLATE = Pattern.compile("^[A-Z]{3}\\d{2}[A-Z0-9]$");

    // licencia: letras, numeros y guiones, entre 5 y 50
    private static final Pattern LICENSE = Pattern.compile("^[A-Z0-9-]{5,50}$");

    // correo y telefono como en el resto del ERP
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9 ()+-]{7,20}$");

    // la columna capacidad es DECIMAL(10,2)
    private static final BigDecimal MAX_CAPACITY = new BigDecimal("99999999.99");

    private final VehicleDAO vehicleDAO;
    private final DriverDAO driverDAO;

    // uso normal: crea sus propios DAO
    public FleetService() {
        this(new VehicleDAO(), new DriverDAO());
    }

    // los DAO llegan desde afuera para facilitar las pruebas
    public FleetService(VehicleDAO vehicleDAO, DriverDAO driverDAO) {
        this.vehicleDAO = Objects.requireNonNull(vehicleDAO);
        this.driverDAO = Objects.requireNonNull(driverDAO);
    }

    // ------------------------------------------------------------ vehiculos

    // todos los vehiculos
    public List<Vehicle> findAllVehicles() throws SQLException {
        return vehicleDAO.findAll();
    }

    // solo los que se pueden poner en una ruta ahora mismo
    public List<Vehicle> findAvailableVehicles() throws SQLException {
        return vehicleDAO.findAll().stream().filter(Vehicle::isAvailable).toList();
    }

    // revisa los datos y guarda un vehiculo nuevo (queda Activo). Devuelve su id.
    public int registerVehicle(String plate, String model, BigDecimal capacity) throws SQLException {

        Vehicle vehicle = new Vehicle();
        vehicle.setPlate(normalizePlate(plate));
        vehicle.setModel(clean(model));
        vehicle.setCapacity(capacity);
        vehicle.setStatus(VehicleStatus.ACTIVE);

        validateVehicle(vehicle);

        if (vehicleDAO.plateExists(vehicle.getPlate())) {
            throw new IllegalStateException("Ya existe un vehiculo con la placa " + vehicle.getPlate() + ".");
        }

        int id = vehicleDAO.insert(vehicle);
        LOG.info("Vehiculo registrado: " + vehicle.getPlate() + " (id " + id + ")");
        return id;
    }

    // cambia el estado de un vehiculo. No deja sacar de servicio uno que esta en ruta.
    public void changeVehicleStatus(int vehicleId, VehicleStatus status) throws SQLException {

        Vehicle vehicle = vehicleDAO.findById(vehicleId);
        if (vehicle == null) {
            throw new IllegalArgumentException("No existe un vehiculo con ese ID.");
        }
        if (vehicle.getStatus() == status) {
            throw new IllegalArgumentException("El vehiculo ya esta en estado " + status.getDbValue() + ".");
        }
        if (status != VehicleStatus.ACTIVE && vehicle.isOnActiveRoute()) {
            throw new IllegalStateException(
                    "El vehiculo esta en una ruta Planificada o En Transito. Termine o cancele la ruta primero.");
        }

        vehicleDAO.updateStatus(vehicleId, status);
        LOG.info("Vehiculo " + vehicle.getPlate() + " ahora esta " + status.getDbValue());
    }

    // revisa placa, modelo y capacidad
    void validateVehicle(Vehicle vehicle) {
        if (vehicle.getPlate() == null || !PLATE.matcher(vehicle.getPlate()).matches()) {
            throw new IllegalArgumentException("Placa no valida. Ejemplos: WKP312 o ABC12D.");
        }
        if (vehicle.getModel() != null && vehicle.getModel().length() > 100) {
            throw new IllegalArgumentException("El modelo no puede superar 100 caracteres.");
        }
        if (vehicle.getCapacity() == null || vehicle.getCapacity().signum() <= 0
                || vehicle.getCapacity().compareTo(MAX_CAPACITY) > 0
                || vehicle.getCapacity().stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "La capacidad debe ser mayor que cero y tener maximo 2 decimales.");
        }
    }

    // ------------------------------------------------------------ conductores

    // todos los conductores
    public List<Driver> findAllDrivers() throws SQLException {
        return driverDAO.findAll();
    }

    // solo los que se pueden poner en una ruta ahora mismo
    public List<Driver> findAvailableDrivers() throws SQLException {
        return driverDAO.findAll().stream().filter(Driver::isAvailable).toList();
    }

    // revisa los datos y guarda un conductor nuevo (queda activo). Devuelve su id.
    public int registerDriver(String name, String license, String phone, String email)
            throws SQLException {

        Driver driver = new Driver();
        driver.setName(clean(name));
        driver.setLicenseNumber(license == null ? null : clean(license).toUpperCase());
        driver.setPhone(clean(phone));
        driver.setEmail(clean(email));
        driver.setActive(true);

        validateDriver(driver);

        if (driverDAO.licenseExists(driver.getLicenseNumber())) {
            throw new IllegalStateException("Ya existe un conductor con la licencia "
                    + driver.getLicenseNumber() + ".");
        }

        int id = driverDAO.insert(driver);
        LOG.info("Conductor registrado: " + driver.getName() + " (id " + id + ")");
        return id;
    }

    // activa o desactiva un conductor. No deja desactivar uno que esta en ruta.
    public void changeDriverActive(int driverId, boolean active) throws SQLException {

        Driver driver = driverDAO.findById(driverId);
        if (driver == null) {
            throw new IllegalArgumentException("No existe un conductor con ese ID.");
        }
        if (driver.isActive() == active) {
            throw new IllegalArgumentException(active
                    ? "El conductor ya esta activo." : "El conductor ya esta inactivo.");
        }
        if (!active && driver.isOnActiveRoute()) {
            throw new IllegalStateException(
                    "El conductor esta en una ruta Planificada o En Transito. Termine o cancele la ruta primero.");
        }

        driverDAO.updateActive(driverId, active);
        LOG.info("Conductor " + driver.getName() + (active ? " activado" : " desactivado"));
    }

    // revisa nombre, licencia, telefono y correo
    void validateDriver(Driver driver) {
        if (driver.getName() == null) {
            throw new IllegalArgumentException("El nombre del conductor es obligatorio.");
        }
        if (driver.getName().length() > 255) {
            throw new IllegalArgumentException("El nombre no puede superar 255 caracteres.");
        }
        if (driver.getLicenseNumber() == null || !LICENSE.matcher(driver.getLicenseNumber()).matches()) {
            throw new IllegalArgumentException(
                    "Licencia no valida: letras, numeros o guiones, minimo 5. Ejemplo: C2-10234567.");
        }
        if (driver.getPhone() != null && !PHONE.matcher(driver.getPhone()).matches()) {
            throw new IllegalArgumentException("El telefono no es valido.");
        }
        if (driver.getEmail() != null
                && (driver.getEmail().length() > 100 || !EMAIL.matcher(driver.getEmail()).matches())) {
            throw new IllegalArgumentException("El correo electronico no es valido.");
        }
    }

    // ------------------------------------------------------------ ayudas

    // placa en mayusculas y sin espacios ni guiones: "wkp-312" -> "WKP312"
    String normalizePlate(String plate) {
        return plate == null ? null : plate.toUpperCase().replaceAll("[\\s-]", "");
    }

    // quita espacios de sobra; si queda vacio devuelve null
    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        return trimmed.isEmpty() ? null : trimmed;
    }
}
