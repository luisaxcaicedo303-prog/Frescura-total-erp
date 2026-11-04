-- =====================================================================================
-- IMPORTANTE ANTES DE EJECUTAR:
-- Este script elimina y vuelve a crear la base de datos erp_frescura_total.
-- Haga una copia de seguridad si ya tiene información que desea conservar.
-- Ejecútelo únicamente para una instalación nueva o cuando pueda borrar los datos.

-- ERP FRESCURA TOTAL - database.sql
-- Archivo unificado: PARTE 1 = DDL (estructura)  |  PARTE 2 = DML (datos de prueba)
--
-- Uso:  mysql -u root -p --default-character-set=utf8mb4 < docs/database.sql
--       (o abrir el archivo en MySQL Workbench y ejecutarlo completo)
--
-- Reglas del archivo:
--   * El DDL del profesor se conserva SIN cambios (sección 1.1).
--   * Todo lo que agregó el estudiante está aparte y marcado como ADICION (sección 1.2).
--   * La parte DML solo contiene INSERT y es coherente con la fecha de referencia 2026-10-30.
-- =====================================================================================

-- #####################################################################################
-- PARTE 1 - DDL
-- #####################################################################################

-- -------------------------------------------------------------------------------------
-- 1.1  DDL ORIGINAL DEL PROFESOR (sin modificaciones)
-- -------------------------------------------------------------------------------------

-- *** Script Proyecto ERP Frescura Total **

-- Script de Creación de Base de Datos: erp_frescura_total
-- El estudiante puede agregar elementos a la base de datos si considera que hace falta la modelo actual


DROP DATABASE IF EXISTS erp_frescura_total;
CREATE DATABASE erp_frescura_total CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE erp_frescura_total;

-- TABLAS DE CATÁLOGO (LOOKUP TABLES)

CREATE TABLE estados_lote (
    id_estado INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion TEXT
) ENGINE=InnoDB;

CREATE TABLE tipos_cliente (
    id_tipo INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion TEXT
) ENGINE=InnoDB;

CREATE TABLE estados_venta (
    id_estado INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion TEXT
) ENGINE=InnoDB;

-- INFORMACIÓN DE LA EMPRESA

CREATE TABLE informacion_empresa (
    id_empresa INT AUTO_INCREMENT PRIMARY KEY,
    nombre_empresa VARCHAR(255) NOT NULL,
    nit VARCHAR(20) NOT NULL UNIQUE,
    direccion TEXT NOT NULL,
    ciudad VARCHAR(100),
    telefono VARCHAR(20),
    email VARCHAR(100)
) ENGINE=InnoDB;

-- MÓDULO: PROVEEDORES

CREATE TABLE proveedores (
    id_proveedor INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    nit VARCHAR(20) NOT NULL UNIQUE,
    persona_contacto VARCHAR(100),
    email VARCHAR(100) NOT NULL,
    telefono VARCHAR(20),
    direccion TEXT,
    activo BOOLEAN DEFAULT TRUE,
    fecha_registro DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- MÓDULO: PRODUCTOS

CREATE TABLE categorias_producto (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT
) ENGINE=InnoDB;

CREATE TABLE productos (
    id_producto INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    descripcion TEXT,
    id_categoria INT NOT NULL,
    unidad_medida VARCHAR(20) NOT NULL COMMENT 'Ej: kg, litro, unidad',
    precio_base DECIMAL(10, 2),
    FOREIGN KEY (id_categoria) REFERENCES categorias_producto(id_categoria)
) ENGINE=InnoDB;

CREATE TABLE productos_proveedor (
    id_proveedor INT NOT NULL,
    id_producto INT NOT NULL,
    PRIMARY KEY (id_proveedor, id_producto),
    FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor) ON DELETE CASCADE,
    FOREIGN KEY (id_producto) REFERENCES productos(id_producto) ON DELETE CASCADE
) ENGINE=InnoDB;

-- MÓDULO: INVENTARIO Y CALIDAD

CREATE TABLE lotes_inventario (
    id_lote INT AUTO_INCREMENT PRIMARY KEY,
    numero_lote VARCHAR(50) NOT NULL UNIQUE,
    id_producto INT NOT NULL,
    id_proveedor INT NOT NULL,
    fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_vencimiento DATE NOT NULL,
    cantidad_inicial DECIMAL(10, 2) NOT NULL,
    cantidad DECIMAL(10, 2) NOT NULL,
    precio_compra DECIMAL(10, 2) NOT NULL,
    precio_venta DECIMAL(10, 2) NOT NULL,
    pasillo VARCHAR(50),
    estante VARCHAR(50),
    id_estado INT NOT NULL,
    FOREIGN KEY (id_producto) REFERENCES productos(id_producto),
    FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor),
    FOREIGN KEY (id_estado) REFERENCES estados_lote(id_estado),
    INDEX idx_fecha_vencimiento (fecha_vencimiento),
    INDEX idx_estado (id_estado),
    INDEX idx_producto (id_producto)
) ENGINE=InnoDB;

CREATE TABLE registro_cuarentena (
    id_registro INT AUTO_INCREMENT PRIMARY KEY,
    id_lote INT NOT NULL,
    motivo TEXT NOT NULL,
    usuario VARCHAR(100) NOT NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resuelta BOOLEAN DEFAULT FALSE,
    fecha_resolucion DATETIME NULL,
    notas_resolucion TEXT,
    FOREIGN KEY (id_lote) REFERENCES lotes_inventario(id_lote),
    INDEX idx_resuelta (resuelta)
) ENGINE=InnoDB;

CREATE TABLE inspecciones_calidad (
    id_inspeccion INT AUTO_INCREMENT PRIMARY KEY,
    id_lote INT NOT NULL,
    fecha_inspeccion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resultado ENUM('Aprobado', 'Rechazado') NOT NULL,
    nombre_inspector VARCHAR(100) NOT NULL,
    motivo_rechazo TEXT COMMENT 'Motivo detallado si el resultado es Rechazado',
    notas TEXT,
    FOREIGN KEY (id_lote) REFERENCES lotes_inventario(id_lote),
    INDEX idx_resultado (resultado)
) ENGINE=InnoDB;

CREATE TABLE registro_mermas (
    id_registro INT AUTO_INCREMENT PRIMARY KEY,
    id_lote INT NOT NULL,
    id_inspeccion INT COMMENT 'Inspección que generó esta merma (si aplica)',
    cantidad_perdida DECIMAL(10, 2) NOT NULL,
    motivo TEXT NOT NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_registro VARCHAR(100),
    FOREIGN KEY (id_lote) REFERENCES lotes_inventario(id_lote),
    FOREIGN KEY (id_inspeccion) REFERENCES inspecciones_calidad(id_inspeccion) ON DELETE SET NULL,
    INDEX idx_fecha (fecha_registro)
) ENGINE=InnoDB;

-- MÓDULO: PROMOCIONES

CREATE TABLE promociones (
    id_promocion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    descripcion TEXT,
    tasa_descuento DECIMAL(5, 2) NOT NULL COMMENT 'Ej: 0.50 para 50%',
    aplica_estado_lote INT,
    aplica_categoria_producto INT,
    activa BOOLEAN DEFAULT TRUE,
    fecha_inicio DATE,
    fecha_fin DATE,
    FOREIGN KEY (aplica_estado_lote) REFERENCES estados_lote(id_estado),
    FOREIGN KEY (aplica_categoria_producto) REFERENCES categorias_producto(id_categoria),
    INDEX idx_activa (activa)
) ENGINE=InnoDB;

-- MÓDULO: CLIENTES Y VENTAS

CREATE TABLE clientes (
    id_cliente INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    documento VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(100),
    telefono VARCHAR(20),
    direccion TEXT,
    id_tipo INT NOT NULL,
    fecha_registro DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_tipo) REFERENCES tipos_cliente(id_tipo)
) ENGINE=InnoDB;

CREATE TABLE ventas (
    id_venta INT AUTO_INCREMENT PRIMARY KEY,
    numero_venta VARCHAR(50) NOT NULL UNIQUE,
    id_cliente INT NOT NULL,
    fecha_venta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(12, 2) NOT NULL,
    total_descuento DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_impuesto DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    monto_total DECIMAL(12, 2) NOT NULL,
    id_estado INT NOT NULL,
    usuario_registro VARCHAR(100) COMMENT 'Usuario que registró la venta',
    FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente),
    FOREIGN KEY (id_estado) REFERENCES estados_venta(id_estado),
    INDEX idx_estado (id_estado),
    INDEX idx_fecha (fecha_venta)
) ENGINE=InnoDB;

CREATE TABLE detalles_venta (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_venta INT NOT NULL,
    id_lote INT NOT NULL,
    cantidad_vendida DECIMAL(10, 2) NOT NULL,
    precio_unitario DECIMAL(10, 2) NOT NULL,
    descuento_aplicado DECIMAL(5, 2) DEFAULT 0.00,
    monto_descuento DECIMAL(10, 2) DEFAULT 0.00,
    tasa_impuesto DECIMAL(5, 2) DEFAULT 0.00,
    monto_impuesto DECIMAL(10, 2) DEFAULT 0.00,
    subtotal DECIMAL(10, 2) NOT NULL,
    total_linea DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (id_venta) REFERENCES ventas(id_venta) ON DELETE CASCADE,
    FOREIGN KEY (id_lote) REFERENCES lotes_inventario(id_lote)
) ENGINE=InnoDB;

CREATE TABLE facturas (
    id_factura INT AUTO_INCREMENT PRIMARY KEY,
    id_venta INT NOT NULL,
    numero_factura VARCHAR(50) NOT NULL UNIQUE,
    cufe VARCHAR(255) NOT NULL UNIQUE COMMENT 'Código simulado para factura electrónica',
    enlace_qr VARCHAR(255) COMMENT 'URL o datos para generar código QR',
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(12, 2) NOT NULL,
    total_descuento DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    monto_impuesto DECIMAL(12, 2) NOT NULL,
    monto_total DECIMAL(12, 2) NOT NULL,
    FOREIGN KEY (id_venta) REFERENCES ventas(id_venta),
    INDEX idx_numero (numero_factura)
) ENGINE=InnoDB;

-- MÓDULO: LOGÍSTICA Y ENTREGAS

CREATE TABLE conductores (
    id_conductor INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    numero_licencia VARCHAR(50) NOT NULL UNIQUE,
    telefono VARCHAR(20),
    email VARCHAR(100),
    activo BOOLEAN DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE vehiculos (
    id_vehiculo INT AUTO_INCREMENT PRIMARY KEY,
    placa VARCHAR(20) NOT NULL UNIQUE,
    modelo VARCHAR(100),
    capacidad DECIMAL(10, 2) COMMENT 'Capacidad en kg o unidades',
    estado ENUM('Activo', 'Inactivo', 'Mantenimiento') DEFAULT 'Activo'
) ENGINE=InnoDB;

CREATE TABLE rutas_entrega (
    id_ruta INT AUTO_INCREMENT PRIMARY KEY,
    nombre_ruta VARCHAR(255) NOT NULL,
    fecha_creacion DATETIME DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion VARCHAR(100) COMMENT 'Usuario logístico que creó la ruta',
    hora_salida_estimada DATETIME,
    hora_llegada_estimada DATETIME,
    hora_salida_real DATETIME,
    hora_llegada_real DATETIME,
    estado ENUM('Planificada', 'En Transito', 'Completada', 'Cancelada') DEFAULT 'Planificada',
    INDEX idx_estado (estado),
    INDEX idx_fecha_creacion (fecha_creacion)
) ENGINE=InnoDB;

CREATE TABLE asignaciones_entrega (
    id_asignacion INT AUTO_INCREMENT PRIMARY KEY,
    id_ruta INT NOT NULL,
    id_vehiculo INT NOT NULL,
    id_conductor INT NOT NULL,
    fecha_asignacion DATETIME DEFAULT CURRENT_TIMESTAMP,
    usuario_asignacion VARCHAR(100) COMMENT 'Usuario que realizó la asignación',
    notas TEXT,
    FOREIGN KEY (id_ruta) REFERENCES rutas_entrega(id_ruta),
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo),
    FOREIGN KEY (id_conductor) REFERENCES conductores(id_conductor),
    INDEX idx_ruta (id_ruta)
) ENGINE=InnoDB;

CREATE TABLE ventas_ruta (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_ruta INT NOT NULL,
    id_venta INT NOT NULL,
    orden_entrega INT COMMENT 'Orden de entrega en la ruta',
    direccion_destino TEXT NOT NULL,
    fecha_entrega DATETIME,
    recibido_por VARCHAR(255),
    observaciones TEXT,
    FOREIGN KEY (id_ruta) REFERENCES rutas_entrega(id_ruta),
    FOREIGN KEY (id_venta) REFERENCES ventas(id_venta),
    UNIQUE KEY (id_ruta, id_venta),
    INDEX idx_ruta (id_ruta),
    INDEX idx_venta (id_venta)
) ENGINE=InnoDB;


-- -------------------------------------------------------------------------------------
-- 1.2  ADICIONES DEL ESTUDIANTE
--      El enunciado permite agregar elementos al modelo. Se agregan usuarios y roles
--      porque el módulo de calidad exige que solo un usuario con rol Inspector pueda
--      resolver una cuarentena, y la inspección debe guardar qué usuario la hizo.
--      También se agrega la ubicación física en bodega (secciones, pasillos y estantes).
--      Para el modulo de ventas se agrega la tasa de IVA de cada categoria de producto y
--      el tipo de documento de cada cliente (lo exige la representacion de la factura).
-- -------------------------------------------------------------------------------------

-- ADICION: roles del sistema
CREATE TABLE roles (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre_rol VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(150)
) ENGINE=InnoDB;

-- ADICION: usuarios del sistema (la contraseña se guarda como hash BCrypt, nunca en texto plano)
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(100) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    id_rol INT NOT NULL,
    estado BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
) ENGINE=InnoDB;

-- ADICION: usuario responsable de cada inspección de calidad
ALTER TABLE inspecciones_calidad
    ADD COLUMN id_usuario INT NULL COMMENT 'Usuario con rol Inspector que realizó la inspección',
    ADD CONSTRAINT fk_inspeccion_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario);

-- ADICION: ubicación física de los lotes en la bodega.
-- Jerarquía: sección (una por categoría de producto) -> pasillo -> estante.
-- Cada estante tiene una capacidad en posiciones y cada lote ocupa posiciones de un estante.
CREATE TABLE secciones_bodega (
    id_seccion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    activa TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE pasillos_bodega (
    id_pasillo INT AUTO_INCREMENT PRIMARY KEY,
    id_seccion INT NOT NULL,
    codigo VARCHAR(30) NOT NULL,
    nombre VARCHAR(100),
    activo TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uk_pasillo_seccion_codigo (id_seccion, codigo),
    CONSTRAINT fk_pasillo_seccion FOREIGN KEY (id_seccion)
        REFERENCES secciones_bodega (id_seccion) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE estantes_bodega (
    id_estante INT AUTO_INCREMENT PRIMARY KEY,
    id_pasillo INT NOT NULL,
    codigo VARCHAR(30) NOT NULL,
    nombre VARCHAR(100),
    capacidad_posiciones INT NOT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uk_estante_pasillo_codigo (id_pasillo, codigo),
    CONSTRAINT fk_estante_pasillo FOREIGN KEY (id_pasillo)
        REFERENCES pasillos_bodega (id_pasillo)
) ENGINE=InnoDB;

-- ADICION: cada lote queda asociado a un estante (las columnas pasillo y estante del profesor se conservan como texto).
-- La tabla lotes_inventario está vacía en este punto, por eso las columnas pueden ser NOT NULL.
ALTER TABLE lotes_inventario
    ADD COLUMN id_estante INT NOT NULL COMMENT 'Estante donde está ubicado el lote',
    ADD COLUMN posiciones_ocupadas INT NOT NULL COMMENT 'Posiciones del estante que ocupa el lote';

CREATE INDEX idx_lotes_id_estante ON lotes_inventario (id_estante);

ALTER TABLE lotes_inventario
    ADD CONSTRAINT fk_lote_estante FOREIGN KEY (id_estante)
        REFERENCES estantes_bodega (id_estante) ON DELETE RESTRICT ON UPDATE CASCADE;

-- ADICION: tasa de IVA por categoria de producto (0.19 = 19 %).
-- La factura calcula el impuesto de cada linea con la tasa de la categoria del producto.
-- El valor por defecto 0.00 permite que el modulo de inventario siga creando categorias sin indicar la tasa.
ALTER TABLE categorias_producto
    ADD COLUMN tasa_iva DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT 'Tasa de IVA de la categoria. Ej: 0.19 para 19%',
    ADD CONSTRAINT chk_categoria_tasa_iva CHECK (tasa_iva >= 0 AND tasa_iva < 1);

-- ADICION: tipo de documento del cliente (CC, CE, NIT, PP, TI).
-- La tabla clientes esta vacia en este punto, por eso la columna puede ser NOT NULL sin valor por defecto.
ALTER TABLE clientes
    ADD COLUMN tipo_documento VARCHAR(5) NOT NULL COMMENT 'CC, CE, NIT, PP o TI' AFTER nombre,
    ADD CONSTRAINT chk_cliente_tipo_documento CHECK (tipo_documento IN ('CC', 'CE', 'NIT', 'PP', 'TI'));


-- #####################################################################################
-- PARTE 2 - DML (datos de prueba)
-- Fecha de referencia de los datos: 2026-10-30
-- Después de cargar el script, ejecuta el proceso diario de vencimientos
-- (LotExpirationService.updateStatuses) para recalcular estados si la fecha actual es otra.
-- #####################################################################################

SET NAMES utf8mb4;

-- Catálogos del profesor (con el estado 'Rechazado' agregado como ADICION; ids explícitos para coincidir con LotStatus)
INSERT INTO estados_lote (id_estado, nombre, descripcion) VALUES
(1, 'Disponible', 'Lote disponible para venta'),
(2, 'Proximo a Vencer', 'Lote próximo a vencer (7 días o menos)'),
(3, 'Vencido', 'Lote vencido, no apto para venta'),
(4, 'En Cuarentena', 'Lote en cuarentena pendiente de inspección'),
(5, 'Rechazado', 'ADICION: lote rechazado por calidad, bloqueado para la venta');
INSERT INTO tipos_cliente (id_tipo, nombre, descripcion) VALUES
(1, 'Mayorista', 'Cliente que compra en grandes cantidades'),
(2, 'Minorista', 'Cliente que compra en pequeñas cantidades');
INSERT INTO estados_venta (id_estado, nombre, descripcion) VALUES
(1, 'Registrada', 'Venta registrada, pendiente de preparación'),
(2, 'En Preparacion', 'Pedido en preparación para despacho'),
(3, 'En Transito', 'Pedido en tránsito hacia el cliente'),
(4, 'Entregada', 'Pedido entregado al cliente'),
(5, 'Cancelada', 'Venta cancelada');
INSERT INTO informacion_empresa (nombre_empresa, nit, direccion, ciudad, telefono, email) VALUES
('Frescura Total S.A.S.', '900123456-7', 'Calle 123 #45-67', 'Bogotá', '(601) 234-5678', 'contacto@frescuratotal.com');
INSERT INTO categorias_producto (id_categoria, nombre, descripcion, tasa_iva) VALUES
(1, 'Frutas', 'Frutas frescas', 0.00),
(2, 'Verduras', 'Verduras y hortalizas', 0.00),
(3, 'Lacteos', 'Productos lácteos', 0.05),
(4, 'Carnes', 'Carnes y derivados', 0.05),
(5, 'Granos', 'Granos y cereales', 0.00),
(6, 'Bebidas', 'Bebidas y líquidos', 0.19),
(7, 'Enlatados', 'Productos enlatados', 0.19),
(8, 'Panaderia', 'Productos de panadería', 0.05);

-- ADICION: roles y usuarios (contraseña de prueba de todos: Frescura2026*  -> guardada como hash BCrypt $2a$ costo 12, con salt distinto por usuario)
INSERT INTO roles (id_rol, nombre_rol, descripcion) VALUES
(1, 'Administrador', 'Administra el sistema'),
(2, 'Inspector', 'Realiza inspecciones de calidad'),
(3, 'Operario', 'Recibe mercancía y opera la bodega'),
(4, 'Vendedor', 'Gestiona clientes y ventas'),
(5, 'Logistica', 'Gestiona entregas y despachos');
INSERT INTO usuarios (id_usuario, nombre, correo, contrasena, id_rol) VALUES
(1, 'Ana María Rodríguez', 'ana@frescura.com', '$2a$12$qHUl0MKRZ6q8b3pREPO8Led2lnYMDNzZdf0vYc3F4o9V9kZL9TTdS', 1),
(2, 'Carlos Andrés Pérez', 'carlos@frescura.com', '$2a$12$1j6Tf5WgZsSQCY3R4si53egd.7ca9zfNinXXze9yeRjwy5VoRmD7u', 2),
(3, 'Laura Camila Gómez', 'laura@frescura.com', '$2a$12$peHdFM46d888E0jDB5YdceOQWiPtUTpDow52EhCvy9t0kzBmmpuZ.', 2),
(4, 'Pedro Luis Ramírez', 'pedro@frescura.com', '$2a$12$dLmqs39187PMvZf4T87ehe8AHes2zGbBZOjTSkhqF.hWELI.On3N2', 3),
(5, 'Marta Cecilia Ortiz', 'marta@frescura.com', '$2a$12$oTIiqYy/v8zdT6D.Jr/00e48qugWas37ONnarG95ivRX2MDPMclA6', 3),
(6, 'Juan David Martínez', 'juan@frescura.com', '$2a$12$21SYZjJpIM0GWR2Ls/qwFejio23Xfc9Ssfry0N3vAyCzElk3s6.e.', 4),
(7, 'Sofía Ramírez Torres', 'sofia@frescura.com', '$2a$12$QxLChg.89.qhh/P0Cm5hie/PQFVj50fOffCRsDhGuGr08FZ0uphaK', 4),
(8, 'Andrés Felipe Castro', 'andres@frescura.com', '$2a$12$ekmUzjf5V1W6kljuIHurSe.kHWGBNXVutbzNwPr5LJ8uUnrAPwSDi', 5);

-- 50 proveedores. El proveedor 33 lleva la firma SYN-FT-900427-AG porque estos datos fueron generados con una herramienta de IA (punto 4 del enunciado).
INSERT INTO proveedores (nombre, nit, persona_contacto, email, telefono, direccion, activo, fecha_registro) VALUES
('Fruver Antioquia Ltda.', '900201327-0', 'Camila López Sánchez', 'ventas@fruverantioquia1.com.co', '3011007319', 'Carrera 6 #11-8, Tunja', TRUE, '2025-02-02 09:00:00'),
('Frutas Huila S.A.', '900202654-9', 'Mauricio Sánchez Castro', 'ventas@frutashuila2.com.co', '3021014638', 'Carrera 7 #12-15, Bogotá', TRUE, '2025-03-03 09:00:00'),
('Fruver Cauca y Cía. S.A.S.', '900203981-7', 'Patricia Díaz Medina', 'ventas@fruvercauca3.com.co', '3031021957', 'Carrera 8 #13-22, Medellín', TRUE, '2025-04-04 09:00:00'),
('Frutas Quindío S.A.S.', '900205308-9', 'Edwin Moreno Navarro', 'ventas@frutasquindio4.com.co', '3041029276', 'Carrera 9 #14-29, Cali', TRUE, '2025-05-05 09:00:00'),
('Fruver Magdalena Ltda.', '900206635-7', 'Diana Herrera Gómez', 'ventas@fruvermagdalena5.com.co', '3001036595', 'Carrera 10 #15-36, Bucaramanga', TRUE, '2025-06-06 09:00:00'),
('Frutas Sucre S.A.', '900207962-5', 'Sergio Ruiz Sánchez', 'ventas@frutassucre6.com.co', '3011043914', 'Carrera 11 #16-43, Neiva', TRUE, '2025-07-07 09:00:00'),
('Fruver Boyacá y Cía. S.A.S.', '900209289-5', 'Marcela Navarro Castro', 'ventas@fruverboyaca7.com.co', '3021051233', 'Carrera 12 #17-50, Pasto', TRUE, '2025-08-08 09:00:00'),
('Frutas Valle S.A.S.', '900210616-2', 'Hernán Salazar Medina', 'ventas@frutasvalle8.com.co', '3031058552', 'Carrera 13 #18-57, Villavicencio', TRUE, '2025-09-09 09:00:00'),
('Fruver Nariño Ltda.', '900211943-0', 'María Martínez Navarro', 'ventas@fruvernarino9.com.co', '3041065871', 'Carrera 14 #19-64, Popayán', TRUE, '2025-10-10 09:00:00'),
('Frutas Caldas S.A.', '900213270-1', 'Ricardo Pérez Gómez', 'ventas@frutascaldas10.com.co', '3001073190', 'Carrera 15 #20-71, Ibagué', TRUE, '2025-11-11 09:00:00'),
('Agrícola Cesar y Cía. S.A.S.', '900214597-9', 'Claudia Torres Sánchez', 'ventas@agricolacesar11.com.co', '3011080509', 'Carrera 16 #21-78, Tunja', TRUE, '2025-12-12 09:00:00'),
('Hortalizas Casanare S.A.S.', '900215924-9', 'Fabián Castro Castro', 'ventas@hortalizascasanare12.com.co', '3021087828', 'Carrera 17 #22-85, Bogotá', FALSE, '2025-01-13 09:00:00'),
('Agrícola Bolívar Ltda.', '900217251-1', 'Luisa Rojas Medina', 'ventas@agricolabolivar13.com.co', '3031095147', 'Carrera 18 #23-2, Medellín', TRUE, '2025-02-14 09:00:00'),
('Hortalizas Cundinamarca S.A.', '900218578-7', 'Héctor Jiménez Navarro', 'ventas@hortalizascundinamarca14.com.co', '3041102466', 'Carrera 19 #24-9, Cali', TRUE, '2025-03-15 09:00:00'),
('Agrícola Santander y Cía. S.A.S.', '900219905-7', 'Adriana Mejía Gómez', 'ventas@agricolasantander15.com.co', '3001109785', 'Carrera 20 #25-16, Bucaramanga', TRUE, '2025-04-16 09:00:00'),
('Hortalizas Meta S.A.S.', '900221232-5', 'Gustavo Quintero Sánchez', 'ventas@hortalizasmeta16.com.co', '3011117104', 'Carrera 21 #26-23, Neiva', TRUE, '2025-05-17 09:00:00'),
('Agrícola Risaralda Ltda.', '900222559-2', 'Carolina Gómez Castro', 'ventas@agricolarisaralda17.com.co', '3021124423', 'Carrera 22 #27-30, Pasto', TRUE, '2025-06-18 09:00:00'),
('Hortalizas Córdoba S.A.', '900223886-0', 'Felipe García Medina', 'ventas@hortalizascordoba18.com.co', '3031131742', 'Carrera 23 #28-37, Villavicencio', TRUE, '2025-07-19 09:00:00'),
('Agrícola Norte de Santander y Cía. S.A.S.', '900225213-3', 'Liliana Ramírez Navarro', 'ventas@agricolanortedesantander19.com.co', '3041139061', 'Carrera 24 #29-44, Popayán', TRUE, '2025-08-20 09:00:00'),
('Hortalizas Tolima S.A.S.', '900226540-1', 'Iván Vargas Gómez', 'ventas@hortalizastolima20.com.co', '3001146380', 'Carrera 25 #30-51, Ibagué', TRUE, '2025-09-21 09:00:00'),
('Cooperativa Láctea Antioquia Ltda.', '900227867-9', 'Viviana Ortiz Sánchez', 'ventas@cooperativalacteaantioquia21.com.co', '3011153699', 'Carrera 26 #31-58, Tunja', TRUE, '2025-10-22 09:00:00'),
('Lácteos Huila S.A.', '900229194-1', 'Jorge Medina Castro', 'ventas@lacteoshuila22.com.co', '3021161018', 'Carrera 27 #32-65, Bogotá', TRUE, '2025-11-23 09:00:00'),
('Cooperativa Láctea Cauca y Cía. S.A.S.', '900230521-7', 'Natalia Cárdenas Medina', 'ventas@cooperativalacteacauca23.com.co', '3031168337', 'Carrera 28 #33-72, Medellín', TRUE, '2025-12-24 09:00:00'),
('Lácteos Quindío S.A.S.', '900231848-4', 'Óscar Pardo Navarro', 'ventas@lacteosquindio24.com.co', '3041175656', 'Carrera 29 #34-79, Cali', TRUE, '2025-01-25 09:00:00'),
('Cooperativa Láctea Magdalena Ltda.', '900233175-5', 'Sandra Rodríguez Gómez', 'ventas@cooperativalacteamagdalena25.com.co', '3001182975', 'Carrera 30 #35-86, Bucaramanga', TRUE, '2025-02-26 09:00:00'),
('Cárnicos Sucre S.A.', '900234502-5', 'Andrés López Sánchez', 'ventas@carnicossucre26.com.co', '3011190294', 'Carrera 31 #36-3, Neiva', TRUE, '2025-03-27 09:00:00'),
('Frigorífico Boyacá y Cía. S.A.S.', '900235829-2', 'Paola Sánchez Castro', 'ventas@frigorificoboyaca27.com.co', '3021197613', 'Carrera 32 #37-10, Pasto', FALSE, '2025-04-01 09:00:00'),
('Cárnicos Valle S.A.S.', '900237156-3', 'Julián Díaz Medina', 'ventas@carnicosvalle28.com.co', '3031204932', 'Carrera 33 #38-17, Villavicencio', TRUE, '2025-05-02 09:00:00'),
('Frigorífico Nariño Ltda.', '900238483-1', 'Daniela Moreno Navarro', 'ventas@frigorificonarino29.com.co', '3041212251', 'Carrera 34 #39-24, Popayán', TRUE, '2025-06-03 09:00:00'),
('Cárnicos Caldas S.A.', '900239810-1', 'Carlos Herrera Gómez', 'ventas@carnicoscaldas30.com.co', '3001219570', 'Carrera 35 #40-31, Ibagué', TRUE, '2025-07-04 09:00:00'),
('Frigorífico Cesar y Cía. S.A.S.', '900241137-9', 'Camila Ruiz Sánchez', 'ventas@frigorificocesar31.com.co', '3011226889', 'Carrera 36 #41-38, Tunja', TRUE, '2025-08-05 09:00:00'),
('Granos Casanare S.A.S.', '900242464-7', 'Mauricio Navarro Castro', 'ventas@granoscasanare32.com.co', '3021234208', 'Carrera 37 #42-45, Bogotá', TRUE, '2025-09-06 09:00:00'),
('Molinos Bolívar Ltda.', 'SYN-FT-900427-AG', 'Patricia Salazar Medina', 'ventas@molinosbolivar33.com.co', '3031241527', 'Carrera 38 #43-52, Medellín', TRUE, '2025-10-07 09:00:00'),
('Granos Cundinamarca S.A.', '900245118-7', 'Edwin Martínez Navarro', 'ventas@granoscundinamarca34.com.co', '3041248846', 'Carrera 39 #44-59, Cali', TRUE, '2025-11-08 09:00:00'),
('Molinos Santander y Cía. S.A.S.', '900246445-5', 'Diana Pérez Gómez', 'ventas@molinossantander35.com.co', '3001256165', 'Carrera 40 #45-66, Bucaramanga', TRUE, '2025-12-09 09:00:00'),
('Granos Meta S.A.S.', '900247772-3', 'Sergio Torres Sánchez', 'ventas@granosmeta36.com.co', '3011263484', 'Carrera 41 #46-73, Neiva', TRUE, '2025-01-10 09:00:00'),
('Molinos Risaralda Ltda.', '900249099-3', 'Marcela Castro Castro', 'ventas@molinosrisaralda37.com.co', '3021270803', 'Carrera 42 #47-80, Pasto', TRUE, '2025-02-11 09:00:00'),
('Bebidas Córdoba S.A.', '900250426-0', 'Hernán Rojas Medina', 'ventas@bebidascordoba38.com.co', '3031278122', 'Carrera 43 #48-87, Villavicencio', TRUE, '2025-03-12 09:00:00'),
('Embotelladora Norte de Santander y Cía. S.A.S.', '900251753-9', 'María Jiménez Navarro', 'ventas@embotelladoranortedesantander39.com.co', '3041285441', 'Carrera 44 #49-4, Popayán', TRUE, '2025-04-13 09:00:00'),
('Bebidas Tolima S.A.S.', '900253080-1', 'Ricardo Mejía Gómez', 'ventas@bebidastolima40.com.co', '3001292760', 'Carrera 5 #50-11, Ibagué', TRUE, '2025-05-14 09:00:00'),
('Embotelladora Antioquia Ltda.', '900254407-9', 'Claudia Quintero Sánchez', 'ventas@embotelladoraantioquia41.com.co', '3011300079', 'Carrera 6 #51-18, Tunja', TRUE, '2025-06-15 09:00:00'),
('Bebidas Huila S.A.', '900255734-7', 'Fabián Gómez Castro', 'ventas@bebidashuila42.com.co', '3021307398', 'Carrera 7 #52-25, Bogotá', TRUE, '2025-07-16 09:00:00'),
('Alimentos Enlatados Cauca y Cía. S.A.S.', '900257061-8', 'Luisa García Medina', 'ventas@alimentosenlatadoscauca43.com.co', '3031314717', 'Carrera 8 #53-32, Medellín', TRUE, '2025-08-17 09:00:00'),
('Conservas Quindío S.A.S.', '900258388-5', 'Héctor Ramírez Navarro', 'ventas@conservasquindio44.com.co', '3041322036', 'Carrera 9 #54-39, Cali', FALSE, '2025-09-18 09:00:00'),
('Alimentos Enlatados Magdalena Ltda.', '900259715-5', 'Adriana Vargas Gómez', 'ventas@alimentosenlatadosmagdalena45.com.co', '3001329355', 'Carrera 10 #55-46, Bucaramanga', TRUE, '2025-10-19 09:00:00'),
('Conservas Sucre S.A.', '900261042-3', 'Gustavo Ortiz Sánchez', 'ventas@conservassucre46.com.co', '3011336674', 'Carrera 11 #56-53, Neiva', TRUE, '2025-11-20 09:00:00'),
('Alimentos Enlatados Boyacá y Cía. S.A.S.', '900262369-0', 'Carolina Medina Castro', 'ventas@alimentosenlatadosboyaca47.com.co', '3021343993', 'Carrera 12 #57-60, Pasto', TRUE, '2025-12-21 09:00:00'),
('Panificadora Valle S.A.S.', '900263696-9', 'Felipe Cárdenas Medina', 'ventas@panificadoravalle48.com.co', '3031351312', 'Carrera 13 #58-67, Villavicencio', TRUE, '2025-01-22 09:00:00'),
('Panadería Industrial Nariño Ltda.', '900265023-1', 'Liliana Pardo Navarro', 'ventas@panaderiaindustrialnarino49.com.co', '3041358631', 'Carrera 14 #59-74, Popayán', TRUE, '2025-02-23 09:00:00'),
('Panificadora Caldas S.A.', '900266350-1', 'Iván Rodríguez Gómez', 'ventas@panificadoracaldas50.com.co', '3001365950', 'Carrera 15 #60-81, Ibagué', TRUE, '2025-03-24 09:00:00');

-- 50 productos (cada uno en su categoría correcta; los ids de categoría van en bloques: 1-10 Frutas, 11-20 Verduras, 21-25 Lácteos, 26-31 Carnes, 32-37 Granos, 38-42 Bebidas, 43-47 Enlatados, 48-50 Panadería)
INSERT INTO productos (nombre, descripcion, id_categoria, unidad_medida, precio_base) VALUES
('Manzana roja', 'Manzana roja nacional, calibre mediano, caja de 18 kg', 1, 'kg', 4200.00),
('Banano', 'Banano criollo en racimos, caja de 20 kg', 1, 'kg', 2800.00),
('Naranja', 'Naranja Valencia para jugo y mesa, malla de 10 kg', 1, 'kg', 2500.00),
('Pera', 'Pera importada de primera calidad, caja de 12 kg', 1, 'kg', 4800.00),
('Mango', 'Mango Tommy maduro de consumo, caja de 10 kg', 1, 'kg', 5200.00),
('Papaya', 'Papaya Maradol madura, vendida por kilo', 1, 'kg', 3600.00),
('Piña', 'Piña Oro Miel de primera, vendida por kilo', 1, 'kg', 3900.00),
('Uva', 'Uva roja sin semilla, caja de 8 kg', 1, 'kg', 9800.00),
('Fresa', 'Fresa fresca en canastilla, vendida por kilo', 1, 'kg', 8500.00),
('Aguacate', 'Aguacate Hass, caja de 10 kg', 1, 'kg', 7800.00),
('Tomate', 'Tomate chonto maduro, canasta de 20 kg', 2, 'kg', 3400.00),
('Cebolla cabezona', 'Cebolla cabezona blanca, bulto de 25 kg', 2, 'kg', 2900.00),
('Zanahoria', 'Zanahoria lavada, bulto de 25 kg', 2, 'kg', 2200.00),
('Papa', 'Papa pastusa lavada, bulto de 50 kg', 2, 'kg', 2600.00),
('Lechuga', 'Lechuga crespa fresca, canasta de 12 kg', 2, 'kg', 4500.00),
('Pepino', 'Pepino cohombro, canasta de 15 kg', 2, 'kg', 2700.00),
('Brócoli', 'Brócoli fresco en cabezas, caja de 8 kg', 2, 'kg', 6200.00),
('Pimentón', 'Pimentón rojo y verde, caja de 10 kg', 2, 'kg', 5400.00),
('Yuca', 'Yuca fresca sin cáscara empacada al vacío', 2, 'kg', 2300.00),
('Ajo', 'Ajo blanco importado, malla de 10 kg', 2, 'kg', 12500.00),
('Leche entera', 'Leche entera pasteurizada, bolsa de 1 litro', 3, 'litro', 3100.00),
('Queso campesino', 'Queso campesino fresco, bloque de 2 kg', 3, 'kg', 18500.00),
('Yogur natural', 'Yogur natural sin azúcar, galón de 3,8 litros', 3, 'litro', 6200.00),
('Mantequilla', 'Mantequilla con sal, bloque de 5 kg', 3, 'kg', 22000.00),
('Crema de leche', 'Crema de leche pasteurizada, bolsa de 1 litro', 3, 'litro', 11500.00),
('Pollo entero', 'Pollo entero fresco refrigerado, sin menudencias', 4, 'kg', 9800.00),
('Carne de res', 'Carne de res corte sobrebarriga, refrigerada', 4, 'kg', 28000.00),
('Lomo de cerdo', 'Lomo de cerdo fresco refrigerado', 4, 'kg', 19500.00),
('Pescado tilapia', 'Tilapia roja fresca entera, refrigerada', 4, 'kg', 15500.00),
('Chorizo', 'Chorizo de cerdo envasado al vacío', 4, 'kg', 17500.00),
('Jamón', 'Jamón de cerdo cocido, pieza de 4 kg', 4, 'kg', 21000.00),
('Arroz', 'Arroz blanco de primera, bulto de 50 kg', 5, 'kg', 3600.00),
('Frijol', 'Frijol cargamanto rojo, bulto de 50 kg', 5, 'kg', 7800.00),
('Lenteja', 'Lenteja seca, bulto de 25 kg', 5, 'kg', 5200.00),
('Maíz seco', 'Maíz amarillo seco para molienda, bulto de 50 kg', 5, 'kg', 3200.00),
('Avena en hojuelas', 'Avena en hojuelas, bulto de 25 kg', 5, 'kg', 4800.00),
('Garbanzo', 'Garbanzo seco importado, bulto de 25 kg', 5, 'kg', 8200.00),
('Agua', 'Agua potable en botellón de 20 litros', 6, 'litro', 1200.00),
('Jugo de naranja', 'Jugo de naranja pasteurizado, botella de 1 litro', 6, 'litro', 4800.00),
('Gaseosa', 'Gaseosa cola en botella de 2,5 litros', 6, 'litro', 3200.00),
('Limonada', 'Limonada natural embotellada, botella de 1 litro', 6, 'litro', 3600.00),
('Leche de almendras', 'Bebida de almendras sin azúcar, caja de 1 litro', 6, 'litro', 9800.00),
('Atún enlatado', 'Atún en agua, lata de 170 g', 7, 'unidad', 6200.00),
('Maíz tierno enlatado', 'Maíz tierno en lata de 300 g', 7, 'unidad', 5200.00),
('Arvejas enlatadas', 'Arvejas verdes en lata de 300 g', 7, 'unidad', 4600.00),
('Sardinas', 'Sardinas en salsa de tomate, lata de 425 g', 7, 'unidad', 5800.00),
('Tomate en conserva', 'Tomate triturado en lata de 400 g', 7, 'unidad', 4900.00),
('Pan tajado', 'Pan tajado blanco, bolsa de 500 g', 8, 'unidad', 5600.00),
('Arepas', 'Arepas de maíz precocidas, paquete de 5 unidades', 8, 'unidad', 4200.00),
('Pan integral', 'Pan tajado integral, bolsa de 450 g', 8, 'unidad', 6800.00);

-- Catálogo de cada proveedor (qué productos puede suministrar). Todo producto tiene al menos un proveedor.
INSERT INTO productos_proveedor (id_proveedor, id_producto) VALUES
(1, 1),
(26, 1),
(2, 2),
(3, 3),
(28, 3),
(4, 4),
(5, 5),
(30, 5),
(6, 6),
(7, 7),
(32, 7),
(8, 8),
(9, 9),
(34, 9),
(10, 10),
(11, 11),
(36, 11),
(12, 12),
(37, 12),
(13, 13),
(38, 13),
(14, 14),
(15, 15),
(40, 15),
(16, 16),
(17, 17),
(42, 17),
(18, 18),
(19, 19),
(44, 19),
(20, 20),
(21, 21),
(46, 21),
(22, 22),
(23, 23),
(48, 23),
(24, 24),
(25, 25),
(50, 25),
(26, 26),
(2, 27),
(27, 27),
(28, 28),
(4, 29),
(29, 29),
(30, 30),
(6, 31),
(31, 31),
(32, 32),
(8, 33),
(33, 33),
(34, 34),
(10, 35),
(35, 35),
(36, 36),
(12, 37),
(37, 37),
(38, 38),
(14, 39),
(39, 39),
(40, 40),
(16, 41),
(41, 41),
(42, 42),
(18, 43),
(43, 43),
(19, 44),
(44, 44),
(20, 45),
(45, 45),
(46, 46),
(22, 47),
(47, 47),
(48, 48),
(24, 49),
(49, 49),
(50, 50);

-- 50 clientes (mayoristas: supermercados, restaurantes, hoteles y catering; minoristas: el resto)
INSERT INTO clientes (nombre, tipo_documento, documento, email, telefono, direccion, id_tipo, fecha_registro) VALUES
('Supermercado Santa Fe', 'NIT', '800102917-9', 'pedidos@supermercadosantafe.com.co', '3112006113', 'Calle 13 #6-8, Bogotá', 1, '2025-02-02 10:00:00'),
('Restaurante Nueva Era', 'NIT', '800105834-1', 'pedidos@restaurantenuevaera.com.co', '3122012226', 'Calle 16 #7-15, Bogotá', 1, '2025-03-03 10:00:00'),
('Tienda La Pradera', 'CC', '51251133', 'pedidos@tiendalapradera.com.co', '3132018339', 'Calle 19 #8-22, Soacha', 2, '2025-04-04 10:00:00'),
('Fruver El Portal', 'CC', '51334844', 'pedidos@fruverelportal.com.co', '3142024452', 'Calle 22 #9-29, Chía', 2, '2025-05-05 10:00:00'),
('Hotel Santa Lucía', 'NIT', '800114585-9', 'pedidos@hotelsantalucia.com.co', '3152030565', 'Calle 25 #10-36, Mosquera', 1, '2025-06-06 10:00:00'),
('Minimercado Buen Sabor', 'NIT', '800117502-1', 'pedidos@minimercadobuensabor.com.co', '3102036678', 'Calle 28 #11-43, Funza', 2, '2025-07-07 10:00:00'),
('Catering San Jorge', 'NIT', '800120419-9', 'pedidos@cateringsanjorge.com.co', '3112042791', 'Calle 31 #12-50, Bogotá', 1, '2025-08-08 10:00:00'),
('Panadería Bella Vista', 'NIT', '800123336-1', 'pedidos@panaderiabellavista.com.co', '3122048904', 'Calle 34 #13-57, Cajicá', 2, '2025-09-09 10:00:00'),
('Cafetería El Mirador', 'CC', '51753399', 'pedidos@cafeteriaelmirador.com.co', '3132055017', 'Calle 37 #14-64, Bogotá', 2, '2025-10-10 10:00:00'),
('Supermercado Altos del Norte', 'NIT', '800129170-1', 'pedidos@supermercadoaltosdelnorte.com.co', '3142061130', 'Calle 40 #15-71, Bogotá', 1, '2025-11-11 10:00:00'),
('Restaurante El Palmar', 'NIT', '800132087-9', 'pedidos@restauranteelpalmar.com.co', '3152067243', 'Calle 43 #16-78, Bogotá', 1, '2025-12-12 10:00:00'),
('Tienda La Colina', 'CC', '52004532', 'pedidos@tiendalacolina.com.co', '3102073356', 'Calle 46 #17-85, Soacha', 2, '2025-01-13 10:00:00'),
('Fruver Los Andes', 'CC', '52088243', 'pedidos@fruverlosandes.com.co', '3112079469', 'Calle 49 #18-92, Chía', 2, '2025-02-14 10:00:00'),
('Hotel La Esperanza', 'NIT', '800140838-7', 'pedidos@hotellaesperanza.com.co', '3122085582', 'Calle 52 #19-99, Mosquera', 1, '2025-03-15 10:00:00'),
('Minimercado Monte Verde', 'NIT', '800143755-8', 'pedidos@minimercadomonteverde.com.co', '3132091695', 'Calle 55 #20-7, Funza', 2, '2025-04-16 10:00:00'),
('Catering Los Cerezos', 'NIT', '800146672-9', 'pedidos@cateringloscerezos.com.co', '3142097808', 'Calle 58 #21-14, Bogotá', 1, '2025-05-17 10:00:00'),
('Panadería Mi Mercado', 'NIT', '800149589-9', 'pedidos@panaderiamimercado.com.co', '3152103921', 'Calle 61 #22-21, Cajicá', 2, '2025-06-18 10:00:00'),
('Cafetería Los Alpes', 'CC', '52506798', 'pedidos@cafeterialosalpes.com.co', '3102110034', 'Calle 64 #23-28, Bogotá', 2, '2025-07-19 10:00:00'),
('Supermercado La Sabana', 'NIT', '800155423-1', 'pedidos@supermercadolasabana.com.co', '3112116147', 'Calle 67 #24-35, Bogotá', 1, '2025-08-20 10:00:00'),
('Restaurante El Dorado', 'NIT', '800158340-0', 'pedidos@restauranteeldorado.com.co', '3122122260', 'Calle 70 #25-42, Bogotá', 1, '2025-09-21 10:00:00'),
('Tienda Villa Real', 'CC', '52757931', 'pedidos@tiendavillareal.com.co', '3132128373', 'Calle 73 #26-49, Soacha', 2, '2025-10-22 10:00:00'),
('Fruver San Cristóbal', 'CC', '52841642', 'pedidos@fruversancristobal.com.co', '3142134486', 'Calle 76 #27-56, Chía', 2, '2025-11-23 10:00:00'),
('Hotel La Floresta', 'NIT', '800167091-1', 'pedidos@hotellafloresta.com.co', '3152140599', 'Calle 79 #28-63, Mosquera', 1, '2025-12-24 10:00:00'),
('Minimercado El Parque', 'NIT', '800170008-9', 'pedidos@minimercadoelparque.com.co', '3102146712', 'Calle 82 #29-70, Funza', 2, '2025-01-25 10:00:00'),
('Catering El Roble', 'NIT', '800172925-7', 'pedidos@cateringelroble.com.co', '3112152825', 'Calle 85 #30-77, Bogotá', 1, '2025-02-26 10:00:00'),
('Panadería Santa Fe', 'NIT', '800175842-8', 'pedidos@panaderiasantafe.com.co', '3122158938', 'Calle 88 #31-84, Cajicá', 2, '2025-03-27 10:00:00'),
('Cafetería Nueva Era', 'CC', '53260197', 'pedidos@cafeterianuevaera.com.co', '3132165051', 'Calle 91 #32-91, Bogotá', 2, '2025-04-01 10:00:00'),
('Supermercado La Pradera', 'NIT', '800181676-6', 'pedidos@supermercadolapradera.com.co', '3142171164', 'Calle 94 #33-98, Bogotá', 1, '2025-05-02 10:00:00'),
('Restaurante El Portal', 'NIT', '800184593-7', 'pedidos@restauranteelportal.com.co', '3152177277', 'Calle 97 #34-6, Bogotá', 1, '2025-06-03 10:00:00'),
('Tienda Santa Lucía', 'CC', '53511330', 'pedidos@tiendasantalucia.com.co', '3102183390', 'Calle 100 #35-13, Soacha', 2, '2025-07-04 10:00:00'),
('Fruver Buen Sabor', 'CC', '53595041', 'pedidos@fruverbuensabor.com.co', '3112189503', 'Calle 103 #36-20, Chía', 2, '2025-08-05 10:00:00'),
('Hotel San Jorge', 'NIT', '800193344-8', 'pedidos@hotelsanjorge.com.co', '3122195616', 'Calle 106 #37-27, Mosquera', 1, '2025-09-06 10:00:00'),
('Minimercado Bella Vista', 'NIT', '800196261-9', 'pedidos@minimercadobellavista.com.co', '3132201729', 'Calle 109 #38-34, Funza', 2, '2025-10-07 10:00:00'),
('Catering El Mirador', 'NIT', '800199178-9', 'pedidos@cateringelmirador.com.co', '3142207842', 'Calle 112 #39-41, Bogotá', 1, '2025-11-08 10:00:00'),
('Panadería Altos del Norte', 'NIT', '800202095-9', 'pedidos@panaderiaaltosdelnorte.com.co', '3152213955', 'Calle 115 #40-48, Cajicá', 2, '2025-12-09 10:00:00'),
('Cafetería El Palmar', 'CC', '54013596', 'pedidos@cafeteriaelpalmar.com.co', '3102220068', 'Calle 118 #41-55, Bogotá', 2, '2025-01-10 10:00:00'),
('Supermercado La Colina', 'NIT', '800207929-9', 'pedidos@supermercadolacolina.com.co', '3112226181', 'Calle 121 #42-62, Bogotá', 1, '2025-02-11 10:00:00'),
('Restaurante Los Andes', 'NIT', '800210846-7', 'pedidos@restaurantelosandes.com.co', '3122232294', 'Calle 124 #43-69, Bogotá', 1, '2025-03-12 10:00:00'),
('Tienda La Esperanza', 'CC', '54264729', 'pedidos@tiendalaesperanza.com.co', '3132238407', 'Calle 127 #44-76, Soacha', 2, '2025-04-13 10:00:00'),
('Fruver Monte Verde', 'CC', '54348440', 'pedidos@fruvermonteverde.com.co', '3142244520', 'Calle 130 #45-83, Chía', 2, '2025-05-14 10:00:00'),
('Hotel Los Cerezos', 'NIT', '800219597-9', 'pedidos@hotelloscerezos.com.co', '3152250633', 'Calle 133 #46-90, Mosquera', 1, '2025-06-15 10:00:00'),
('Minimercado Mi Mercado', 'NIT', '800222514-9', 'pedidos@minimercadomimercado.com.co', '3102256746', 'Calle 136 #47-97, Funza', 2, '2025-07-16 10:00:00'),
('Catering Los Alpes', 'NIT', '800225431-1', 'pedidos@cateringlosalpes.com.co', '3112262859', 'Calle 139 #48-5, Bogotá', 1, '2025-08-17 10:00:00'),
('Panadería La Sabana', 'NIT', '800228348-1', 'pedidos@panaderialasabana.com.co', '3122268972', 'Calle 142 #49-12, Cajicá', 2, '2025-09-18 10:00:00'),
('Cafetería El Dorado', 'CC', '54766995', 'pedidos@cafeteriaeldorado.com.co', '3132275085', 'Calle 145 #50-19, Bogotá', 2, '2025-10-19 10:00:00'),
('Supermercado Villa Real', 'NIT', '800234182-9', 'pedidos@supermercadovillareal.com.co', '3142281198', 'Calle 148 #51-26, Bogotá', 1, '2025-11-20 10:00:00'),
('Restaurante San Cristóbal', 'NIT', '800237099-9', 'pedidos@restaurantesancristobal.com.co', '3152287311', 'Calle 151 #52-33, Bogotá', 1, '2025-12-21 10:00:00'),
('Tienda La Floresta', 'CC', '55018128', 'pedidos@tiendalafloresta.com.co', '3102293424', 'Calle 154 #53-40, Soacha', 2, '2025-01-22 10:00:00'),
('Fruver El Parque', 'CC', '55101839', 'pedidos@fruverelparque.com.co', '3112299537', 'Calle 157 #54-47, Chía', 2, '2025-02-23 10:00:00'),
('Hotel El Roble', 'NIT', '800245850-8', 'pedidos@hotelelroble.com.co', '3122305650', 'Calle 10 #55-54, Mosquera', 1, '2025-03-24 10:00:00');

-- ADICION: ubicación física en la bodega. 8 secciones (una por categoría), 8 pasillos y 50 estantes de 10 posiciones.
-- Debe cargarse ANTES de los lotes, porque cada lote apunta a un estante (lotes_inventario.id_estante).
INSERT INTO secciones_bodega (id_seccion, nombre, descripcion) VALUES
(1, 'Frutas', 'Almacenamiento de frutas'),
(2, 'Verduras', 'Almacenamiento de verduras'),
(3, 'Carnes', 'Almacenamiento de carnes'),
(4, 'Granos', 'Almacenamiento de granos'),
(5, 'Bebidas', 'Almacenamiento de bebidas'),
(6, 'Panadería', 'Almacenamiento de productos de panadería'),
(7, 'Lácteos', 'Almacenamiento de productos lácteos'),
(8, 'Enlatados', 'Almacenamiento de productos enlatados');
INSERT INTO pasillos_bodega (id_pasillo, id_seccion, codigo, nombre) VALUES
(1, 1, 'P-1', 'Pasillo de frutas'),
(2, 2, 'P-2', 'Pasillo de verduras'),
(3, 3, 'P-3', 'Pasillo de carnes'),
(4, 4, 'P-4', 'Pasillo de granos'),
(5, 5, 'P-5', 'Pasillo de bebidas'),
(6, 6, 'P-6', 'Pasillo de panadería'),
(7, 7, 'P-7', 'Pasillo de lácteos'),
(8, 8, 'P-8', 'Pasillo de enlatados');
INSERT INTO estantes_bodega (id_estante, id_pasillo, codigo, nombre, capacidad_posiciones) VALUES
(1, 1, 'E-1', 'Estante E-1', 10),
(2, 1, 'E-2', 'Estante E-2', 10),
(3, 1, 'E-3', 'Estante E-3', 10),
(4, 1, 'E-4', 'Estante E-4', 10),
(5, 1, 'E-5', 'Estante E-5', 10),
(6, 1, 'E-6', 'Estante E-6', 10),
(7, 1, 'E-7', 'Estante E-7', 10),
(8, 1, 'E-8', 'Estante E-8', 10),
(9, 1, 'E-9', 'Estante E-9', 10),
(10, 1, 'E-10', 'Estante E-10', 10),
(11, 2, 'E-1', 'Estante E-1', 10),
(12, 2, 'E-2', 'Estante E-2', 10),
(13, 2, 'E-3', 'Estante E-3', 10),
(14, 2, 'E-4', 'Estante E-4', 10),
(15, 2, 'E-5', 'Estante E-5', 10),
(16, 2, 'E-6', 'Estante E-6', 10),
(17, 2, 'E-7', 'Estante E-7', 10),
(18, 2, 'E-8', 'Estante E-8', 10),
(19, 2, 'E-9', 'Estante E-9', 10),
(20, 2, 'E-10', 'Estante E-10', 10),
(21, 3, 'E-1', 'Estante E-1', 10),
(22, 3, 'E-2', 'Estante E-2', 10),
(23, 3, 'E-4', 'Estante E-4', 10),
(24, 3, 'E-5', 'Estante E-5', 10),
(25, 3, 'E-8', 'Estante E-8', 10),
(26, 3, 'E-9', 'Estante E-9', 10),
(27, 4, 'E-2', 'Estante E-2', 10),
(28, 4, 'E-3', 'Estante E-3', 10),
(29, 4, 'E-6', 'Estante E-6', 10),
(30, 4, 'E-7', 'Estante E-7', 10),
(31, 4, 'E-9', 'Estante E-9', 10),
(32, 4, 'E-10', 'Estante E-10', 10),
(33, 5, 'E-1', 'Estante E-1', 10),
(34, 5, 'E-4', 'Estante E-4', 10),
(35, 5, 'E-5', 'Estante E-5', 10),
(36, 5, 'E-7', 'Estante E-7', 10),
(37, 5, 'E-8', 'Estante E-8', 10),
(38, 6, 'E-1', 'Estante E-1', 10),
(39, 6, 'E-5', 'Estante E-5', 10),
(40, 6, 'E-8', 'Estante E-8', 10),
(41, 7, 'E-3', 'Estante E-3', 10),
(42, 7, 'E-4', 'Estante E-4', 10),
(43, 7, 'E-6', 'Estante E-6', 10),
(44, 7, 'E-7', 'Estante E-7', 10),
(45, 7, 'E-10', 'Estante E-10', 10),
(46, 8, 'E-2', 'Estante E-2', 10),
(47, 8, 'E-3', 'Estante E-3', 10),
(48, 8, 'E-6', 'Estante E-6', 10),
(49, 8, 'E-9', 'Estante E-9', 10),
(50, 8, 'E-10', 'Estante E-10', 10);

-- 56 lotes: uno por producto (ids 1 a 50) y 6 lotes extra (ids 51 a 56, ADICION) de productos que ya
-- tenian lote, para demostrar FEFO con varios lotes en ventas (Manzana roja, Leche entera, Mantequilla,
-- Chorizo, Arroz y Gaseosa; el lote extra de Arroz vence ANTES que el original). cantidad = cantidad_inicial - ventas confirmadas - mermas.
-- Estados: 35 Disponible, 10 Proximo a Vencer, 4 Vencido, 4 En Cuarentena, 3 Rechazado.
INSERT INTO lotes_inventario (numero_lote, id_producto, id_proveedor, fecha_ingreso, fecha_vencimiento, cantidad_inicial, cantidad, precio_compra, precio_venta, pasillo, estante, id_estante, posiciones_ocupadas, id_estado) VALUES
('LOT-2026-F7FD8B2D', 1, 1, '2026-10-05 07:07:00', '2026-11-29', 117, 22.5, 2940, 4200, 'P-1', 'E-4', 4, 1, 1),
('LOT-2026-28CF2B76', 2, 2, '2026-10-29 08:14:00', '2026-11-02', 154, 154, 2020, 2800, 'P-1', 'E-7', 7, 1, 2),
('LOT-2026-C3275A32', 3, 3, '2026-10-28 06:21:00', '2026-11-16', 191, 185.00, 1850, 2500, 'P-1', 'E-10', 10, 1, 1),
('LOT-2026-C51ADA16', 4, 4, '2026-10-29 07:28:00', '2026-11-11', 228, 228, 3650, 4800, 'P-1', 'E-3', 3, 1, 1),
('LOT-2026-8413B8C0', 5, 5, '2026-10-29 08:35:00', '2026-11-07', 265, 265, 4060, 5200, 'P-1', 'E-6', 6, 1, 1),
('LOT-2026-3159A551', 6, 6, '2026-10-25 06:42:00', '2026-11-01', 82, 15, 2480, 3600, 'P-1', 'E-9', 9, 1, 2),
('LOT-2026-FD43915C', 7, 7, '2026-10-29 07:49:00', '2026-11-08', 119, 119, 2770, 3900, 'P-1', 'E-2', 2, 1, 1),
('LOT-2026-8F2AC5C5', 8, 8, '2026-10-11 08:56:00', '2026-11-01', 156, 0.0, 7150, 9800, 'P-1', 'E-5', 5, 0, 5),
('LOT-2026-714732C5', 9, 9, '2026-10-19 06:03:00', '2026-10-26', 193, 78, 6380, 8500, 'P-1', 'E-8', 8, 1, 3),
('LOT-2026-3302AA36', 10, 10, '2026-10-24 07:10:00', '2026-11-02', 230, 167, 6010, 7800, 'P-1', 'E-1', 1, 1, 4),
('LOT-2026-80469B10', 11, 11, '2026-10-25 08:17:00', '2026-11-03', 267, 113.5, 2310, 3400, 'P-2', 'E-4', 14, 1, 2),
('LOT-2026-1A6CD083', 12, 37, '2026-10-26 06:24:00', '2026-11-25', 84, 84, 2030, 2900, 'P-2', 'E-7', 17, 1, 1),
('LOT-2026-86BD7B88', 13, 13, '2026-10-17 07:31:00', '2026-11-07', 121, 20.0, 1580, 2200, 'P-2', 'E-10', 20, 1, 1),
('LOT-2026-FA3080ED', 14, 14, '2026-10-20 08:38:00', '2026-11-24', 158, 28.0, 1920, 2600, 'P-2', 'E-3', 13, 1, 1),
('LOT-2026-74C0F638', 15, 15, '2026-10-20 06:45:00', '2026-10-27', 195, 0.0, 3420, 4500, 'P-2', 'E-6', 16, 0, 3),
('LOT-2026-8B829198', 16, 16, '2026-10-26 07:52:00', '2026-11-04', 232, 232, 2110, 2700, 'P-2', 'E-9', 19, 1, 2),
('LOT-2026-A101EB88', 17, 17, '2026-10-29 08:59:00', '2026-11-07', 269, 269, 4280, 6200, 'P-2', 'E-2', 12, 1, 1),
('LOT-2026-F9567537', 18, 18, '2026-10-29 06:06:00', '2026-11-07', 86, 86, 3830, 5400, 'P-2', 'E-5', 15, 1, 1),
('LOT-2026-AD92BD21', 19, 19, '2026-10-25 07:13:00', '2026-11-08', 123, 113.50, 1680, 2300, 'P-2', 'E-8', 18, 1, 1),
('LOT-2026-98AA1414', 20, 20, '2026-10-28 08:20:00', '2026-12-13', 160, 160, 9380, 12500, 'P-2', 'E-1', 11, 1, 1),
('LOT-2026-903D7DB5', 21, 21, '2026-10-29 06:27:00', '2026-11-06', 309, 309, 2390, 3100, 'P-7', 'E-4', 42, 1, 2),
('LOT-2026-CA322466', 22, 22, '2026-10-20 07:34:00', '2026-11-14', 234, 94.0, 12580, 18500, 'P-7', 'E-7', 44, 1, 4),
('LOT-2026-A2B96C4B', 23, 23, '2026-10-10 08:41:00', '2026-10-24', 367, 148.0, 4340, 6200, 'P-7', 'E-10', 45, 1, 3),
('LOT-2026-EE605A11', 24, 24, '2026-10-25 06:48:00', '2026-11-19', 88, 88, 15840, 22000, 'P-7', 'E-3', 41, 1, 1),
('LOT-2026-D51B9123', 25, 25, '2026-10-28 07:55:00', '2026-11-05', 425, 425, 8510, 11500, 'P-7', 'E-6', 43, 1, 2),
('LOT-2026-E305E96B', 26, 26, '2026-10-26 08:02:00', '2026-11-01', 162, 28, 7450, 9800, 'P-3', 'E-9', 26, 1, 2),
('LOT-2026-29A98592', 27, 2, '2026-10-27 06:09:00', '2026-11-04', 199, 199, 21840, 28000, 'P-3', 'E-2', 22, 1, 4),
('LOT-2026-59202FAA', 28, 28, '2026-10-29 07:16:00', '2026-11-07', 236, 236, 13460, 19500, 'P-3', 'E-5', 24, 1, 1),
('LOT-2026-EBA9B1FA', 29, 29, '2026-10-26 08:23:00', '2026-10-31', 273, 54.0, 11010, 15500, 'P-3', 'E-8', 25, 1, 2),
('LOT-2026-165D7C65', 30, 30, '2026-10-24 06:30:00', '2026-11-19', 90, 90, 12780, 17500, 'P-3', 'E-1', 21, 1, 1),
('LOT-2026-E757BF59', 31, 31, '2026-10-15 07:37:00', '2026-11-19', 127, 0.0, 15750, 21000, 'P-3', 'E-4', 23, 0, 5),
('LOT-2026-44942386', 32, 32, '2026-10-04 08:44:00', '2027-06-30', 896, 896, 2770, 3600, 'P-4', 'E-7', 30, 1, 1),
('LOT-2026-4326B594', 33, 33, '2026-10-04 06:51:00', '2027-06-01', 949, 949, 5300, 7800, 'P-4', 'E-10', 32, 1, 1),
('LOT-2026-C44DAF96', 34, 34, '2026-10-07 07:58:00', '2027-06-04', 402, 402, 3640, 5200, 'P-4', 'E-3', 28, 1, 1),
('LOT-2026-7F7237CB', 35, 35, '2026-10-10 08:05:00', '2027-06-07', 455, 455, 2300, 3200, 'P-4', 'E-6', 29, 1, 1),
('LOT-2026-1024CA7A', 36, 36, '2026-10-01 06:12:00', '2027-04-19', 508, 296.50, 3550, 4800, 'P-4', 'E-9', 31, 1, 1),
('LOT-2026-1A856C79', 37, 37, '2026-10-04 07:19:00', '2027-06-01', 561, 512, 6230, 8200, 'P-4', 'E-2', 27, 1, 1),
('LOT-2026-39411498', 38, 38, '2026-10-07 08:26:00', '2027-04-05', 352, 56.0, 940, 1200, 'P-5', 'E-5', 35, 1, 1),
('LOT-2026-CB540A78', 39, 39, '2026-10-26 06:33:00', '2026-11-08', 381, 381, 3310, 4800, 'P-5', 'E-8', 37, 1, 1),
('LOT-2026-290E2978', 40, 40, '2026-10-01 07:40:00', '2027-02-28', 410, 64.5, 2270, 3200, 'P-5', 'E-1', 33, 1, 1),
('LOT-2026-0BD3BC0A', 41, 41, '2026-10-29 08:47:00', '2026-11-18', 439, 439, 2630, 3600, 'P-5', 'E-4', 34, 1, 1),
('LOT-2026-21639918', 42, 42, '2026-10-12 06:54:00', '2027-01-10', 468, 100.5, 7350, 9800, 'P-5', 'E-7', 36, 1, 1),
('LOT-2026-6A37D4B8', 43, 43, '2026-10-06 07:01:00', '2028-04-06', 563, 563, 4770, 6200, 'P-8', 'E-10', 50, 1, 4),
('LOT-2026-9CEF1B5C', 44, 19, '2026-10-01 08:08:00', '2028-03-24', 604, 604, 3540, 5200, 'P-8', 'E-3', 47, 1, 1),
('LOT-2026-B33961A8', 45, 45, '2026-10-04 06:15:00', '2028-03-27', 645, 645, 3220, 4600, 'P-8', 'E-6', 48, 1, 1),
('LOT-2026-8CEE1DFE', 46, 46, '2026-10-02 07:22:00', '2028-03-01', 686, 0, 4180, 5800, 'P-8', 'E-9', 49, 0, 5),
('LOT-2026-E070C12E', 47, 47, '2026-10-10 08:29:00', '2028-04-02', 727, 727, 3630, 4900, 'P-8', 'E-2', 46, 1, 1),
('LOT-2026-F8D2B55A', 48, 48, '2026-10-18 06:36:00', '2026-10-25', 128, 0, 4260, 5600, 'P-6', 'E-5', 39, 0, 3),
('LOT-2026-F9C1196A', 49, 49, '2026-10-25 07:43:00', '2026-10-30', 169, 34, 3280, 4200, 'P-6', 'E-8', 40, 1, 2),
('LOT-2026-13A844BD', 50, 50, '2026-10-27 08:50:00', '2026-11-03', 90, 90, 4690, 6800, 'P-6', 'E-1', 38, 1, 2),
('LOT-2026-B30D2187', 1, 1, '2026-10-27 07:40:00', '2026-12-20', 120, 120, 2940, 4200, 'P-1', 'E-4', 4, 1, 1),
('LOT-2026-B9AB67B6', 21, 21, '2026-10-28 06:30:00', '2026-12-05', 150, 150, 2390, 3100, 'P-7', 'E-4', 42, 1, 1),
('LOT-2026-8EF2ED4C', 24, 24, '2026-10-26 08:10:00', '2027-01-15', 60, 60, 15840, 22000, 'P-7', 'E-3', 41, 1, 1),
('LOT-2026-62285E1D', 30, 30, '2026-10-25 09:20:00', '2026-12-15', 80, 80, 12780, 17500, 'P-3', 'E-1', 21, 1, 1),
('LOT-2026-B3D4F973', 32, 32, '2026-10-24 10:00:00', '2027-03-15', 300, 300, 2770, 3600, 'P-4', 'E-7', 30, 1, 1),
('LOT-2026-E5FE2DF3', 40, 40, '2026-10-29 11:15:00', '2026-12-31', 120, 120, 2270, 3200, 'P-5', 'E-1', 33, 1, 1);

-- Registros de cuarentena: 4 abiertos (esperan al inspector) y 6 ya resueltos (3 aprobados y 3 rechazados)
INSERT INTO registro_cuarentena (id_lote, motivo, usuario, fecha_registro, resuelta, fecha_resolucion, notas_resolucion) VALUES
(32, 'Sacos rotos durante el descargue', 'Pedro Luis Ramírez', '2026-10-08 10:15:00', TRUE, '2026-10-09 11:00:00', 'Aprobado: Producto sano; se reempacó en sacos nuevos'),
(1, 'Cajas con humedad en el empaque', 'Marta Cecilia Ortiz', '2026-10-10 10:15:00', TRUE, '2026-10-11 11:00:00', 'Aprobado: Fruta en buen estado; se cambió el empaque'),
(46, 'Latas hinchadas en una de las estibas', 'Marta Cecilia Ortiz', '2026-10-12 10:15:00', TRUE, '2026-10-13 11:00:00', 'Rechazado: Se descarta todo el lote'),
(8, 'Presencia de moho en los racimos', 'Pedro Luis Ramírez', '2026-10-14 10:15:00', TRUE, '2026-10-15 11:00:00', 'Rechazado: Se descarta todo el lote'),
(42, 'Caja golpeada en el borde', 'Pedro Luis Ramírez', '2026-10-16 10:15:00', TRUE, '2026-10-17 11:00:00', 'Aprobado: Sin pérdida de hermeticidad'),
(31, 'Olor ácido al abrir las piezas', 'Marta Cecilia Ortiz', '2026-10-20 10:15:00', TRUE, '2026-10-21 11:00:00', 'Rechazado: Se descarta todo el lote'),
(43, 'Latas abolladas y con óxido en el borde', 'Marta Cecilia Ortiz', '2026-10-27 10:15:00', FALSE, NULL, NULL),
(22, 'Empaque hinchado y olor ácido al abrir la caja de muestra', 'Marta Cecilia Ortiz', '2026-10-28 10:15:00', FALSE, NULL, NULL),
(27, 'Temperatura de la cadena de frío fuera de rango durante el transporte', 'Pedro Luis Ramírez', '2026-10-29 10:15:00', FALSE, NULL, NULL),
(10, 'Golpes y maduración despareja en más de la mitad de las cajas', 'Pedro Luis Ramírez', '2026-10-29 10:15:00', FALSE, NULL, NULL);

-- Inspecciones de calidad hechas por usuarios con rol Inspector
INSERT INTO inspecciones_calidad (id_lote, fecha_inspeccion, resultado, nombre_inspector, motivo_rechazo, notas, id_usuario) VALUES
(32, '2026-10-09 11:00:00', 'Aprobado', 'Carlos Andrés Pérez', NULL, 'Producto sano; se reempacó en sacos nuevos', 2),
(1, '2026-10-11 11:00:00', 'Aprobado', 'Laura Camila Gómez', NULL, 'Fruta en buen estado; se cambió el empaque', 3),
(46, '2026-10-13 11:00:00', 'Rechazado', 'Laura Camila Gómez', 'Latas hinchadas por posible contaminación', 'Se descarta todo el lote', 3),
(8, '2026-10-15 11:00:00', 'Rechazado', 'Carlos Andrés Pérez', 'Moho visible en los racimos', 'Se descarta todo el lote', 2),
(42, '2026-10-17 11:00:00', 'Aprobado', 'Carlos Andrés Pérez', NULL, 'Sin pérdida de hermeticidad', 2),
(31, '2026-10-21 11:00:00', 'Rechazado', 'Laura Camila Gómez', 'Olor ácido por ruptura de la cadena de frío', 'Se descarta todo el lote', 3);

-- Mermas: 3 por lote rechazado (toda la existencia restante), 2 por vencimiento (ya dados de baja) y 3 por daños parciales
INSERT INTO registro_mermas (id_lote, id_inspeccion, cantidad_perdida, motivo, fecha_registro, usuario_registro) VALUES
(36, NULL, 4.00, 'Sacos con perforaciones por roedores', '2026-10-04 15:30:00', 'Marta Cecilia Ortiz'),
(46, 3, 686, 'Lote rechazado en inspeccion: Latas hinchadas por posible contaminación', '2026-10-13 11:10:00', 'Laura Camila Gómez'),
(8, 4, 65.5, 'Lote rechazado en inspeccion: Moho visible en los racimos', '2026-10-15 11:10:00', 'Carlos Andrés Pérez'),
(31, 6, 51.5, 'Lote rechazado en inspeccion: Olor ácido por ruptura de la cadena de frío', '2026-10-21 11:10:00', 'Laura Camila Gómez'),
(48, NULL, 52, 'Producto vencido dado de baja', '2026-10-26 14:00:00', 'Pedro Luis Ramírez'),
(15, NULL, 78.5, 'Producto vencido dado de baja', '2026-10-28 14:00:00', 'Pedro Luis Ramírez'),
(19, NULL, 9.50, 'Pudrición en una parte de las cajas', '2026-10-28 15:30:00', 'Marta Cecilia Ortiz'),
(3, NULL, 6.00, 'Producto golpeado durante el almacenamiento', '2026-10-29 15:30:00', 'Marta Cecilia Ortiz');

-- Promociones: una activa (50% a lotes próximos a vencer) y una campaña anterior ya terminada
INSERT INTO promociones (nombre, descripcion, tasa_descuento, aplica_estado_lote, aplica_categoria_producto, activa, fecha_inicio, fecha_fin) VALUES
('Descuento por proximidad de vencimiento', '50% de descuento automático a lotes en estado Próximo a Vencer', 0.50, 2, NULL, TRUE, '2026-01-01', '2027-12-31'),
('Promoción de lácteos de septiembre', 'Campaña de lácteos que ya terminó', 0.15, NULL, 3, FALSE, '2026-09-01', '2026-09-30');

-- 53 ventas (50 confirmadas con factura y 3 canceladas). Se descontó el inventario solo de las confirmadas.
-- Estados: Registrada, En Preparación, En Tránsito, Entregada y Cancelada.
INSERT INTO ventas (numero_venta, id_cliente, fecha_venta, subtotal, total_descuento, total_impuesto, monto_total, id_estado, usuario_registro) VALUES
('VEN-2026-0001', 32, '2026-10-06 09:37:00', 674400.00, 0.00, 41952.00, 716352.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0002', 7, '2026-10-06 10:14:00', 287900.00, 0.00, 40736.00, 328636.00, 4, 'Juan David Martínez'),
('VEN-2026-0003', 44, '2026-10-06 10:51:00', 189800.00, 0.00, 9728.00, 199528.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0004', 11, '2026-10-07 11:28:00', 52800.00, 0.00, 10032.00, 62832.00, 4, 'Juan David Martínez'),
('VEN-2026-0005', 8, '2026-10-07 12:05:00', 59200.00, 0.00, 11248.00, 70448.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0006', 47, '2026-10-08 12:42:00', 166400.00, 0.00, 31616.00, 198016.00, 4, 'Juan David Martínez'),
('VEN-2026-0007', 45, '2026-10-08 13:19:00', 94200.00, 0.00, 17898.00, 112098.00, 5, 'Sofía Ramírez Torres'),
('VEN-2026-0008', 12, '2026-10-09 13:56:00', 154400.00, 0.00, 29336.00, 183736.00, 4, 'Juan David Martínez'),
('VEN-2026-0009', 31, '2026-10-09 14:33:00', 247000.00, 0.00, 11818.00, 258818.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0010', 3, '2026-10-10 15:10:00', 279300.00, 0.00, 29197.00, 308497.00, 4, 'Juan David Martínez'),
('VEN-2026-0011', 39, '2026-10-10 15:47:00', 139800.00, 0.00, 22222.00, 162022.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0012', 1, '2026-10-10 09:24:00', 522100.00, 0.00, 31929.00, 554029.00, 4, 'Juan David Martínez'),
('VEN-2026-0013', 46, '2026-10-11 10:01:00', 380300.00, 0.00, 12400.00, 392700.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0014', 15, '2026-10-11 10:38:00', 469500.00, 0.00, 3875.00, 473375.00, 4, 'Juan David Martínez'),
('VEN-2026-0015', 27, '2026-10-12 11:15:00', 435200.00, 0.00, 11470.00, 446670.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0016', 21, '2026-10-12 11:52:00', 225000.00, 0.00, 3410.00, 228410.00, 4, 'Juan David Martínez'),
('VEN-2026-0017', 34, '2026-10-13 12:29:00', 645100.00, 0.00, 115191.00, 760291.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0018', 9, '2026-10-13 13:06:00', 237000.00, 0.00, 45030.00, 282030.00, 4, 'Juan David Martínez'),
('VEN-2026-0019', 19, '2026-10-14 13:43:00', 753200.00, 0.00, 143108.00, 896308.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0020', 49, '2026-10-14 14:20:00', 163800.00, 0.00, 31122.00, 194922.00, 4, 'Juan David Martínez'),
('VEN-2026-0021', 26, '2026-10-15 14:57:00', 829500.00, 0.00, 41475.00, 870975.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0022', 38, '2026-10-15 15:34:00', 436100.00, 0.00, 62279.00, 498379.00, 5, 'Juan David Martínez'),
('VEN-2026-0023', 17, '2026-10-15 09:11:00', 336000.00, 0.00, 16800.00, 352800.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0024', 14, '2026-10-16 09:48:00', 249000.00, 0.00, 23790.00, 272790.00, 4, 'Juan David Martínez'),
('VEN-2026-0025', 4, '2026-10-16 10:25:00', 384000.00, 0.00, 12600.00, 396600.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0026', 16, '2026-10-17 11:02:00', 811500.00, 0.00, 0.00, 811500.00, 4, 'Juan David Martínez'),
('VEN-2026-0027', 18, '2026-10-17 11:39:00', 56100.00, 0.00, 0.00, 56100.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0028', 50, '2026-10-18 12:16:00', 674200.00, 33600.00, 107814.00, 748414.00, 4, 'Juan David Martínez'),
('VEN-2026-0029', 29, '2026-10-18 12:53:00', 464200.00, 179200.00, 25718.00, 310718.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0030', 13, '2026-10-19 13:30:00', 337900.00, 80750.00, 33516.00, 290666.00, 4, 'Juan David Martínez'),
('VEN-2026-0031', 3, '2026-10-19 14:07:00', 566800.00, 110500.00, 46550.00, 502850.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0032', 28, '2026-10-20 14:44:00', 1449000.00, 326750.00, 39775.00, 1162025.00, 4, 'Juan David Martínez'),
('VEN-2026-0033', 40, '2026-10-20 15:21:00', 360000.00, 13500.00, 16650.00, 363150.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0034', 43, '2026-10-20 15:58:00', 529000.00, 176625.00, 8787.50, 361162.50, 4, 'Juan David Martínez'),
('VEN-2026-0035', 24, '2026-10-21 09:35:00', 714500.00, 42750.00, 31450.00, 703200.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0036', 2, '2026-10-21 10:12:00', 943700.00, 0.00, 137722.00, 1081422.00, 4, 'Juan David Martínez'),
('VEN-2026-0037', 20, '2026-10-22 10:49:00', 314550.00, 0.00, 7862.50, 322412.50, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0038', 37, '2026-10-22 11:26:00', 296800.00, 0.00, 9250.00, 306050.00, 4, 'Juan David Martínez'),
('VEN-2026-0039', 10, '2026-10-23 12:03:00', 111000.00, 0.00, 5550.00, 116550.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0040', 30, '2026-10-23 12:40:00', 254800.00, 0.00, 48412.00, 303212.00, 4, 'Juan David Martínez'),
('VEN-2026-0041', 42, '2026-10-24 13:17:00', 674100.00, 0.00, 26922.00, 701022.00, 5, 'Sofía Ramírez Torres'),
('VEN-2026-0042', 19, '2026-10-24 13:54:00', 140400.00, 0.00, 0.00, 140400.00, 4, 'Juan David Martínez'),
('VEN-2026-0043', 35, '2026-10-25 14:31:00', 142800.00, 71400.00, 3570.00, 74970.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0044', 36, '2026-10-25 15:08:00', 468000.00, 81900.00, 4095.00, 390195.00, 4, 'Juan David Martínez'),
('VEN-2026-0045', 6, '2026-10-25 15:45:00', 379400.00, 130200.00, 6510.00, 255710.00, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0046', 22, '2026-10-26 09:22:00', 403000.00, 201500.00, 10075.00, 211575.00, 4, 'Juan David Martínez'),
('VEN-2026-0047', 5, '2026-10-26 09:59:00', 1800550.00, 900275.00, 39523.75, 939798.75, 4, 'Sofía Ramírez Torres'),
('VEN-2026-0048', 41, '2026-10-27 10:36:00', 1888100.00, 944050.00, 46662.50, 990712.50, 3, 'Juan David Martínez'),
('VEN-2026-0049', 33, '2026-10-27 11:13:00', 667000.00, 333500.00, 13487.50, 346987.50, 3, 'Sofía Ramírez Torres'),
('VEN-2026-0050', 48, '2026-10-28 11:50:00', 178550.00, 89275.00, 3293.75, 92568.75, 2, 'Juan David Martínez'),
('VEN-2026-0051', 25, '2026-10-28 12:27:00', 108500.00, 54250.00, 2712.50, 56962.50, 2, 'Sofía Ramírez Torres'),
('VEN-2026-0052', 11, '2026-10-29 13:04:00', 112200.00, 56100.00, 0.00, 56100.00, 1, 'Juan David Martínez'),
('VEN-2026-0053', 23, '2026-10-29 13:41:00', 240700.00, 120350.00, 1937.50, 122287.50, 1, 'Sofía Ramírez Torres');

-- Detalle de cada venta. Lotes a 7 días o menos de vencer llevan 50% de descuento. Impuestos: tasas ilustrativas por categoría.
INSERT INTO detalles_venta (id_venta, id_lote, cantidad_vendida, precio_unitario, descuento_aplicado, monto_descuento, tasa_impuesto, monto_impuesto, subtotal, total_linea) VALUES
(1, 1, 44, 4200, 0.00, 0.00, 0.00, 0.00, 184800.00, 184800.00),
(1, 40, 69, 3200, 0.00, 0.00, 0.19, 41952.00, 220800.00, 262752.00),
(1, 36, 56, 4800, 0.00, 0.00, 0.00, 0.00, 268800.00, 268800.00),
(2, 1, 17.5, 4200, 0.00, 0.00, 0.00, 0.00, 73500.00, 73500.00),
(2, 40, 67, 3200, 0.00, 0.00, 0.19, 40736.00, 214400.00, 255136.00),
(3, 1, 33, 4200, 0.00, 0.00, 0.00, 0.00, 138600.00, 138600.00),
(3, 40, 16, 3200, 0.00, 0.00, 0.19, 9728.00, 51200.00, 60928.00),
(4, 40, 16.5, 3200, 0.00, 0.00, 0.19, 10032.00, 52800.00, 62832.00),
(5, 40, 5, 3200, 0.00, 0.00, 0.19, 3040.00, 16000.00, 19040.00),
(5, 38, 36, 1200, 0.00, 0.00, 0.19, 8208.00, 43200.00, 51408.00),
(6, 40, 22, 3200, 0.00, 0.00, 0.19, 13376.00, 70400.00, 83776.00),
(6, 38, 80, 1200, 0.00, 0.00, 0.19, 18240.00, 96000.00, 114240.00),
(7, 40, 27, 3200, 0.00, 0.00, 0.19, 16416.00, 86400.00, 102816.00),
(7, 38, 6.5, 1200, 0.00, 0.00, 0.19, 1482.00, 7800.00, 9282.00),
(8, 40, 38.5, 3200, 0.00, 0.00, 0.19, 23408.00, 123200.00, 146608.00),
(8, 38, 26, 1200, 0.00, 0.00, 0.19, 5928.00, 31200.00, 37128.00),
(9, 40, 17, 3200, 0.00, 0.00, 0.19, 10336.00, 54400.00, 64736.00),
(9, 38, 6.5, 1200, 0.00, 0.00, 0.19, 1482.00, 7800.00, 9282.00),
(9, 36, 38.5, 4800, 0.00, 0.00, 0.00, 0.00, 184800.00, 184800.00),
(10, 23, 27.5, 6200, 0.00, 0.00, 0.05, 8525.00, 170500.00, 179025.00),
(10, 40, 34, 3200, 0.00, 0.00, 0.19, 20672.00, 108800.00, 129472.00),
(11, 23, 5, 6200, 0.00, 0.00, 0.05, 1550.00, 31000.00, 32550.00),
(11, 40, 34, 3200, 0.00, 0.00, 0.19, 20672.00, 108800.00, 129472.00),
(12, 23, 77.5, 6200, 0.00, 0.00, 0.05, 24025.00, 480500.00, 504525.00),
(12, 40, 13, 3200, 0.00, 0.00, 0.19, 7904.00, 41600.00, 49504.00),
(13, 23, 40, 6200, 0.00, 0.00, 0.05, 12400.00, 248000.00, 260400.00),
(13, 8, 13.5, 9800, 0.00, 0.00, 0.00, 0.00, 132300.00, 132300.00),
(14, 23, 12.5, 6200, 0.00, 0.00, 0.05, 3875.00, 77500.00, 81375.00),
(14, 8, 40, 9800, 0.00, 0.00, 0.00, 0.00, 392000.00, 392000.00),
(15, 23, 37, 6200, 0.00, 0.00, 0.05, 11470.00, 229400.00, 240870.00),
(15, 8, 21, 9800, 0.00, 0.00, 0.00, 0.00, 205800.00, 205800.00),
(16, 23, 11, 6200, 0.00, 0.00, 0.05, 3410.00, 68200.00, 71610.00),
(16, 8, 16, 9800, 0.00, 0.00, 0.00, 0.00, 156800.00, 156800.00),
(17, 23, 8.5, 6200, 0.00, 0.00, 0.05, 2635.00, 52700.00, 55335.00),
(17, 42, 58, 9800, 0.00, 0.00, 0.19, 107996.00, 568400.00, 676396.00),
(17, 40, 7.5, 3200, 0.00, 0.00, 0.19, 4560.00, 24000.00, 28560.00),
(18, 42, 21, 9800, 0.00, 0.00, 0.19, 39102.00, 205800.00, 244902.00),
(18, 40, 6, 3200, 0.00, 0.00, 0.19, 3648.00, 19200.00, 22848.00),
(18, 38, 10, 1200, 0.00, 0.00, 0.19, 2280.00, 12000.00, 14280.00),
(19, 42, 70, 9800, 0.00, 0.00, 0.19, 130340.00, 686000.00, 816340.00),
(19, 38, 56, 1200, 0.00, 0.00, 0.19, 12768.00, 67200.00, 79968.00),
(20, 42, 15, 9800, 0.00, 0.00, 0.19, 27930.00, 147000.00, 174930.00),
(20, 38, 14, 1200, 0.00, 0.00, 0.19, 3192.00, 16800.00, 19992.00),
(21, 31, 39.5, 21000, 0.00, 0.00, 0.05, 41475.00, 829500.00, 870975.00),
(22, 31, 7, 21000, 0.00, 0.00, 0.05, 7350.00, 147000.00, 154350.00),
(22, 42, 29.5, 9800, 0.00, 0.00, 0.19, 54929.00, 289100.00, 344029.00),
(23, 31, 16, 21000, 0.00, 0.00, 0.05, 16800.00, 336000.00, 352800.00),
(24, 31, 8, 21000, 0.00, 0.00, 0.05, 8400.00, 168000.00, 176400.00),
(24, 38, 67.5, 1200, 0.00, 0.00, 0.19, 15390.00, 81000.00, 96390.00),
(25, 31, 12, 21000, 0.00, 0.00, 0.05, 12600.00, 252000.00, 264600.00),
(25, 36, 27.5, 4800, 0.00, 0.00, 0.00, 0.00, 132000.00, 132000.00),
(26, 13, 45.5, 2200, 0.00, 0.00, 0.00, 0.00, 100100.00, 100100.00),
(26, 36, 64.5, 4800, 0.00, 0.00, 0.00, 0.00, 309600.00, 309600.00),
(26, 37, 49, 8200, 0.00, 0.00, 0.00, 0.00, 401800.00, 401800.00),
(27, 13, 25.5, 2200, 0.00, 0.00, 0.00, 0.00, 56100.00, 56100.00),
(28, 48, 12, 5600, 0.50, 33600.00, 0.05, 1680.00, 67200.00, 35280.00),
(28, 13, 22, 2200, 0.00, 0.00, 0.00, 0.00, 48400.00, 48400.00),
(28, 42, 57, 9800, 0.00, 0.00, 0.19, 106134.00, 558600.00, 664734.00),
(29, 48, 64, 5600, 0.50, 179200.00, 0.05, 8960.00, 358400.00, 188160.00),
(29, 13, 8, 2200, 0.00, 0.00, 0.00, 0.00, 17600.00, 17600.00),
(29, 42, 9, 9800, 0.00, 0.00, 0.19, 16758.00, 88200.00, 104958.00),
(30, 9, 19, 8500, 0.50, 80750.00, 0.00, 0.00, 161500.00, 80750.00),
(30, 42, 18, 9800, 0.00, 0.00, 0.19, 33516.00, 176400.00, 209916.00),
(31, 9, 26, 8500, 0.50, 110500.00, 0.00, 0.00, 221000.00, 110500.00),
(31, 42, 25, 9800, 0.00, 0.00, 0.19, 46550.00, 245000.00, 291550.00),
(31, 36, 21, 4800, 0.00, 0.00, 0.00, 0.00, 100800.00, 100800.00),
(32, 15, 13, 4500, 0.50, 29250.00, 0.00, 0.00, 58500.00, 29250.00),
(32, 9, 70, 8500, 0.50, 297500.00, 0.00, 0.00, 595000.00, 297500.00),
(32, 22, 43, 18500, 0.00, 0.00, 0.05, 39775.00, 795500.00, 835275.00),
(33, 15, 6, 4500, 0.50, 13500.00, 0.00, 0.00, 27000.00, 13500.00),
(33, 22, 18, 18500, 0.00, 0.00, 0.05, 16650.00, 333000.00, 349650.00),
(34, 15, 78.5, 4500, 0.50, 176625.00, 0.00, 0.00, 353250.00, 176625.00),
(34, 22, 9.5, 18500, 0.00, 0.00, 0.05, 8787.50, 175750.00, 184537.50),
(35, 15, 19, 4500, 0.50, 42750.00, 0.00, 0.00, 85500.00, 42750.00),
(35, 22, 34, 18500, 0.00, 0.00, 0.05, 31450.00, 629000.00, 660450.00),
(36, 22, 11, 18500, 0.00, 0.00, 0.05, 10175.00, 203500.00, 213675.00),
(36, 14, 26.5, 2600, 0.00, 0.00, 0.00, 0.00, 68900.00, 68900.00),
(36, 42, 68.5, 9800, 0.00, 0.00, 0.19, 127547.00, 671300.00, 798847.00),
(37, 22, 8.5, 18500, 0.00, 0.00, 0.05, 7862.50, 157250.00, 165112.50),
(37, 14, 60.5, 2600, 0.00, 0.00, 0.00, 0.00, 157300.00, 157300.00),
(38, 22, 10, 18500, 0.00, 0.00, 0.05, 9250.00, 185000.00, 194250.00),
(38, 14, 43, 2600, 0.00, 0.00, 0.00, 0.00, 111800.00, 111800.00),
(39, 22, 6, 18500, 0.00, 0.00, 0.05, 5550.00, 111000.00, 116550.00),
(40, 42, 26, 9800, 0.00, 0.00, 0.19, 48412.00, 254800.00, 303212.00),
(41, 10, 38.5, 7800, 0.00, 0.00, 0.00, 0.00, 300300.00, 300300.00),
(41, 30, 18, 17500, 0.00, 0.00, 0.05, 15750.00, 315000.00, 330750.00),
(41, 42, 6, 9800, 0.00, 0.00, 0.19, 11172.00, 58800.00, 69972.00),
(42, 10, 18, 7800, 0.00, 0.00, 0.00, 0.00, 140400.00, 140400.00),
(43, 49, 34, 4200, 0.50, 71400.00, 0.05, 3570.00, 142800.00, 74970.00),
(44, 49, 39, 4200, 0.50, 81900.00, 0.05, 4095.00, 163800.00, 85995.00),
(44, 10, 39, 7800, 0.00, 0.00, 0.00, 0.00, 304200.00, 304200.00),
(45, 49, 62, 4200, 0.50, 130200.00, 0.05, 6510.00, 260400.00, 136710.00),
(45, 11, 35, 3400, 0.00, 0.00, 0.00, 0.00, 119000.00, 119000.00),
(46, 29, 26, 15500, 0.50, 201500.00, 0.05, 10075.00, 403000.00, 211575.00),
(47, 29, 80.5, 15500, 0.50, 623875.00, 0.05, 31193.75, 1247750.00, 655068.75),
(47, 26, 34, 9800, 0.50, 166600.00, 0.05, 8330.00, 333200.00, 174930.00),
(47, 6, 61, 3600, 0.50, 109800.00, 0.00, 0.00, 219600.00, 109800.00),
(48, 6, 6, 3600, 0.50, 10800.00, 0.00, 0.00, 21600.00, 10800.00),
(48, 29, 73, 15500, 0.50, 565750.00, 0.05, 28287.50, 1131500.00, 594037.50),
(48, 26, 75, 9800, 0.50, 367500.00, 0.05, 18375.00, 735000.00, 385875.00),
(49, 29, 19, 15500, 0.50, 147250.00, 0.05, 7362.50, 294500.00, 154612.50),
(49, 26, 25, 9800, 0.50, 122500.00, 0.05, 6125.00, 245000.00, 128625.00),
(49, 11, 37.5, 3400, 0.50, 63750.00, 0.00, 0.00, 127500.00, 63750.00),
(50, 10, 6, 7800, 0.50, 23400.00, 0.00, 0.00, 46800.00, 23400.00),
(50, 29, 8.5, 15500, 0.50, 65875.00, 0.05, 3293.75, 131750.00, 69168.75),
(51, 29, 7, 15500, 0.50, 54250.00, 0.05, 2712.50, 108500.00, 56962.50),
(52, 11, 33, 3400, 0.50, 56100.00, 0.00, 0.00, 112200.00, 56100.00),
(53, 29, 5, 15500, 0.50, 38750.00, 0.05, 1937.50, 77500.00, 40687.50),
(53, 11, 48, 3400, 0.50, 81600.00, 0.00, 0.00, 163200.00, 81600.00);

-- 50 facturas electrónicas simuladas (una por venta confirmada). El CUFE es un SHA-384 simulado de 96 caracteres.
-- enlace_qr guarda el texto del QR marcado como SIMULACION ACADEMICA (no apunta a la DIAN), igual que las facturas que genera el ERP.
INSERT INTO facturas (id_venta, numero_factura, cufe, enlace_qr, fecha_emision, subtotal, total_descuento, monto_impuesto, monto_total) VALUES
(1, 'FAC-2026-0001', '0a56c5abac7c613e923085d0d2c7ea94f83889ecac3985c0e98ed1c47cd60ac3a9cb40e642aef89f08e918dcfaddb46a', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0001|2026-10-06T09:40:00|NIT 900123456-7|CLIENTE 800193344-8|TOTAL 716352.00|CUFE 0a56c5abac7c613e923085d0d2c7ea94f83889ecac3985c0e98ed1c47cd60ac3a9cb40e642aef89f08e918dcfaddb46a', '2026-10-06 09:40:00', 674400.00, 0.00, 41952.00, 716352.00),
(2, 'FAC-2026-0002', '08616125d3a272a4fea549610a9ad9522162325424dd6ca3699d9b31f2c59c776228c542543c96785d8f5f84a3ec6964', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0002|2026-10-06T10:17:00|NIT 900123456-7|CLIENTE 800120419-9|TOTAL 328636.00|CUFE 08616125d3a272a4fea549610a9ad9522162325424dd6ca3699d9b31f2c59c776228c542543c96785d8f5f84a3ec6964', '2026-10-06 10:17:00', 287900.00, 0.00, 40736.00, 328636.00),
(3, 'FAC-2026-0003', '53d402ea7806103364653df3d4b8acafd0ea8dc492ff789e48fa6c7da913a3df8446c46b15c161be2443678f1c3c7af4', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0003|2026-10-06T10:54:00|NIT 900123456-7|CLIENTE 800228348-1|TOTAL 199528.00|CUFE 53d402ea7806103364653df3d4b8acafd0ea8dc492ff789e48fa6c7da913a3df8446c46b15c161be2443678f1c3c7af4', '2026-10-06 10:54:00', 189800.00, 0.00, 9728.00, 199528.00),
(4, 'FAC-2026-0004', 'ceef35bbc455022f609e9a0e0ef58ac94da128963f05062a6987de52c3ff87f115b502c050e1964c5a8626d31c5f9de5', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0004|2026-10-07T11:31:00|NIT 900123456-7|CLIENTE 800132087-9|TOTAL 62832.00|CUFE ceef35bbc455022f609e9a0e0ef58ac94da128963f05062a6987de52c3ff87f115b502c050e1964c5a8626d31c5f9de5', '2026-10-07 11:31:00', 52800.00, 0.00, 10032.00, 62832.00),
(5, 'FAC-2026-0005', '343435e622766adcaa23279bb0e4c0354a1a8a381f78f1e826b98130c20b9e36233da1639d42fc48e9c4fb09c4c86db5', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0005|2026-10-07T12:08:00|NIT 900123456-7|CLIENTE 800123336-1|TOTAL 70448.00|CUFE 343435e622766adcaa23279bb0e4c0354a1a8a381f78f1e826b98130c20b9e36233da1639d42fc48e9c4fb09c4c86db5', '2026-10-07 12:08:00', 59200.00, 0.00, 11248.00, 70448.00),
(6, 'FAC-2026-0006', '39b19ed9a64044bfb16c4a70b81d130a2dd0a9bfb2683fc9284a61726075d28c9823a0aecfba7337c5bf53f57fa46337', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0006|2026-10-08T12:45:00|NIT 900123456-7|CLIENTE 800237099-9|TOTAL 198016.00|CUFE 39b19ed9a64044bfb16c4a70b81d130a2dd0a9bfb2683fc9284a61726075d28c9823a0aecfba7337c5bf53f57fa46337', '2026-10-08 12:45:00', 166400.00, 0.00, 31616.00, 198016.00),
(8, 'FAC-2026-0007', '0668eebe88eb819558b6aac5d3df26ad0846648b04a8116a9735209fc66dfac9332da82f6ba7e2c87258286d78ed9ecc', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0007|2026-10-09T13:59:00|NIT 900123456-7|CLIENTE 52004532|TOTAL 183736.00|CUFE 0668eebe88eb819558b6aac5d3df26ad0846648b04a8116a9735209fc66dfac9332da82f6ba7e2c87258286d78ed9ecc', '2026-10-09 13:59:00', 154400.00, 0.00, 29336.00, 183736.00),
(9, 'FAC-2026-0008', '9aa91037657c94a050fdc2eb4fb5070d849284b3564497f1b9b3b015e0e13ca7644da802cab5c8a0dff2eb4304043fd2', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0008|2026-10-09T14:36:00|NIT 900123456-7|CLIENTE 53595041|TOTAL 258818.00|CUFE 9aa91037657c94a050fdc2eb4fb5070d849284b3564497f1b9b3b015e0e13ca7644da802cab5c8a0dff2eb4304043fd2', '2026-10-09 14:36:00', 247000.00, 0.00, 11818.00, 258818.00),
(10, 'FAC-2026-0009', '2f3d829aefcf0c56d5bc9ca151076ae8afd53faa00245f627f247b07d06952fa1838e4357e408e43d8ff26e394c478d0', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0009|2026-10-10T15:13:00|NIT 900123456-7|CLIENTE 51251133|TOTAL 308497.00|CUFE 2f3d829aefcf0c56d5bc9ca151076ae8afd53faa00245f627f247b07d06952fa1838e4357e408e43d8ff26e394c478d0', '2026-10-10 15:13:00', 279300.00, 0.00, 29197.00, 308497.00),
(11, 'FAC-2026-0010', 'a728d82584c9fffbfcd73ab41ee10b93dfb2fe72aa05a3d4d6d89cc94c629e397ece5aaeb7ff121e9d94e3a6de17275e', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0010|2026-10-10T15:50:00|NIT 900123456-7|CLIENTE 54264729|TOTAL 162022.00|CUFE a728d82584c9fffbfcd73ab41ee10b93dfb2fe72aa05a3d4d6d89cc94c629e397ece5aaeb7ff121e9d94e3a6de17275e', '2026-10-10 15:50:00', 139800.00, 0.00, 22222.00, 162022.00),
(12, 'FAC-2026-0011', 'a8f3dd442dde065f09fe0b5a418269353a97dd6702ea8cd5c2fd7c12251b0167127f7a3c9c0543f9bf0fa274e35299fa', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0011|2026-10-10T09:27:00|NIT 900123456-7|CLIENTE 800102917-9|TOTAL 554029.00|CUFE a8f3dd442dde065f09fe0b5a418269353a97dd6702ea8cd5c2fd7c12251b0167127f7a3c9c0543f9bf0fa274e35299fa', '2026-10-10 09:27:00', 522100.00, 0.00, 31929.00, 554029.00),
(13, 'FAC-2026-0012', '480151a3d4235868655fa8c159c664d6c8103755c97ea6ea9e8e02c1993b2028f4da9780b5c05b608e5a7c7b703d2684', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0012|2026-10-11T10:04:00|NIT 900123456-7|CLIENTE 800234182-9|TOTAL 392700.00|CUFE 480151a3d4235868655fa8c159c664d6c8103755c97ea6ea9e8e02c1993b2028f4da9780b5c05b608e5a7c7b703d2684', '2026-10-11 10:04:00', 380300.00, 0.00, 12400.00, 392700.00),
(14, 'FAC-2026-0013', 'b01a7a6ed3ae5453a169f7126f433e76c6643f38950d2a662c99d6e02fcd59c723184bd2306dd2e747e85c3021349e27', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0013|2026-10-11T10:41:00|NIT 900123456-7|CLIENTE 800143755-8|TOTAL 473375.00|CUFE b01a7a6ed3ae5453a169f7126f433e76c6643f38950d2a662c99d6e02fcd59c723184bd2306dd2e747e85c3021349e27', '2026-10-11 10:41:00', 469500.00, 0.00, 3875.00, 473375.00),
(15, 'FAC-2026-0014', 'ddfc87963ff23785d7693f804b1485cbf09ceeae39995a2ce6aa52a10b378bc8544ca2ef38ee1f1ab6f68c50a5e70046', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0014|2026-10-12T11:18:00|NIT 900123456-7|CLIENTE 53260197|TOTAL 446670.00|CUFE ddfc87963ff23785d7693f804b1485cbf09ceeae39995a2ce6aa52a10b378bc8544ca2ef38ee1f1ab6f68c50a5e70046', '2026-10-12 11:18:00', 435200.00, 0.00, 11470.00, 446670.00),
(16, 'FAC-2026-0015', 'c52a837519bff0e77f9360d893e113fbe44ec747c5854b0d3497bf29301df16d471264a418f3804d80bf4161a39de7a5', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0015|2026-10-12T11:55:00|NIT 900123456-7|CLIENTE 52757931|TOTAL 228410.00|CUFE c52a837519bff0e77f9360d893e113fbe44ec747c5854b0d3497bf29301df16d471264a418f3804d80bf4161a39de7a5', '2026-10-12 11:55:00', 225000.00, 0.00, 3410.00, 228410.00),
(17, 'FAC-2026-0016', '47b95aa6a89dbeb9b061ce6c40dd71cb3b250c1b0729b232a8c833a1cb54ce97949d1b20c6d6f4098969f962ec512e8e', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0016|2026-10-13T12:32:00|NIT 900123456-7|CLIENTE 800199178-9|TOTAL 760291.00|CUFE 47b95aa6a89dbeb9b061ce6c40dd71cb3b250c1b0729b232a8c833a1cb54ce97949d1b20c6d6f4098969f962ec512e8e', '2026-10-13 12:32:00', 645100.00, 0.00, 115191.00, 760291.00),
(18, 'FAC-2026-0017', '6f4cb718ac78d9d879f595e1caeaf5d1d1176a6f742f160a1c12298d52818020bdda47a99563003499c90a18c46fd809', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0017|2026-10-13T13:09:00|NIT 900123456-7|CLIENTE 51753399|TOTAL 282030.00|CUFE 6f4cb718ac78d9d879f595e1caeaf5d1d1176a6f742f160a1c12298d52818020bdda47a99563003499c90a18c46fd809', '2026-10-13 13:09:00', 237000.00, 0.00, 45030.00, 282030.00),
(19, 'FAC-2026-0018', '940d711d5c5d22c966d5c4ec976082a629e5d751cba1a85df74ae9cf8609c55e85566b8fccbcf7873f23d4006222d162', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0018|2026-10-14T13:46:00|NIT 900123456-7|CLIENTE 800155423-1|TOTAL 896308.00|CUFE 940d711d5c5d22c966d5c4ec976082a629e5d751cba1a85df74ae9cf8609c55e85566b8fccbcf7873f23d4006222d162', '2026-10-14 13:46:00', 753200.00, 0.00, 143108.00, 896308.00),
(20, 'FAC-2026-0019', '37db4caffbd5be7b1e2fce646ad0c69847f410165872033d69b9921a450bb6c5ffb2e133d71ad01fa76800f2a3e5660b', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0019|2026-10-14T14:23:00|NIT 900123456-7|CLIENTE 55101839|TOTAL 194922.00|CUFE 37db4caffbd5be7b1e2fce646ad0c69847f410165872033d69b9921a450bb6c5ffb2e133d71ad01fa76800f2a3e5660b', '2026-10-14 14:23:00', 163800.00, 0.00, 31122.00, 194922.00),
(21, 'FAC-2026-0020', '0dc681e4b157808791b39bcfee3ed9974f233c2795419c703a1e104b9a5f2cfb5c75253682429b36374df15ebbed6ac6', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0020|2026-10-15T15:00:00|NIT 900123456-7|CLIENTE 800175842-8|TOTAL 870975.00|CUFE 0dc681e4b157808791b39bcfee3ed9974f233c2795419c703a1e104b9a5f2cfb5c75253682429b36374df15ebbed6ac6', '2026-10-15 15:00:00', 829500.00, 0.00, 41475.00, 870975.00),
(23, 'FAC-2026-0021', '48f902c4ee30cabfe3210d4b3c5ef95fc91df7945d934f2d3b947bb190dd6cd94034926488096decbb5a16d230467ee5', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0021|2026-10-15T09:14:00|NIT 900123456-7|CLIENTE 800149589-9|TOTAL 352800.00|CUFE 48f902c4ee30cabfe3210d4b3c5ef95fc91df7945d934f2d3b947bb190dd6cd94034926488096decbb5a16d230467ee5', '2026-10-15 09:14:00', 336000.00, 0.00, 16800.00, 352800.00),
(24, 'FAC-2026-0022', '047a6581626f5a8de9a372202fdcf59cdc1a3c9189bcd8f5faccb13d4af8e5507f9c3ba4a6deb721be0b41b3d9371ce7', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0022|2026-10-16T09:51:00|NIT 900123456-7|CLIENTE 800140838-7|TOTAL 272790.00|CUFE 047a6581626f5a8de9a372202fdcf59cdc1a3c9189bcd8f5faccb13d4af8e5507f9c3ba4a6deb721be0b41b3d9371ce7', '2026-10-16 09:51:00', 249000.00, 0.00, 23790.00, 272790.00),
(25, 'FAC-2026-0023', 'a804aa7f5a7f6525ee96bd6ab031d278a9dbd951bb81db2b54c59e24e7bc72da7885aab4587ff2fd7ddf82687e985afc', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0023|2026-10-16T10:28:00|NIT 900123456-7|CLIENTE 51334844|TOTAL 396600.00|CUFE a804aa7f5a7f6525ee96bd6ab031d278a9dbd951bb81db2b54c59e24e7bc72da7885aab4587ff2fd7ddf82687e985afc', '2026-10-16 10:28:00', 384000.00, 0.00, 12600.00, 396600.00),
(26, 'FAC-2026-0024', 'e764eae13b0a1d55580f3c50c1e24285513e8bc9976b588f06ddb67382fc03c3d235c50202cf0881fc19d7494e4b335b', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0024|2026-10-17T11:05:00|NIT 900123456-7|CLIENTE 800146672-9|TOTAL 811500.00|CUFE e764eae13b0a1d55580f3c50c1e24285513e8bc9976b588f06ddb67382fc03c3d235c50202cf0881fc19d7494e4b335b', '2026-10-17 11:05:00', 811500.00, 0.00, 0.00, 811500.00),
(27, 'FAC-2026-0025', '6beb39a3338e9b5a1a4f3fe01d2805a9d57435dacf8ff7f4cb49506fd8a48320bd4bcacedfcdd5928dd4702fe1dbc696', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0025|2026-10-17T11:42:00|NIT 900123456-7|CLIENTE 52506798|TOTAL 56100.00|CUFE 6beb39a3338e9b5a1a4f3fe01d2805a9d57435dacf8ff7f4cb49506fd8a48320bd4bcacedfcdd5928dd4702fe1dbc696', '2026-10-17 11:42:00', 56100.00, 0.00, 0.00, 56100.00),
(28, 'FAC-2026-0026', '8ac2384d17d6f54801d16f7fee28e6c928b7cb7cd2c527e9c2cc0a2e32e3a09ed41d44ae9c86aff25139c8b91886d531', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0026|2026-10-18T12:19:00|NIT 900123456-7|CLIENTE 800245850-8|TOTAL 748414.00|CUFE 8ac2384d17d6f54801d16f7fee28e6c928b7cb7cd2c527e9c2cc0a2e32e3a09ed41d44ae9c86aff25139c8b91886d531', '2026-10-18 12:19:00', 674200.00, 33600.00, 107814.00, 748414.00),
(29, 'FAC-2026-0027', '29af093a2d819911c3c38637ba3218d4443103f03d4c89071c60e4ec5297b615e61cbbdc9c249fdec6ee2a7870065db8', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0027|2026-10-18T12:56:00|NIT 900123456-7|CLIENTE 800184593-7|TOTAL 310718.00|CUFE 29af093a2d819911c3c38637ba3218d4443103f03d4c89071c60e4ec5297b615e61cbbdc9c249fdec6ee2a7870065db8', '2026-10-18 12:56:00', 464200.00, 179200.00, 25718.00, 310718.00),
(30, 'FAC-2026-0028', '518ae8be4d6d4785b9ed65d729a964d373fd7b1367ab507e1329d5e2f7eafa6188cdeecf7638c4afe46716aae8387a8a', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0028|2026-10-19T13:33:00|NIT 900123456-7|CLIENTE 52088243|TOTAL 290666.00|CUFE 518ae8be4d6d4785b9ed65d729a964d373fd7b1367ab507e1329d5e2f7eafa6188cdeecf7638c4afe46716aae8387a8a', '2026-10-19 13:33:00', 337900.00, 80750.00, 33516.00, 290666.00),
(31, 'FAC-2026-0029', 'b7ed714d8908deba5613d146031952a4ade4204d7787cfd63d6c96d4caecfc0e8677b592c729ab4be5736df10658a777', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0029|2026-10-19T14:10:00|NIT 900123456-7|CLIENTE 51251133|TOTAL 502850.00|CUFE b7ed714d8908deba5613d146031952a4ade4204d7787cfd63d6c96d4caecfc0e8677b592c729ab4be5736df10658a777', '2026-10-19 14:10:00', 566800.00, 110500.00, 46550.00, 502850.00),
(32, 'FAC-2026-0030', '33c4b18d71fe37b06278e3490c03c8e8442f8dda89b21e08805c56962608731f187c16f3b7bdabcf9da722c7b4aa2499', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0030|2026-10-20T14:47:00|NIT 900123456-7|CLIENTE 800181676-6|TOTAL 1162025.00|CUFE 33c4b18d71fe37b06278e3490c03c8e8442f8dda89b21e08805c56962608731f187c16f3b7bdabcf9da722c7b4aa2499', '2026-10-20 14:47:00', 1449000.00, 326750.00, 39775.00, 1162025.00),
(33, 'FAC-2026-0031', 'c2af353b39d63ec189e5d20d41e661ed3b7b21e431a6dfa7d3907426eae1f4f04834bfb8e64035f815f530351dc854b6', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0031|2026-10-20T15:24:00|NIT 900123456-7|CLIENTE 54348440|TOTAL 363150.00|CUFE c2af353b39d63ec189e5d20d41e661ed3b7b21e431a6dfa7d3907426eae1f4f04834bfb8e64035f815f530351dc854b6', '2026-10-20 15:24:00', 360000.00, 13500.00, 16650.00, 363150.00),
(34, 'FAC-2026-0032', '7dd24113058e547d99fc6077014dac502e0dbc47e11ba29a96a03ee8190498706f412d4c04da690f1bbeabe038b6c5ed', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0032|2026-10-20T16:01:00|NIT 900123456-7|CLIENTE 800225431-1|TOTAL 361162.50|CUFE 7dd24113058e547d99fc6077014dac502e0dbc47e11ba29a96a03ee8190498706f412d4c04da690f1bbeabe038b6c5ed', '2026-10-20 16:01:00', 529000.00, 176625.00, 8787.50, 361162.50),
(35, 'FAC-2026-0033', 'c348b1b957c02f21571a9afb5d8dd2db4d72b2e4b1168557b29db9be21e3cc0798b59edb6d3ed65361c5ff173b133129', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0033|2026-10-21T09:38:00|NIT 900123456-7|CLIENTE 800170008-9|TOTAL 703200.00|CUFE c348b1b957c02f21571a9afb5d8dd2db4d72b2e4b1168557b29db9be21e3cc0798b59edb6d3ed65361c5ff173b133129', '2026-10-21 09:38:00', 714500.00, 42750.00, 31450.00, 703200.00),
(36, 'FAC-2026-0034', 'ea13ccac08b4a70f94e745e0b8464e9b01955bc5e84a6ee8a1416b7db591eaca3cb82e5da8950a0bb75741c8bfd44d36', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0034|2026-10-21T10:15:00|NIT 900123456-7|CLIENTE 800105834-1|TOTAL 1081422.00|CUFE ea13ccac08b4a70f94e745e0b8464e9b01955bc5e84a6ee8a1416b7db591eaca3cb82e5da8950a0bb75741c8bfd44d36', '2026-10-21 10:15:00', 943700.00, 0.00, 137722.00, 1081422.00),
(37, 'FAC-2026-0035', '90c533e930beb4cd8afc326b4ce0c9e1aa36c6df05117889d890665c7940764923c6da504656ab24e5eaf9ad7d0edbbb', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0035|2026-10-22T10:52:00|NIT 900123456-7|CLIENTE 800158340-0|TOTAL 322412.50|CUFE 90c533e930beb4cd8afc326b4ce0c9e1aa36c6df05117889d890665c7940764923c6da504656ab24e5eaf9ad7d0edbbb', '2026-10-22 10:52:00', 314550.00, 0.00, 7862.50, 322412.50),
(38, 'FAC-2026-0036', 'ba6e4bb7fca759e70abee69480a1300bc0451a5312308e673fd35210854713eb1646676ffe0355cf888023f716a9f2d0', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0036|2026-10-22T11:29:00|NIT 900123456-7|CLIENTE 800207929-9|TOTAL 306050.00|CUFE ba6e4bb7fca759e70abee69480a1300bc0451a5312308e673fd35210854713eb1646676ffe0355cf888023f716a9f2d0', '2026-10-22 11:29:00', 296800.00, 0.00, 9250.00, 306050.00),
(39, 'FAC-2026-0037', '63ec9502f27e974b24180afde9297c6b100582362a5b3d217970ed6f761cc3dd05f1302b377524a44ea7ab4e1cccf962', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0037|2026-10-23T12:06:00|NIT 900123456-7|CLIENTE 800129170-1|TOTAL 116550.00|CUFE 63ec9502f27e974b24180afde9297c6b100582362a5b3d217970ed6f761cc3dd05f1302b377524a44ea7ab4e1cccf962', '2026-10-23 12:06:00', 111000.00, 0.00, 5550.00, 116550.00),
(40, 'FAC-2026-0038', 'e7f26447b295d5567053a4af80ac4a8150bd76ac07abd1a97cdc63d03a61a674b39914136225223fdda1ef5c8d02c0f9', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0038|2026-10-23T12:43:00|NIT 900123456-7|CLIENTE 53511330|TOTAL 303212.00|CUFE e7f26447b295d5567053a4af80ac4a8150bd76ac07abd1a97cdc63d03a61a674b39914136225223fdda1ef5c8d02c0f9', '2026-10-23 12:43:00', 254800.00, 0.00, 48412.00, 303212.00),
(42, 'FAC-2026-0039', '5d0397a0cd6336e6360cdbc651736f4bd7f3c3bbd30d1b164d2622e7b409a54c94e88f4b8cb3a1d2c225a4796ef6b4e1', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0039|2026-10-24T13:57:00|NIT 900123456-7|CLIENTE 800155423-1|TOTAL 140400.00|CUFE 5d0397a0cd6336e6360cdbc651736f4bd7f3c3bbd30d1b164d2622e7b409a54c94e88f4b8cb3a1d2c225a4796ef6b4e1', '2026-10-24 13:57:00', 140400.00, 0.00, 0.00, 140400.00),
(43, 'FAC-2026-0040', 'e892ee2cda51c19b755bd59c6f2d2e4b4b64b6d10befd5777baa0407bc947453a3fa216fff4605c7b539c1a96c4fe4d7', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0040|2026-10-25T14:34:00|NIT 900123456-7|CLIENTE 800202095-9|TOTAL 74970.00|CUFE e892ee2cda51c19b755bd59c6f2d2e4b4b64b6d10befd5777baa0407bc947453a3fa216fff4605c7b539c1a96c4fe4d7', '2026-10-25 14:34:00', 142800.00, 71400.00, 3570.00, 74970.00),
(44, 'FAC-2026-0041', '294a2abc775dcbde69da7a5e857066a92fa306d45ea7d4a2963c1680cda92b50f626cf959aa112fef581de27ee3fde53', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0041|2026-10-25T15:11:00|NIT 900123456-7|CLIENTE 54013596|TOTAL 390195.00|CUFE 294a2abc775dcbde69da7a5e857066a92fa306d45ea7d4a2963c1680cda92b50f626cf959aa112fef581de27ee3fde53', '2026-10-25 15:11:00', 468000.00, 81900.00, 4095.00, 390195.00),
(45, 'FAC-2026-0042', '2bc55b8ab4639f6720e692da5b5fca1cf29c4c0f3c8b08f1295f820c49bb9cf0180faa63aee9f5cf10b7c5e68fff6eeb', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0042|2026-10-25T15:48:00|NIT 900123456-7|CLIENTE 800117502-1|TOTAL 255710.00|CUFE 2bc55b8ab4639f6720e692da5b5fca1cf29c4c0f3c8b08f1295f820c49bb9cf0180faa63aee9f5cf10b7c5e68fff6eeb', '2026-10-25 15:48:00', 379400.00, 130200.00, 6510.00, 255710.00),
(46, 'FAC-2026-0043', '7ead5007dc2773c7482ae2eafbcfc870c04f5d6a399858112b4b8b6703a1bef1301b9fd731dd607c6bf4b918614cb4e3', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0043|2026-10-26T09:25:00|NIT 900123456-7|CLIENTE 52841642|TOTAL 211575.00|CUFE 7ead5007dc2773c7482ae2eafbcfc870c04f5d6a399858112b4b8b6703a1bef1301b9fd731dd607c6bf4b918614cb4e3', '2026-10-26 09:25:00', 403000.00, 201500.00, 10075.00, 211575.00),
(47, 'FAC-2026-0044', 'e7eacfd76d4e411fb829a44d62cbec9f1673959db2d89fa8b48de654f527ba252c8d0983a2d991528744ca80b3c006fa', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0044|2026-10-26T10:02:00|NIT 900123456-7|CLIENTE 800114585-9|TOTAL 939798.75|CUFE e7eacfd76d4e411fb829a44d62cbec9f1673959db2d89fa8b48de654f527ba252c8d0983a2d991528744ca80b3c006fa', '2026-10-26 10:02:00', 1800550.00, 900275.00, 39523.75, 939798.75),
(48, 'FAC-2026-0045', 'f29ca22fcc64e999677f787c1a8ec20b0ac465fd5f0a089aa7ae3a7854ab9f9a4e1769dbe2d300d4849e709392ff1992', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0045|2026-10-27T10:39:00|NIT 900123456-7|CLIENTE 800219597-9|TOTAL 990712.50|CUFE f29ca22fcc64e999677f787c1a8ec20b0ac465fd5f0a089aa7ae3a7854ab9f9a4e1769dbe2d300d4849e709392ff1992', '2026-10-27 10:39:00', 1888100.00, 944050.00, 46662.50, 990712.50),
(49, 'FAC-2026-0046', '7c17f280014f2526a30de813568533b276c62daaf2fe4af3ebbbe87bec0f30ae293ee542f213971354d9ea96a7eb4682', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0046|2026-10-27T11:16:00|NIT 900123456-7|CLIENTE 800196261-9|TOTAL 346987.50|CUFE 7c17f280014f2526a30de813568533b276c62daaf2fe4af3ebbbe87bec0f30ae293ee542f213971354d9ea96a7eb4682', '2026-10-27 11:16:00', 667000.00, 333500.00, 13487.50, 346987.50),
(50, 'FAC-2026-0047', '4b7bd0dc23078f4cd998352103b71610c68c4bfbd63593ac35e1182661032ecb262835faf8b452825e1536ee506e59ec', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0047|2026-10-28T11:53:00|NIT 900123456-7|CLIENTE 55018128|TOTAL 92568.75|CUFE 4b7bd0dc23078f4cd998352103b71610c68c4bfbd63593ac35e1182661032ecb262835faf8b452825e1536ee506e59ec', '2026-10-28 11:53:00', 178550.00, 89275.00, 3293.75, 92568.75),
(51, 'FAC-2026-0048', '6a5427cddab56e90fab1e00e96f796f9908763270953b4cdbe26a6507b70f7b7ab5cf4bdf771d27bcfe6fe392c7ad4e8', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0048|2026-10-28T12:30:00|NIT 900123456-7|CLIENTE 800172925-7|TOTAL 56962.50|CUFE 6a5427cddab56e90fab1e00e96f796f9908763270953b4cdbe26a6507b70f7b7ab5cf4bdf771d27bcfe6fe392c7ad4e8', '2026-10-28 12:30:00', 108500.00, 54250.00, 2712.50, 56962.50),
(52, 'FAC-2026-0049', '1587298feab34c4e76010e7e630cd1c1880dc08c785afe1a73cca04282d07ad9938ff8c377e8059949624dc76cbf3a93', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0049|2026-10-29T13:07:00|NIT 900123456-7|CLIENTE 800132087-9|TOTAL 56100.00|CUFE 1587298feab34c4e76010e7e630cd1c1880dc08c785afe1a73cca04282d07ad9938ff8c377e8059949624dc76cbf3a93', '2026-10-29 13:07:00', 112200.00, 56100.00, 0.00, 56100.00),
(53, 'FAC-2026-0050', '41fb29462bab63d8fb76615c40df063f2d3f2b23ef98ea60a6213e0c882fcff6b2db046cf0d8a455f5e747eb5c96d672', 'SIMULACION ACADEMICA - NO VALIDA ANTE LA DIAN|FAC-2026-0050|2026-10-29T13:44:00|NIT 900123456-7|CLIENTE 800167091-1|TOTAL 122287.50|CUFE 41fb29462bab63d8fb76615c40df063f2d3f2b23ef98ea60a6213e0c882fcff6b2db046cf0d8a455f5e747eb5c96d672', '2026-10-29 13:44:00', 240700.00, 120350.00, 1937.50, 122287.50);

-- Logística: 10 conductores y 10 vehículos (el conductor 10 está inactivo y el vehículo 10 en mantenimiento)
INSERT INTO conductores (nombre, numero_licencia, telefono, email, activo) VALUES
('Wilson Eduardo Moreno', 'C2-10234567', '3204100000', 'wilsonmoreno@frescuratotal.com', TRUE),
('Jairo Alberto Cruz', 'C2-10345678', '3204191357', 'jairocruz@frescuratotal.com', TRUE),
('Nelson Fabián Ortiz', 'C2-10456789', '3204282714', 'nelsonortiz@frescuratotal.com', TRUE),
('Rubén Darío Sánchez', 'C2-10567890', '3204374071', 'rubensanchez@frescuratotal.com', TRUE),
('Edgar Mauricio Pardo', 'C2-10678901', '3204465428', 'edgarpardo@frescuratotal.com', TRUE),
('Hugo Armando Salazar', 'C2-10789012', '3204556785', 'hugosalazar@frescuratotal.com', TRUE),
('Luis Fernando Mejía', 'C2-10890123', '3204648142', 'luismejia@frescuratotal.com', TRUE),
('Orlando José Herrera', 'C2-10901234', '3204739499', 'orlandoherrera@frescuratotal.com', TRUE),
('Gilberto Antonio Rojas', 'C2-11012345', '3204830856', 'gilbertorojas@frescuratotal.com', TRUE),
('Álvaro Enrique Medina', 'C2-11123456', '3204922213', 'alvaromedina@frescuratotal.com', FALSE);
INSERT INTO vehiculos (placa, modelo, capacidad, estado) VALUES
('WKP312', 'Chevrolet NHR 2022', 2500, 'Activo'),
('XNT845', 'Hino 300 2021', 3500, 'Activo'),
('SQL207', 'Kia K2700 2023', 1500, 'Activo'),
('TBR569', 'Foton Aumark 2022', 3000, 'Activo'),
('UJH431', 'JAC X250 2023', 2500, 'Activo'),
('VMD728', 'Isuzu NKR 2022', 3000, 'Activo'),
('WRA150', 'Hyundai HD65 2021', 3500, 'Activo'),
('XCE964', 'Chevrolet NPR 2023', 5000, 'Activo'),
('YFS683', 'Foton BJ1049 2020', 2000, 'Activo'),
('ZKL375', 'Dongfeng Captain 2022', 4500, 'Mantenimiento');

-- Rutas de entrega: completadas, una en tránsito (hoy) y una planificada (mañana)
INSERT INTO rutas_entrega (nombre_ruta, fecha_creacion, usuario_creacion, hora_salida_estimada, hora_llegada_estimada, hora_salida_real, hora_llegada_real, estado) VALUES
('Ruta Occidente 2026-10-07', '2026-10-06 16:30:00', 'Andrés Felipe Castro', '2026-10-07 07:00:00', '2026-10-07 15:00:00', '2026-10-07 07:11:00', '2026-10-07 14:21:00', 'Completada'),
('Ruta Sabana 2026-10-08', '2026-10-07 16:30:00', 'Andrés Felipe Castro', '2026-10-08 07:00:00', '2026-10-08 15:00:00', '2026-10-08 07:12:00', '2026-10-08 14:22:00', 'Completada'),
('Ruta Sur 2026-10-09', '2026-10-08 16:30:00', 'Andrés Felipe Castro', '2026-10-09 07:00:00', '2026-10-09 15:00:00', '2026-10-09 07:13:00', '2026-10-09 14:23:00', 'Completada'),
('Ruta Centro 2026-10-10', '2026-10-09 16:30:00', 'Andrés Felipe Castro', '2026-10-10 07:00:00', '2026-10-10 15:00:00', '2026-10-10 07:14:00', '2026-10-10 14:24:00', 'Completada'),
('Ruta Norte 2026-10-11', '2026-10-10 16:30:00', 'Andrés Felipe Castro', '2026-10-11 07:00:00', '2026-10-11 15:00:00', '2026-10-11 07:15:00', '2026-10-11 14:25:00', 'Completada'),
('Ruta Occidente 2026-10-12', '2026-10-11 16:30:00', 'Andrés Felipe Castro', '2026-10-12 07:00:00', '2026-10-12 15:00:00', '2026-10-12 07:16:00', '2026-10-12 14:26:00', 'Completada'),
('Ruta Sabana 2026-10-13', '2026-10-12 16:30:00', 'Andrés Felipe Castro', '2026-10-13 07:00:00', '2026-10-13 15:00:00', '2026-10-13 07:17:00', '2026-10-13 14:27:00', 'Completada'),
('Ruta Sur 2026-10-14', '2026-10-13 16:30:00', 'Andrés Felipe Castro', '2026-10-14 07:00:00', '2026-10-14 15:00:00', '2026-10-14 07:18:00', '2026-10-14 14:28:00', 'Completada'),
('Ruta Centro 2026-10-15', '2026-10-14 16:30:00', 'Andrés Felipe Castro', '2026-10-15 07:00:00', '2026-10-15 15:00:00', '2026-10-15 07:19:00', '2026-10-15 14:29:00', 'Completada'),
('Ruta Norte 2026-10-16', '2026-10-15 16:30:00', 'Andrés Felipe Castro', '2026-10-16 07:00:00', '2026-10-16 15:00:00', '2026-10-16 07:20:00', '2026-10-16 14:30:00', 'Completada'),
('Ruta Occidente 2026-10-17', '2026-10-16 16:30:00', 'Andrés Felipe Castro', '2026-10-17 07:00:00', '2026-10-17 15:00:00', '2026-10-17 07:21:00', '2026-10-17 14:31:00', 'Completada'),
('Ruta Sabana 2026-10-18', '2026-10-17 16:30:00', 'Andrés Felipe Castro', '2026-10-18 07:00:00', '2026-10-18 15:00:00', '2026-10-18 07:22:00', '2026-10-18 14:32:00', 'Completada'),
('Ruta Sur 2026-10-19', '2026-10-18 16:30:00', 'Andrés Felipe Castro', '2026-10-19 07:00:00', '2026-10-19 15:00:00', '2026-10-19 07:23:00', '2026-10-19 14:33:00', 'Completada'),
('Ruta Centro 2026-10-20', '2026-10-19 16:30:00', 'Andrés Felipe Castro', '2026-10-20 07:00:00', '2026-10-20 15:00:00', '2026-10-20 07:24:00', '2026-10-20 14:34:00', 'Completada'),
('Ruta Norte 2026-10-21', '2026-10-20 16:30:00', 'Andrés Felipe Castro', '2026-10-21 07:00:00', '2026-10-21 15:00:00', '2026-10-21 07:25:00', '2026-10-21 14:35:00', 'Completada'),
('Ruta Occidente 2026-10-22', '2026-10-21 16:30:00', 'Andrés Felipe Castro', '2026-10-22 07:00:00', '2026-10-22 15:00:00', '2026-10-22 07:26:00', '2026-10-22 14:36:00', 'Completada'),
('Ruta Sabana 2026-10-23', '2026-10-22 16:30:00', 'Andrés Felipe Castro', '2026-10-23 07:00:00', '2026-10-23 15:00:00', '2026-10-23 07:27:00', '2026-10-23 14:37:00', 'Completada'),
('Ruta Sur 2026-10-24', '2026-10-23 16:30:00', 'Andrés Felipe Castro', '2026-10-24 07:00:00', '2026-10-24 15:00:00', '2026-10-24 07:28:00', '2026-10-24 14:38:00', 'Completada'),
('Ruta Centro 2026-10-25', '2026-10-24 16:30:00', 'Andrés Felipe Castro', '2026-10-25 07:00:00', '2026-10-25 15:00:00', '2026-10-25 07:29:00', '2026-10-25 14:39:00', 'Completada'),
('Ruta Norte 2026-10-26', '2026-10-25 16:30:00', 'Andrés Felipe Castro', '2026-10-26 07:00:00', '2026-10-26 15:00:00', '2026-10-26 07:10:00', '2026-10-26 14:40:00', 'Completada'),
('Ruta Occidente 2026-10-27', '2026-10-26 16:30:00', 'Andrés Felipe Castro', '2026-10-27 07:00:00', '2026-10-27 15:00:00', '2026-10-27 07:11:00', '2026-10-27 14:41:00', 'Completada'),
('Ruta Sabana 2026-10-28', '2026-10-27 16:30:00', 'Andrés Felipe Castro', '2026-10-28 07:00:00', '2026-10-28 15:00:00', '2026-10-28 07:12:00', NULL, 'En Transito'),
('Ruta Sur 2026-10-31', '2026-10-30 16:30:00', 'Andrés Felipe Castro', '2026-10-31 07:00:00', '2026-10-31 15:00:00', NULL, NULL, 'Planificada');
INSERT INTO asignaciones_entrega (id_ruta, id_vehiculo, id_conductor, fecha_asignacion, usuario_asignacion, notas) VALUES
(1, 1, 1, '2026-10-06 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(2, 1, 1, '2026-10-07 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(3, 1, 1, '2026-10-08 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(4, 1, 1, '2026-10-09 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(5, 1, 1, '2026-10-10 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(6, 1, 1, '2026-10-11 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(7, 1, 1, '2026-10-12 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(8, 1, 1, '2026-10-13 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(9, 1, 1, '2026-10-14 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(10, 1, 1, '2026-10-15 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(11, 1, 1, '2026-10-16 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(12, 1, 1, '2026-10-17 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(13, 1, 1, '2026-10-18 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(14, 1, 1, '2026-10-19 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(15, 1, 1, '2026-10-20 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(16, 1, 1, '2026-10-21 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(17, 1, 1, '2026-10-22 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(18, 1, 1, '2026-10-23 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(19, 1, 1, '2026-10-24 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(20, 1, 1, '2026-10-25 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(21, 1, 1, '2026-10-26 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(22, 1, 1, '2026-10-27 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba'),
(23, 1, 1, '2026-10-30 16:30:00', 'Andrés Felipe Castro', 'Asignación automática de prueba');

-- Ventas asignadas a cada ruta. Las ventas En Preparación sin ruta y las Registradas aparecen aún en el panel de despachos.
INSERT INTO ventas_ruta (id_ruta, id_venta, orden_entrega, direccion_destino, fecha_entrega, recibido_por, observaciones) VALUES
(1, 1, 1, 'Calle 106 #37-27, Mosquera', '2026-10-07 09:30:00', 'Claudia Salazar Rojas', 'Entrega completa sin novedades'),
(1, 2, 2, 'Calle 31 #12-50, Bogotá', '2026-10-07 11:00:00', 'Gustavo Salazar Rojas', 'Entrega completa sin novedades'),
(1, 3, 3, 'Calle 142 #49-12, Cajicá', '2026-10-07 12:30:00', 'Natalia Vargas Salazar', 'Entrega completa sin novedades'),
(2, 4, 1, 'Calle 43 #16-78, Bogotá', '2026-10-08 09:30:00', 'Iván Castro Díaz', 'Entrega completa sin novedades'),
(2, 5, 2, 'Calle 34 #13-57, Cajicá', '2026-10-08 11:00:00', 'Carolina Martínez Cárdenas', 'Entrega completa sin novedades'),
(3, 6, 1, 'Calle 151 #52-33, Bogotá', '2026-10-09 09:30:00', 'Andrés Cárdenas Rojas', 'Recibido en el muelle del cliente'),
(4, 8, 1, 'Calle 46 #17-85, Soacha', '2026-10-10 09:30:00', 'Viviana Rojas Rojas', 'Entrega completa sin novedades'),
(4, 9, 2, 'Calle 103 #36-20, Chía', '2026-10-10 11:00:00', 'Ricardo Navarro Díaz', 'Entrega completa sin novedades'),
(5, 10, 1, 'Calle 19 #8-22, Soacha', '2026-10-11 09:30:00', 'Fabián Moreno Cárdenas', 'Entrega completa sin novedades'),
(5, 11, 2, 'Calle 127 #44-76, Soacha', '2026-10-11 11:00:00', 'Felipe Mejía Salazar', 'Entrega completa sin novedades'),
(5, 12, 3, 'Calle 13 #6-8, Bogotá', '2026-10-11 12:30:00', 'Ricardo Sánchez Díaz', 'Entrega completa sin novedades'),
(6, 13, 1, 'Calle 148 #51-26, Bogotá', '2026-10-12 09:30:00', 'Sandra Medina Díaz', 'Recibido en el muelle del cliente'),
(6, 14, 2, 'Calle 55 #20-7, Funza', '2026-10-12 11:00:00', 'Óscar Quintero García', 'Recibido en el muelle del cliente'),
(7, 15, 1, 'Calle 91 #32-91, Bogotá', '2026-10-13 09:30:00', 'Sergio Díaz Rojas', 'Entrega completa sin novedades'),
(7, 16, 2, 'Calle 73 #26-49, Soacha', '2026-10-13 11:00:00', 'Carlos Medina Díaz', 'Entrega completa sin novedades'),
(8, 17, 1, 'Calle 112 #39-41, Bogotá', '2026-10-14 09:30:00', 'Luisa Pérez Salazar', 'Entrega completa sin novedades'),
(8, 18, 2, 'Calle 37 #14-64, Bogotá', '2026-10-14 11:00:00', 'Felipe Pérez Salazar', 'Entrega completa sin novedades'),
(9, 19, 1, 'Calle 67 #24-35, Bogotá', '2026-10-15 09:30:00', 'Julián Vargas Salazar', 'Recibido en el muelle del cliente'),
(9, 20, 2, 'Calle 157 #54-47, Chía', '2026-10-15 11:00:00', 'Julián Rodríguez Salazar', 'Recibido en el muelle del cliente'),
(10, 21, 1, 'Calle 88 #31-84, Cajicá', '2026-10-16 09:30:00', 'Diana Sánchez Díaz', 'Entrega completa sin novedades'),
(10, 23, 2, 'Calle 61 #22-21, Cajicá', '2026-10-16 11:00:00', 'Andrés García Rojas', 'Entrega completa sin novedades'),
(11, 24, 1, 'Calle 52 #19-99, Mosquera', '2026-10-17 09:30:00', 'Natalia Mejía Salazar', 'Entrega completa sin novedades'),
(11, 25, 2, 'Calle 22 #9-29, Chía', '2026-10-17 11:00:00', 'Luisa Herrera Salazar', 'Entrega completa sin novedades'),
(12, 26, 1, 'Calle 58 #21-14, Bogotá', '2026-10-18 09:30:00', 'Sandra Gómez Díaz', 'Recibido en el muelle del cliente'),
(12, 27, 2, 'Calle 64 #23-28, Bogotá', '2026-10-18 11:00:00', 'Paola Ramírez Cárdenas', 'Recibido en el muelle del cliente'),
(13, 28, 1, 'Calle 10 #55-54, Mosquera', '2026-10-19 09:30:00', 'Daniela López García', 'Entrega completa sin novedades'),
(13, 29, 2, 'Calle 97 #34-6, Bogotá', '2026-10-19 11:00:00', 'Hernán Herrera Salazar', 'Entrega completa sin novedades'),
(14, 30, 1, 'Calle 49 #18-92, Chía', '2026-10-20 09:30:00', 'Jorge Jiménez Cárdenas', 'Entrega completa sin novedades'),
(14, 31, 2, 'Calle 19 #8-22, Soacha', '2026-10-20 11:00:00', 'Fabián Moreno Cárdenas', 'Entrega completa sin novedades'),
(15, 32, 1, 'Calle 94 #33-98, Bogotá', '2026-10-21 09:30:00', 'Marcela Moreno Cárdenas', 'Recibido en el muelle del cliente'),
(15, 33, 2, 'Calle 130 #45-83, Chía', '2026-10-21 11:00:00', 'Liliana Quintero García', 'Recibido en el muelle del cliente'),
(15, 34, 3, 'Calle 139 #48-5, Bogotá', '2026-10-21 12:30:00', 'Jorge Ramírez Cárdenas', 'Recibido en el muelle del cliente'),
(16, 35, 1, 'Calle 82 #29-70, Funza', '2026-10-22 09:30:00', 'Patricia Rodríguez Salazar', 'Entrega completa sin novedades'),
(16, 36, 2, 'Calle 16 #7-15, Bogotá', '2026-10-22 11:00:00', 'Claudia Díaz Rojas', 'Entrega completa sin novedades'),
(17, 37, 1, 'Calle 70 #25-42, Bogotá', '2026-10-23 09:30:00', 'Daniela Ortiz García', 'Entrega completa sin novedades'),
(17, 38, 2, 'Calle 121 #42-62, Bogotá', '2026-10-23 11:00:00', 'Gustavo Rojas Rojas', 'Entrega completa sin novedades'),
(18, 39, 1, 'Calle 40 #15-71, Bogotá', '2026-10-24 09:30:00', 'Liliana Torres García', 'Recibido en el muelle del cliente'),
(18, 40, 2, 'Calle 100 #35-13, Soacha', '2026-10-24 11:00:00', 'María Ruiz García', 'Recibido en el muelle del cliente'),
(19, 42, 1, 'Calle 67 #24-35, Bogotá', '2026-10-25 09:30:00', 'Julián Vargas Salazar', 'Entrega completa sin novedades'),
(20, 43, 1, 'Calle 115 #40-48, Cajicá', '2026-10-26 09:30:00', 'Héctor Torres García', 'Entrega completa sin novedades'),
(20, 44, 2, 'Calle 118 #41-55, Bogotá', '2026-10-26 11:00:00', 'Adriana Castro Díaz', 'Entrega completa sin novedades'),
(20, 45, 3, 'Calle 28 #11-43, Funza', '2026-10-26 12:30:00', 'Adriana Navarro Díaz', 'Entrega completa sin novedades'),
(21, 46, 1, 'Calle 76 #27-56, Chía', '2026-10-27 09:30:00', 'Camila Cárdenas Rojas', 'Recibido en el muelle del cliente'),
(21, 47, 2, 'Calle 25 #10-36, Mosquera', '2026-10-27 11:00:00', 'Héctor Ruiz García', 'Recibido en el muelle del cliente'),
(22, 48, 1, 'Calle 133 #46-90, Mosquera', NULL, NULL, NULL),
(22, 49, 2, 'Calle 109 #38-34, Funza', NULL, NULL, NULL),
(23, 50, 1, 'Calle 154 #53-40, Soacha', NULL, NULL, NULL);