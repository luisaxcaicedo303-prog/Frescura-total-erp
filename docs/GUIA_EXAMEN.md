# Guía de estudio — ERP Frescura Total (Módulos 1 y 2)

Esta guía sirve para **entender y sustentar** el proyecto. Está escrita en lenguaje simple. Léela en orden y practica las preguntas del final.

---

## 1. ¿Qué hace el proyecto?

Es un programa de consola (se usa escribiendo en pantalla) para la bodega "Frescura Total". Resuelve dos problemas:

- **Módulo 1 – Inventarios y Calidad:** saber qué hay en la bodega, de qué proveedor viene, cuándo vence y si está sano para vender.
- **Módulo 2 – Proveedores y Compras:** tener el directorio de proveedores, qué productos vende cada uno y cómo han respondido en sus entregas.

Los datos se guardan en una base de datos **MySQL** (27 tablas, el script está en `docs/database.sql`).

---

## 2. Cómo está organizado (la idea más importante)

Todo el código sigue el mismo camino, en capas. Cada capa hace una sola cosa:

```
Persona  →  VISTA  →  CONTROLADOR  →  SERVICIO  →  DAO  →  BASE DE DATOS
          (dibuja)   (pide y reparte)  (reglas)    (consultas SQL)
```

| Capa | Para qué sirve | Ejemplo |
|---|---|---|
| **Vista** (`view`) | Muestra menús y tablas. No decide nada. | `LotView` |
| **Controlador** (`controller`) | Lee lo que escribe la persona y llama al servicio. | `QualityController` |
| **Servicio** (`service`) | Tiene las **reglas del negocio** ("no se puede vender un lote vencido"). | `QualityInspectionService` |
| **DAO** (`dao`) | Es el único que escribe consultas SQL. | `LotDAO` |
| **Modelo** (`model`) | Representa una cosa del negocio: un lote, un proveedor. | `Lot` |

**Ejemplo completo — "enviar un lote a cuarentena":**
1. La persona elige la opción en el menú (`InventoryController`).
2. `QualityController` le pide el número de lote y el motivo.
3. `QualityInspectionService.sendToQuarantine` revisa las reglas (no está vencido, tiene existencias, no estaba ya en cuarentena).
4. `LotDAO` y `QuarantineRecordDAO` guardan los cambios en la base de datos.
5. La vista muestra "Lote enviado a cuarentena".

**Por qué se hace así:** si mañana cambia la regla de negocio, solo se toca el servicio; si cambia el diseño de pantalla, solo la vista.

---

## 3. Cómo se ejecuta

1. Instalar JDK 21, NetBeans y MySQL 8.
2. Ejecutar `docs/database.sql` en MySQL Workbench (⚠️ **borra** la base `erp_frescura_total` si ya existe).
3. Copiar `src/main/resources/db.properties.example` como `db.properties` y poner tu usuario y clave de MySQL.
4. En NetBeans: *Clean and Build* y ejecutar `Main.java`.

Los pasos completos están en `LEEME_ANTES_DE_EJECUTAR.txt`.

---

## 4. Roles: quién puede hacer qué

| Rol | Menú principal | Dentro de Inventarios |
|---|---|---|
| **Administrador** | Todos los módulos | Todo, **menos** la inspección de calidad |
| **Operario** | Inventarios y Proveedores | Recibir lote, consultar, trazabilidad, cuarentena, mermas |
| **Inspector** | Solo Inventarios | Consultar, trazabilidad, **inspección de calidad**, consultar mermas |
| Vendedor / Logística | Solo sus módulos (3 y 4, aún no construidos) | — |

La revisión diaria manual (opción 8 de Inventarios) solo la ve el administrador.

En Proveedores: el administrador gestiona todo (directorio, catálogo, historial y evaluación); el operario solo consulta proveedores y catálogo.

---

## 5. Módulo 1 explicado punto por punto (según el enunciado)

### 5.1 Recepción y lotificación
- **Qué hace:** cuando llega un camión, se registra el producto, el proveedor, la cantidad, el precio, la fecha de vencimiento y el estante donde se guarda.
- **Número de lote único:** el sistema crea uno solo, con la forma `LOT-2026-3F9A12BC` (año + 8 caracteres al azar). Está en `LotDAO.generateLotNumber`.
- **Reglas que revisa** (`InventoryService.receiveLot`): el producto existe; el proveedor existe, está **activo** y **sí vende** ese producto; hay fecha de vencimiento.
- **Estante:** la sección de la bodega se sugiere según la categoría del producto y se valida que el estante tenga espacio (`LotDAO.insert`).
- **Estado inicial:** se calcula según los días para vencer (si le quedan 7 o menos entra como "Próximo a vencer").

### 5.2 Trazabilidad total
Clase: `LotTraceabilityDAO` (y `InventoryService`). Responde las tres preguntas del enunciado:
- *¿De qué proveedor vino el lote del estante A-05?* → consulta por ubicación y proveedor.
- *¿Qué clientes recibieron el lote XYZ?* → une lote → detalle de venta → venta → cliente.
- *¿Cuántas unidades quedan del lote?* → consulta de lotes con existencias, por producto.

### 5.3 Estados y alertas
Cinco estados (`LotStatus`): **Disponible, Próximo a vencer, Vencido, En cuarentena, Rechazado** (este último lo agregué yo para diferenciar un lote rechazado en inspección de uno vencido).

La revisión diaria (`LotExpirationService`):
- le quedan **7 días o menos** → Próximo a vencer;
- la fecha ya pasó → Vencido;
- un lote en cuarentena, vencido o rechazado **no se toca**.

Se ejecuta de **tres formas**: al iniciar sesión, desde la opción 8 del menú de Inventarios, y **automáticamente cada noche a las 12:05 a. m.** mientras el programa esté abierto (`DailyExpirationScheduler`, mejora nueva).

Al entrar al sistema también aparece una alerta con cuántos lotes están por vencer o vencidos.

### 5.4 Cuarentena e inspección
Clase: `QualityInspectionService`.
- **Enviar a cuarentena:** el lote queda bloqueado para la venta. No se puede si ya está en cuarentena, rechazado, vencido o sin existencias.
- **Inspección:** solo un usuario **activo con rol Inspector** puede decidir (se valida en el servicio, no solo en el menú).
  - **Aprobado:** el lote vuelve a la venta (su estado se recalcula según la fecha).
  - **Rechazado:** se pide el motivo, lo que quedaba se registra como **merma**, el lote queda en 0 y en estado Rechazado.
- Todo se guarda **completo o no se guarda** (ver "operación completa" en el glosario).

### 5.5 Mermas
Clase: `WasteRecordService`.
- **Registrar merma:** lote, cantidad, motivo y quién la registra. Descuenta del inventario. No permite descontar más de lo que hay, ni en lotes en cuarentena o rechazados.
- **Dar de baja un lote vencido:** pasa todo el lote a merma.
- **Consultar mermas:** historial, de la más reciente a la más antigua.

---

## 6. Módulo 2 explicado punto por punto

### 6.1 Directorio de proveedores
Clase: `SupplierService`. Registrar, buscar (por nombre o NIT), editar y activar/desactivar.
Validaciones: nombre obligatorio, NIT de 5 a 20 caracteres (letras, números y guiones), correo con formato válido, teléfono válido, y **no se repite el NIT**.
Un proveedor no se borra: se **desactiva**, para no perder su historial.

### 6.2 Catálogo de productos del proveedor
Clase: `SupplierCatalogService`. Dice qué productos puede suministrar cada proveedor.
- No se agregan productos a un proveedor **inactivo**.
- No se repite un producto en el mismo proveedor.
- **No se puede quitar un producto si dejaría de tener proveedores activos** (porque entonces no se podría recibir mercancía de ese producto).
- Se puede buscar "¿quién vende tomate?" y ver solo proveedores activos.

### 6.3 Historial de compras y evaluación
- **Historial** (`SupplierHistoryService`): cada lote recibido queda ligado a su proveedor. Se puede filtrar por proveedor, producto y fechas, y ver un resumen de compras.
- **Evaluación** (`SupplierPerformanceService`): se calcula el porcentaje de entregas aprobadas sobre las inspeccionadas:

| Porcentaje de aprobadas | Calificación |
|---|---|
| 90 % o más | Excelente |
| 75 % o más | Buena |
| 50 % o más | Regular |
| Menos de 50 % | Deficiente |
| Sin inspecciones | Sin evaluar |

También se ve mes por mes.

---

## 7. Qué hace cada clase

### Parte común (arranque, conexión, mensajes)

| Clase | ¿Qué proceso hace? |
|---|---|
| `AppLogger` | Guarda un diario de lo que pasa en el programa (errores y operaciones importantes) en el archivo logs/erp.log. No escribe en pantalla para no mezclarse con los menus. |
| `ConsoleBox` | Dibuja cuadros y lineas en la consola para que los menus y las tablas se vean ordenados. |
| `DatabaseConnection` | Abre la conexion con la base de datos MySQL. Lee el usuario y la clave del archivo db.properties para no dejarlos escritos dentro del codigo. |
| `Main` | Es la puerta de entrada del programa. Prepara la consola para que se vean bien las letras y le entrega el control al menu principal. |
| `MainController` | Maneja el recorrido completo del programa: pide el inicio de sesion, revisa los vencimientos, muestra el menu principal y abre el modulo que la persona elija segun su rol. |
| `MainMenuView` | Muestra las pantallas del menu principal: bienvenida, opciones segun el rol, alertas de vencimiento y mensajes de despedida. |
| `OperationCancelledException` | Avisa que la persona escribio 0 para cancelar lo que estaba haciendo y volver al menu anterior. |

### Módulo 1 · Controladores (reciben lo que pide la persona)

| Clase | ¿Qué proceso hace? |
|---|---|
| `ConsoleInput` | Lee y revisa lo que la persona escribe en el modulo de inventario (texto, numeros, fechas y si/no). Si escribe 0 se cancela la operacion. |
| `InventoryController` | Controla el menu del modulo de Inventarios y Calidad. Segun el rol (administrador, operario o inspector) deja entrar a cada opcion y llama al controlador que corresponde. |
| `LotController` | Maneja los procesos de lotes: recibir mercancia, consultar lotes, rastrear un lote (su proveedor y sus clientes) y ejecutar la revision de vencimientos. |
| `QualityController` | Maneja los procesos de calidad: mandar un lote a cuarentena y dejar que el inspector decida si se aprueba o se rechaza. |
| `WasteController` | Maneja los procesos de mermas: registrar productos perdidos, dar de baja los lotes vencidos y consultar el historial de mermas. |

### Módulo 1 · Servicios (las reglas del negocio)

| Clase | ¿Qué proceso hace? |
|---|---|
| `DailyExpirationScheduler` | Ejecuta solo, una vez al dia, la revision de vencimientos mientras el programa esta abierto. Asi los lotes cambian a Proximo a vencer o Vencido sin que nadie tenga que acordarse de hacerlo. |
| `InventoryService` | Reune las reglas principales del inventario: recibir mercancia validando los datos y consultar lotes, ubicaciones y trazabilidad. |
| `LotExpirationService` | Revisa todos los lotes y cambia su estado segun los dias que faltan para vencer: Proximo a vencer cuando quedan 7 dias o menos y Vencido cuando ya paso la fecha. No toca los lotes en cuarentena ni los rechazados. |
| `QualityInspectionService` | Maneja las reglas de calidad: enviar un lote a cuarentena y registrar la decision del inspector. Si aprueba, el lote vuelve a la venta; si rechaza, lo que queda pasa a merma. Cada operacion se guarda completa o no se guarda. |
| `WasteRecordService` | Maneja las reglas de las mermas: registrar productos perdidos y dar de baja lotes vencidos, descontando la cantidad del inventario. |

### Módulo 1 · DAO (hablan con la base de datos)

| Clase | ¿Qué proceso hace? |
|---|---|
| `CategoryDAO` | Lee de la base de datos las categorias de producto (frutas, lacteos, etc.). |
| `LotDAO` | Guarda y consulta los lotes en la base de datos: crea el lote con su numero, lo busca de varias formas, le cambia el estado y le descuenta cantidades. |
| `LotTraceabilityDAO` | Hace las consultas de trazabilidad: de que proveedor viene un lote y a que clientes se les vendio. |
| `ProductDAO` | Guarda y consulta los productos, su categoria y los proveedores que los pueden suministrar. |
| `QualityInspectionDAO` | Guarda y consulta las inspecciones de calidad que el inspector hace a los lotes. |
| `QuarantineRecordDAO` | Guarda y consulta los registros de cuarentena: cuando entra un lote, por que y cuando se resuelve. |
| `WarehouseLocationDAO` | Consulta la ubicacion dentro de la bodega: secciones, pasillos y estantes con espacio libre. |
| `WasteRecordDAO` | Guarda y consulta los registros de merma (productos perdidos). |

### Módulo 1 · Modelos (los "objetos" del negocio)

| Clase | ¿Qué proceso hace? |
|---|---|
| `Category` | Representa una categoria de producto. |
| `InspectionResult` | Lista los dos resultados posibles de una inspeccion: Aprobado o Rechazado. |
| `Lot` | Representa un lote de mercancia con su producto, proveedor, cantidad, fechas y estado. Tambien calcula cuantos dias le faltan para vencer y si se puede vender. |
| `LotSale` | Representa la venta de un lote a un cliente. Sirve para saber a quien se le entrego mercancia de un lote. |
| `LotStatus` | Lista los estados que puede tener un lote: Disponible, Proximo a vencer, Vencido, En cuarentena y Rechazado. |
| `Product` | Representa un producto que maneja la bodega. |
| `QualityInspection` | Representa el resultado de una inspeccion de calidad hecha a un lote. |
| `QuarantineRecord` | Representa el registro de un lote que fue enviado a cuarentena. |
| `ShelfAvailability` | Representa un estante con su capacidad y las posiciones que tiene libres. |
| `WasteRecord` | Representa una merma: que lote, cuanta cantidad se perdio, por que y quien la registro. |

### Módulo 1 · Vistas (lo que se dibuja en pantalla)

| Clase | ¿Qué proceso hace? |
|---|---|
| `InventoryConsoleView` | Muestra las pantallas del modulo de Inventarios y Calidad: menus, tablas y mensajes. |
| `LotView` | Muestra en pantalla la informacion de los lotes y los resultados de trazabilidad. |
| `ReceivingView` | Muestra las pantallas del proceso de recibir mercancia: secciones, pasillos, estantes, productos y proveedores. |
| `TextFormat` | Da formato a lo que se muestra: fechas, cantidades y textos recortados al ancho de la tabla. |
| `WasteView` | Muestra en pantalla las mermas registradas y los lotes vencidos pendientes de baja. |

### Módulo 2 · Controladores

| Clase | ¿Qué proceso hace? |
|---|---|
| `SupplierCatalogController` | Maneja el catalogo de productos de un proveedor: ver, agregar o quitar los productos que puede suministrar. |
| `SupplierController` | Maneja el directorio de proveedores: registrar, buscar, editar y activar o desactivar proveedores. |
| `SupplierHistoryController` | Maneja la consulta del historial de entregas y del resumen de compras por proveedor. |
| `SupplierInput` | Lee y revisa lo que la persona escribe en el modulo de proveedores. Si escribe 0 se cancela la operacion. |
| `SupplierModuleController` | Controla el menu del modulo de Proveedores y Compras y manda cada opcion al controlador que corresponde segun el rol. |
| `SupplierPerformanceController` | Maneja la consulta del desempeno de los proveedores segun la calidad de lo que entregan. |

### Módulo 2 · Servicios

| Clase | ¿Qué proceso hace? |
|---|---|
| `SupplierCatalogService` | Maneja las reglas del catalogo de proveedores: no se agregan productos a proveedores inactivos, no se repiten y no se deja un producto sin proveedor activo. |
| `SupplierHistoryService` | Maneja las reglas del historial de compras: revisa que las fechas y los datos buscados existan antes de consultar. |
| `SupplierPerformanceService` | Califica a los proveedores segun su porcentaje de entregas aprobadas: Excelente (90 o mas), Buena (75 o mas), Regular (50 o mas) y Deficiente. |
| `SupplierService` | Maneja las reglas del directorio de proveedores: revisa NIT, correo y telefono, evita NIT repetidos y permite activar o desactivar. |

### Módulo 2 · DAO

| Clase | ¿Qué proceso hace? |
|---|---|
| `SupplierDAO` | Guarda y consulta los proveedores en la base de datos. |
| `SupplierHistoryDAO` | Consulta en la base de datos las entregas de cada proveedor y el resumen de lo que se le ha comprado. |
| `SupplierPerformanceDAO` | Cuenta, por proveedor y por mes, cuantas entregas fueron aprobadas, rechazadas o tuvieron problemas de calidad. |
| `SupplierProductDAO` | Consulta y cambia en la base de datos los productos que suministra cada proveedor. |

### Módulo 2 · Modelos

| Clase | ¿Qué proceso hace? |
|---|---|
| `Supplier` | Representa un proveedor con sus datos de contacto y si esta activo. |
| `SupplierDelivery` | Representa una entrega de mercancia de un proveedor (un lote recibido) junto con su resultado de calidad. |
| `SupplierPerformance` | Representa el resultado de evaluar a un proveedor: entregas aprobadas y rechazadas, porcentaje y calificacion. |
| `SupplierProduct` | Representa la relacion entre un proveedor y un producto que puede suministrar. |
| `SupplierPurchaseSummary` | Representa el resumen de compras de un proveedor: cuantas entregas y cuanto se le ha comprado. |

### Módulo 2 · Vistas

| Clase | ¿Qué proceso hace? |
|---|---|
| `SupplierCatalogView` | Muestra en pantalla el catalogo de productos de los proveedores. |
| `SupplierConsoleView` | Muestra los menus y las fichas de proveedores del modulo de Proveedores y Compras. |
| `SupplierHistoryView` | Muestra en pantalla el historial de entregas y el resumen de compras. |
| `SupplierPerformanceView` | Muestra en pantalla la calificacion y el desempeno de los proveedores. |

### Usuarios e inicio de sesión

| Clase | ¿Qué proceso hace? |
|---|---|
| `AuthController` | Maneja el inicio de sesion: pide correo y clave, permite varios intentos y devuelve el usuario que logro entrar. |
| `LoginView` | Muestra la pantalla de inicio de sesion y lee el correo y la clave. |
| `User` | Representa a una persona que usa el sistema, con su rol (administrador, operario, inspector, vendedor o logistica). |
| `UserConsoleView` | Muestra el menu de usuarios y las listas y fichas de usuarios. |
| `UserController` | Maneja el menu de usuarios: buscar, registrar, cambiar el rol y activar o desactivar usuarios. |
| `UserDAO` | Guarda y consulta los usuarios y los roles en la base de datos y comprueba la clave al iniciar sesion. |
| `UserService` | Maneja las reglas de usuarios: revisa nombre, correo y clave segura, evita correos repetidos y no deja al sistema sin administrador. |


---

## 8. Glosario (palabras técnicas en simple)

| Palabra | Qué significa |
|---|---|
| **DAO** | Clase que se encarga solo de hablar con la base de datos. |
| **Servicio** | Clase donde viven las reglas del negocio. |
| **Controlador** | Clase que recibe lo que pide la persona y reparte el trabajo. |
| **Modelo** | Clase que representa algo real (lote, proveedor, usuario). |
| **Operación completa (transacción)** | Un grupo de cambios que se guarda **todo o nada**. Si falla uno, se deshacen todos (`rollback`). Si todo sale bien se confirma (`commit`). |
| **Reservar una fila (bloqueo)** | Mientras alguien modifica un lote, nadie más puede modificarlo. Evita que dos personas cambien el mismo lote al mismo tiempo (`SELECT ... FOR UPDATE`). |
| **PreparedStatement** | Forma segura de armar consultas SQL; evita que alguien "cuele" código malicioso (inyección SQL). |
| **BCrypt** | Forma de guardar contraseñas: nunca se guarda la clave, solo una huella que no se puede revertir. |
| **Singleton** | Clase que solo tiene **un** objeto en todo el programa (`DatabaseConnection`). |
| **Inyección de dependencias** | Que una clase reciba desde afuera lo que necesita (por constructor), en vez de crearlo ella. Permite probarla con datos simulados. |
| **Mock (Mockito)** | Objeto falso que imita al DAO. Sirve para probar reglas sin usar la base de datos. |
| **Scheduler (programador)** | Pieza que ejecuta una tarea sola a cierta hora (la revisión nocturna). |
| **Log** | Diario del programa; se guarda en `logs/erp.log`. |

---

## 9. Qué mejoré en esta versión (y cómo explicarlo)

1. **Revisión de vencimientos automática** — `DailyExpirationScheduler`. Antes solo corría al entrar o a mano. Ahora también corre sola cada noche. Si falla, no se detiene y deja el error en el log.
2. **Pruebas con Mockito** — 31 pruebas nuevas (69 en total) para los servicios de inventario y de proveedores, sin necesidad de base de datos.
3. **Servicios de proveedores más fáciles de probar** — ahora reciben sus DAO por constructor (inyección de dependencias); el constructor sin parámetros sigue funcionando igual.
4. **Un solo `OperationCancelledException`** — estaba duplicada en dos paquetes; ahora está en `common`.
5. **Diario del programa (log)** — `AppLogger` guarda en `logs/erp.log` los errores de conexión, las cuarentenas, inspecciones, mermas, recepciones y la revisión diaria.
6. **Regla del catálogo corregida** — antes un producto podía quedar sin proveedor activo; ahora se cuentan solo los activos.
7. **Comentarios** — sin tildes, cortos y con un encabezado `PROCESO:` en cada clase.
8. **Documentación** — esta guía y el `LEEME_ANTES_DE_EJECUTAR.txt`.

---

## 10. Preguntas que te puede hacer el profe (con respuesta corta)

**1. ¿Por qué separaron en vista, controlador, servicio y DAO?**
Para que cada clase haga una sola cosa. Si cambia una regla, se toca el servicio; si cambia la pantalla, la vista; si cambia la base de datos, el DAO.

**2. ¿Cómo se genera el número de lote?**
`LOT-` + el año + 8 caracteres al azar (`LotDAO.generateLotNumber`). Es único, pero no consecutivo.

**3. ¿Cómo sabe el sistema que un lote está próximo a vencer?**
`Lot.daysUntilExpiration` cuenta los días entre hoy y la fecha de vencimiento. De 0 a 7 días es "Próximo a vencer"; menos de 0 es "Vencido".

**4. ¿Qué es una transacción y dónde la usan?**
Es guardar varios cambios como uno solo: o se guardan todos o ninguno. La usamos en cuarentena, inspección y mermas, porque tocan varias tablas (lote, cuarentena, inspección, merma). Se hace con `setAutoCommit(false)`, `commit` y `rollback`.

**5. ¿Qué pasa si dos usuarios modifican el mismo lote a la vez?**
Se reserva la fila con `SELECT ... FOR UPDATE` (`LotDAO.findByIdForUpdate`): el segundo espera a que el primero termine. Además, la revisión diaria solo cambia lotes que todavía sigan en Disponible o Próximo a vencer (`updateStatusIfEligible`).

**6. ¿Quién puede aprobar o rechazar un lote en cuarentena?**
Solo un usuario activo con rol Inspector. Se valida en `QualityInspectionService`, no solo en el menú, así que no se puede saltar.

**7. ¿Qué pasa cuando se rechaza un lote?**
Se guarda la inspección con el motivo, lo que quedaba se registra como merma, el lote queda en 0 con estado Rechazado y se cierra el registro de cuarentena. Todo en una sola operación completa.

**8. ¿Por qué agregaron el estado "Rechazado" si el enunciado no lo pide?**
Para no confundir un lote rechazado por calidad con uno vencido, y para que quede bloqueado para siempre para la venta.

**9. ¿Cómo evitan la inyección SQL?**
Con `PreparedStatement`: los datos viajan como parámetros (`?`), nunca pegados al texto de la consulta.

**10. ¿Cómo guardan las contraseñas?**
Con BCrypt. Se guarda una huella; al iniciar sesión se compara con `BCrypt.checkpw`. La clave real no existe en la base de datos.

**11. ¿Por qué un proveedor inactivo no puede entregar mercancía?**
`InventoryService.receiveLot` verifica que el proveedor esté activo y que de verdad venda ese producto.

**12. ¿Cómo se califica a un proveedor?**
Por el porcentaje de entregas aprobadas sobre las inspeccionadas: 90 % o más Excelente, 75 % Buena, 50 % Regular, menos Deficiente.

**13. ¿Para qué sirve Mockito en las pruebas?**
Para simular el DAO y probar solo la regla del servicio, sin base de datos. Así las pruebas son rápidas y no dependen de MySQL.

**14. ¿Qué hace el proceso diario y cómo se ejecuta?**
Revisa todos los lotes y actualiza su estado. Corre al iniciar sesión, por la opción 8 del menú y automáticamente cada noche a las 12:05 con `DailyExpirationScheduler` (usa un hilo de fondo que no bloquea el menú).

**15. ¿Qué falta por hacer?**
Los módulos 3 (Ventas y Facturación) y 4 (Logística). Las tablas ya existen en la base de datos, pero el programa aún no las usa para vender.

**16. ¿Por qué el script SQL trae `DROP DATABASE`?**
Para poder reinstalar desde cero sin errores. Por eso trae una advertencia: borra los datos existentes.

**17. ¿Qué valida el sistema al registrar un proveedor?**
Nombre obligatorio, NIT de 5 a 20 caracteres sin repetirse, correo y teléfono con formato válido.

**18. ¿Por qué no se borran los proveedores?**
Porque tienen historial de entregas. Se desactivan para conservar la trazabilidad.

---

## 11. Límites que debes conocer (sé honesto si te preguntan)

- Es una aplicación de **consola**, no tiene interfaz gráfica ni web.
- Se abre una conexión nueva a la base de datos en cada operación (no hay pool de conexiones). Para este tamaño funciona bien.
- Algunos archivos son grandes (`LotDAO`, `SupplierModuleController`); podrían dividirse más.
- Hay mezcla de español e inglés en los nombres del código (las clases están en inglés y los datos en español).
- Las pruebas que dicen "DAO" necesitan MySQL con los datos cargados; si no hay base de datos, se **omiten** en vez de fallar.
- El historial de compras se construye a partir de los lotes recibidos; no existen órdenes de compra con montos.
