# ERP para la Bodega de Alimentos "Frescura Total"

## Descripción

Frescura Total es una bodega que conecta a productores agrícolas con restaurantes, supermercados y tiendas. Este ERP de consola, hecho en Java con MySQL, reemplaza las hojas de cálculo y los registros en papel por un sistema que conecta toda la operación: recibe la mercancía en **lotes** con su fecha de vencimiento y su ubicación en la bodega, cambia cada día el estado de los lotes (Disponible, Próximo a Vencer, Vencido, En Cuarentena), lleva el control de calidad y las mermas, administra los proveedores y su historial de entregas, vende con la estrategia **FEFO** (lo primero que vence es lo primero que sale) aplicando promociones automáticas, genera la **factura en PDF** con CUFE y QR simulados, y despacha los pedidos en **rutas de entrega** con vehículo y conductor hasta que llegan al cliente. Así se reducen las pérdidas por vencimiento, se puede rastrear cada lote desde el proveedor hasta el cliente y se evita vender lo que no hay.

## Autores

- **Luisa Fernanda Caicedo Florez**
- **Juliana Marcela Cañizares Marquez**

## Requerimientos previos

| Software | Versión |
|---|---|
| Java (JDK) | 21 |
| Apache NetBeans IDE | 12 o superior (el proyecto se trabajó en NetBeans con Maven) |
| Apache Maven | 3.9 o superior (NetBeans ya lo trae incluido) |
| MySQL Server | 8.0 |
| Cliente SQL | MySQL Workbench, DBeaver o la consola `mysql` |
| Git | Cualquier versión reciente |

Las librerías se descargan solas con Maven (`pom.xml`): MySQL Connector/J 8.4, jBCrypt 0.4 (contraseñas), Apache PDFBox 2.0 (factura PDF), ZXing 3.5 (código QR), JUnit 5 y Mockito (pruebas).

## Configuración de la base de datos

1. Inicie su servidor MySQL 8.
   *Opcional con Docker:* en `docs/docker-compose.yml` hay un MySQL 8 listo. Ejecute `docker compose -f docs/docker-compose.yml up -d`; el servidor queda en el puerto **3307** con usuario `root` y clave `Campus2026`.
2. Abra el archivo **`docs/database.sql`** en MySQL Workbench o en DBeaver y **ejecútelo completo** (en DBeaver: *Execute SQL Script* o `Alt + X`). También se puede ejecutar desde la terminal:
   ```bash
   mysql -u root -p --default-character-set=utf8mb4 < docs/database.sql
   ```
   El script **borra y vuelve a crear** la base de datos `erp_frescura_total`. Tiene dos partes:
   - **Parte 1, DDL:** el script original del profesor sin cambios (sección 1.1) y, aparte, las adiciones del estudiante marcadas como `ADICION` (sección 1.2): usuarios y roles, la ubicación en la bodega (secciones, pasillos y estantes), la tasa de IVA de cada categoría y el tipo de documento de cada cliente.
   - **Parte 2, DML:** datos de prueba coherentes entre sí: 50 proveedores, 50 productos, 50 clientes, 56 lotes, 53 ventas con sus detalles, 50 facturas, rutas de entrega, conductores, vehículos y usuarios.
   - Como lo pide el punto 4 del enunciado, el proveedor 33 tiene el NIT `SYN-FT-900427-AG`, porque los datos de prueba se generaron con ayuda de una herramienta de IA.
3. *(Opcional)* Ejecute **`docs/verify_database.sql`**. Cada consulta busca datos que rompan una regla (cantidades, estados, totales, rutas…), así que lo esperado es que todas salgan vacías. Las consultas 3 a 6 usan la fecha de referencia de los datos (`2026-10-30`); si las corre otro día, ejecute antes el proceso diario de vencimientos.
4. Configure las credenciales. La aplicación las lee del archivo **`src/main/resources/db.properties`**, desde la clase `com.frescuratotal.erp.common.DatabaseConnection`. Ese archivo no se sube a Git (está en `.gitignore`), así que cópielo desde el ejemplo:
   ```bash
   cp src/main/resources/db.properties.example src/main/resources/db.properties
   ```
   y escriba sus datos:
   ```properties
   db.url=jdbc:mysql://127.0.0.1:3306/erp_frescura_total?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota
   db.user=root
   db.password=su_clave_aqui
   ```
   Si usa el MySQL de Docker, cambie el puerto a `3307`.

### Usuarios de prueba

Todos los usuarios tienen la contraseña **`Frescura2026*`**, guardada en la base de datos como hash BCrypt y nunca en texto plano.

| Correo | Rol | Módulos que ve |
|---|---|---|
| ana@frescura.com | Administrador | Todos, incluida la administración de usuarios |
| pedro@frescura.com | Operario | Inventarios y Calidad, Proveedores y Compras |
| carlos@frescura.com | Inspector | Inventarios y Calidad (inspecciones) |
| juan@frescura.com | Vendedor | Ventas y Facturación |
| andres@frescura.com | Logística | Logística y Entregas |

## Instalación y ejecución

1. **Clonar el repositorio**
   ```bash
   git clone <url-del-repositorio>
   ```
2. **Abrir en NetBeans:** *File → Open Project…* y seleccione la carpeta del proyecto (NetBeans la reconoce como proyecto Maven por el `pom.xml`).
3. **Compilar:** *Run → Clean and Build Project* (`Shift + F11`). La primera vez Maven descarga las librerías.
4. **Ejecutar:** *Run → Run Project* (`F6`). La clase principal es `com.frescuratotal.erp.Main`.
5. **Desde la terminal** (opcional):
   ```bash
   mvn clean package          # compila, corre las pruebas y deja el .jar en target/
   mvn exec:java              # ejecuta la aplicación con todas sus librerías
   ```
   Nota: este es un proyecto Maven, así que lo compilado queda en `target/` y no en `dist/`, que es la carpeta de los proyectos Ant.
6. **Pruebas automáticas:** *Run → Test Project* (`Alt + F6`) o `mvn test`. Hay pruebas unitarias con JUnit 5 y Mockito (FEFO, cálculo de descuentos e IVA, CUFE y QR, validaciones de clientes, usuarios, proveedores, flota y rutas) y pruebas de integración contra MySQL. Si la base de datos no está disponible, las pruebas de integración se saltan en vez de fallar.

Las facturas PDF se guardan en la carpeta **`facturas/`**, los reportes de ventas en **`reportes/`** y el diario de la aplicación en **`logs/erp.log`**, las tres dentro de la carpeta desde donde se ejecuta el programa. Estas carpetas se crean solas al ejecutar y no se suben a Git.

### Recorrido rápido

1. **Inventarios** (operario): recibir un lote → queda Disponible o Próximo a Vencer según su fecha.
2. **Ventas** (vendedor): *Nueva venta* → escoger cliente → agregar productos → *Ver resumen* (muestra el reparto FEFO por lote y el 50 % de descuento en lotes próximos a vencer) → *Confirmar*. Se descuenta el inventario y se crea `facturas/FAC-AAAA-NNNN.pdf`.
3. **Ventas:** *Enviar ventas a despacho* → la venta pasa a **En Preparación**.
4. **Ventas:** *Exportar reporte de ventas (CSV)* → se crea `reportes/reporte_ventas_AAAA-MM-DD.csv` (se abre en Excel) con todas las ventas, el total por cliente, por vendedor y por estado. El programa vuelve a leer el archivo para comprobar que quedó completo y muestra los 5 clientes que más han comprado.
5. **Logística:** *Panel de despachos* → *Crear ruta* (pedidos + vehículo + conductor) → *Iniciar ruta* (**En Tránsito**) → *Registrar entrega* (**Entregada**). Con el último pedido entregado, la ruta queda **Completada**.

## Estructura del proyecto

El código sigue **MVC por componentes**: cada módulo del negocio tiene sus propios paquetes `model`, `view` y `controller`, y además `dao` (acceso a MySQL) y `service` (reglas del negocio), para que los controladores no tengan lógica de negocio ni SQL.

```
src/main/java/com/frescuratotal/erp/
├── Main.java                 // punto de entrada
├── common/                   // conexión a BD, diario (logs), cuadros de consola, menú principal
│   ├── controller/           //   MainController (inicio de sesión, permisos por rol), CancellableInput
│   └── view/                 //   MainMenuView, ConsoleBox, ConsoleScreen
├── inventory/                // Módulo 1: Inventarios y Calidad
│   ├── model/ dao/ service/ view/ controller/
├── suppliers/                // Módulo 2: Proveedores y Compras
│   ├── model/ dao/ service/ view/ controller/
├── sales/                    // Módulo 3: Ventas y Facturación (clientes, FEFO, promociones, factura PDF, reporte CSV)
│   ├── model/ dao/ service/ view/ controller/
├── logistics/                // Módulo 4: Logística y Entregas (panel, rutas, vehículos, conductores)
│   ├── model/ dao/ service/ view/ controller/
└── users/                    // Usuarios, roles e inicio de sesión
    ├── model/ dao/ service/ view/ controller/

src/main/resources/db.properties(.example)   // credenciales de la base de datos
src/test/java/...                            // pruebas JUnit 5 y Mockito
docs/
├── database.sql             // DDL + DML
├── verify_database.sql      // comprobaciones de coherencia de los datos
├── diagrama_er.png          // diagrama entidad-relación
├── diagrama_clases.png      // diagrama de clases UML (model de los 4 módulos, usuarios y clases comunes)
└── docker-compose.yml       // MySQL 8 opcional en Docker
```

El ciclo de vida del producto atraviesa los cuatro módulos: **lote recibido** (proveedor) → **Disponible / Próximo a Vencer** (proceso diario) → **venta** con FEFO (inventario descontado y factura) → **En Preparación → En Tránsito → Entregada** (ruta de entrega). Desde cualquier lote se puede ver de qué proveedor vino y qué clientes lo recibieron.

## Principios y patrones de diseño

### Patrón DAO (Data Access Object)
Todo el SQL está en clases `*DAO` (por ejemplo `LotDAO`, `SupplierDAO`, `SalesDAO`, `RouteDAO`). Usan siempre `PreparedStatement` con parámetros `?`, así que los datos que escribe el usuario nunca se pegan dentro del SQL y se evita la inyección SQL. Los servicios piden datos al DAO sin saber cómo se guardan. Si mañana cambia la base de datos o una tabla, solo se toca el DAO.

### Singleton
`DatabaseConnection` tiene un constructor privado y un único objeto, que se obtiene con `getInstance()`. Ese objeto lee `db.properties` una sola vez y entrega conexiones. Se eligió así para que todo el programa use la misma configuración y la contraseña no quede escrita en el código. `AppLogger` sigue la misma idea: configura una sola vez el diario `logs/erp.log` para todo el ERP.

### MVC con capa de servicios
La **vista** solo muestra y lee datos de la consola, el **controlador** coordina el menú y el **servicio** tiene las reglas. Por ejemplo, `SalesModuleController` no sabe calcular un descuento: se lo pide a `SalesService`, que usa `FefoAllocator` y `SaleCalculator`. Esto permite probar las reglas sin abrir la consola.

### Principio de responsabilidad única (S de SOLID)
Cada clase tiene un solo trabajo. En ventas, `FefoAllocator` solo reparte la cantidad entre lotes, `SaleCalculator` solo hace las cuentas de descuento e IVA, `InvoiceService` solo arma el CUFE y el QR, e `InvoicePdfService` solo dibuja el PDF. En logística, `FleetService` maneja vehículos y conductores y `LogisticsService` maneja rutas y entregas. Así cada pieza es corta, fácil de leer y se prueba por separado.

### Principio abierto/cerrado (O de SOLID)
El descuento del 50 % no está escrito en el código: está en la tabla `promociones` y lo lee `PromotionDAO`. Una promoción nueva (por ejemplo por categoría) se agrega en la base de datos sin modificar las clases. De la misma forma, los estados (`LotStatus`, `SaleStatus`, `RouteStatus`) son `enum`, y agregar un estado no obliga a reescribir los menús.

### Inversión de dependencias (D de SOLID) e inyección por constructor
Los servicios y controladores reciben sus DAO por el constructor (por ejemplo `new SupplierService(supplierDAO)` o `new UserService(userDAO)`). El constructor sin parámetros crea los DAO reales, y en las pruebas se pasan objetos simulados con **Mockito**. Así se prueban reglas como "no desactivar al último administrador" o "no sacar de servicio un vehículo que está en ruta" sin base de datos.

### Template Method (y sustitución de Liskov, la L de SOLID)
`CancellableInput` (en `common/controller`) tiene las lecturas que comparten todos los módulos (texto, enteros, decimales y fechas, donde el `0` cancela) y deja dos pasos abstractos, `ask()` y `error()`. `ConsoleInput`, `SupplierInput`, `SalesInput` y `LogisticsInput` solo dicen con qué vista leen. Cualquiera de ellas funciona donde se espera un `CancellableInput`, y así se evitó copiar el mismo código en cada módulo.

### Command (menús)
Los controladores de módulo arman sus menús como una lista de `MenuItem`. Cada opción guarda una `Action`, que es una interfaz funcional con un solo método. Agregar una opción nueva es agregar un elemento a la lista, sin tocar el ciclo que dibuja el menú.

### Transacciones (unidad de trabajo)
Las operaciones que cambian varias tablas se hacen en **una sola transacción JDBC** con `commit` y `rollback`: recibir un lote, registrar una merma, inspeccionar, confirmar una venta (bloquea los lotes con `SELECT … FOR UPDATE`, guarda la venta y sus detalles, descuenta el inventario y guarda la factura) y crear, iniciar, entregar o cancelar una ruta. Si algo falla en la mitad, no queda nada a medias; por ejemplo, nunca queda una factura de una venta que no se guardó. Si dos usuarios intentan vender las mismas unidades o meter el mismo pedido en dos rutas al mismo tiempo, solo uno lo logra.

### Programación funcional, Stream API y manejo de archivos
- **Lambdas y referencias a métodos:** las opciones de los menús son lambdas (`() -> view.showVehicles(...)`) o referencias (`this::sendToDispatch`) guardadas en la interfaz funcional `Action`; `removeIf(item -> ...)` quita productos del pedido y `Comparator.comparing(SellableLot::getExpirationDate)` ordena los lotes para el FEFO.
- **Stream API:** `SalesReportService` agrupa las ventas con `Collectors.groupingBy` (por cliente y por vendedor) y `Collectors.counting` (por estado), y las ordena con `sorted`; `FleetService` filtra los vehículos y conductores disponibles con `filter`; `FefoAllocator` suma lo disponible con `map` y `reduce`.
- **Manejo de archivos:** la aplicación lee sus credenciales de `db.properties`, escribe las facturas en PDF (`facturas/`), el diario en `logs/erp.log` y el reporte de ventas en CSV (`reportes/`) con `Files.write`. Ese reporte se vuelve a leer con `Files.readAllLines` para comprobar que se escribió completo.
