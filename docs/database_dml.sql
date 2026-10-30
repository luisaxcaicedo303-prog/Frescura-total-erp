USE erp_frescura_total;

-- Se crean los roles y usuarios para identificar a las personas que utilizan el sistema.
CREATE TABLE roles (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre_rol VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(150)
) ENGINE=InnoDB;

CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(100) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    id_rol INT NOT NULL,
    estado BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
) ENGINE=InnoDB;

-- Se agrega el usuario responsable de cada inspeccion de calidad.
ALTER TABLE inspecciones_calidad
ADD COLUMN id_usuario INT NULL,
ADD CONSTRAINT fk_inspeccion_usuario
FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario);

-- Se registran los roles del sistema.
INSERT INTO roles (nombre_rol, descripcion) VALUES
('Administrador', 'Administra el sistema'),
('Inspector', 'Realiza inspecciones de calidad'),
('Vendedor', 'Gestiona clientes y ventas'),
('Logistica', 'Gestiona entregas y despachos');

-- Se registran usuarios de ejemplo para cada rol.
-- Las contrasenas son datos de prueba; en Java deben almacenarse con hash seguro.
INSERT INTO usuarios (nombre, correo, contrasena, id_rol) VALUES
('Ana Maria Rodriguez', 'ana@frescura.com', 'admin123', 1),
('Carlos Andres Perez', 'carlos@frescura.com', 'inspector123', 2),
('Laura Camila Gomez', 'laura@frescura.com', 'inspector456', 2),
('Juan David Martinez', 'juan@frescura.com', 'vendedor123', 3),
('Sofia Ramirez Torres', 'sofia@frescura.com', 'vendedor456', 3),
('Andres Felipe Castro', 'andres@frescura.com', 'logistica123', 4);

-- Se registran los estados que pueden tener los lotes.
INSERT INTO estados_lote (nombre, descripcion) VALUES
('Disponible', 'Lote disponible para venta'),
('Proximo a Vencer', 'Lote proximo a vencer (7 dias o menos)'),
('Vencido', 'Lote vencido, no apto para venta'),
('En Cuarentena', 'Lote en cuarentena pendiente de inspeccion');

-- Se registran los tipos de clientes.
INSERT INTO tipos_cliente (nombre, descripcion) VALUES
('Mayorista', 'Cliente que compra en grandes cantidades'),
('Minorista', 'Cliente que compra en pequenas cantidades');

-- Se registran los estados de las ventas.
INSERT INTO estados_venta (nombre, descripcion) VALUES
('Registrada', 'Venta registrada, pendiente de preparacion'),
('En Preparacion', 'Pedido en preparacion para despacho'),
('En Transito', 'Pedido en transito hacia el cliente'),
('Entregada', 'Pedido entregado al cliente'),
('Cancelada', 'Venta cancelada');

-- Se registran los datos de la empresa.
INSERT INTO informacion_empresa (nombre_empresa, nit, direccion, ciudad, telefono, email) VALUES
('Frescura Total S.A.S.', '900123456-7', 'Calle 123 #45-67', 'Bogota', '(601) 234-5678', 'contacto@frescuratotal.com');

-- Se registran las categorias de los productos.
INSERT INTO categorias_producto (nombre, descripcion) VALUES
('Frutas', 'Frutas frescas'),
('Verduras', 'Verduras y hortalizas'),
('Lacteos', 'Productos lacteos'),
('Carnes', 'Carnes y derivados'),
('Granos', 'Granos y cereales'),
('Bebidas', 'Bebidas y liquidos'),
('Enlatados', 'Productos enlatados'),
('Panaderia', 'Productos de panaderia');


-- Se registran 50 proveedores de ejemplo. El proveedor 33 lleva el NIT solicitado.

INSERT INTO proveedores (nombre, nit, persona_contacto, email, telefono, direccion, activo) VALUES
('Proveedor Frescura 01', '900100001-7', 'Contacto 01', 'proveedor01@correo.com', '3001000001', 'Calle 11 #21-31', 1),
('Proveedor Frescura 02', '900100002-4', 'Contacto 02', 'proveedor02@correo.com', '3001000002', 'Calle 12 #22-32', 1),
('Proveedor Frescura 03', '900100003-1', 'Contacto 03', 'proveedor03@correo.com', '3001000003', 'Calle 13 #23-33', 1),
('Proveedor Frescura 04', '900100004-8', 'Contacto 04', 'proveedor04@correo.com', '3001000004', 'Calle 14 #24-34', 1),
('Proveedor Frescura 05', '900100005-5', 'Contacto 05', 'proveedor05@correo.com', '3001000005', 'Calle 15 #25-35', 1),
('Proveedor Frescura 06', '900100006-2', 'Contacto 06', 'proveedor06@correo.com', '3001000006', 'Calle 16 #26-36', 1),
('Proveedor Frescura 07', '900100007-9', 'Contacto 07', 'proveedor07@correo.com', '3001000007', 'Calle 17 #27-37', 1),
('Proveedor Frescura 08', '900100008-6', 'Contacto 08', 'proveedor08@correo.com', '3001000008', 'Calle 18 #28-38', 1),
('Proveedor Frescura 09', '900100009-3', 'Contacto 09', 'proveedor09@correo.com', '3001000009', 'Calle 19 #29-39', 1),
('Proveedor Frescura 10', '900100010-0', 'Contacto 10', 'proveedor10@correo.com', '3001000010', 'Calle 20 #30-40', 1),
('Proveedor Frescura 11', '900100011-7', 'Contacto 11', 'proveedor11@correo.com', '3001000011', 'Calle 21 #31-41', 1),
('Proveedor Frescura 12', '900100012-4', 'Contacto 12', 'proveedor12@correo.com', '3001000012', 'Calle 22 #32-42', 1),
('Proveedor Frescura 13', '900100013-1', 'Contacto 13', 'proveedor13@correo.com', '3001000013', 'Calle 23 #33-43', 1),
('Proveedor Frescura 14', '900100014-8', 'Contacto 14', 'proveedor14@correo.com', '3001000014', 'Calle 24 #34-44', 1),
('Proveedor Frescura 15', '900100015-5', 'Contacto 15', 'proveedor15@correo.com', '3001000015', 'Calle 25 #35-45', 1),
('Proveedor Frescura 16', '900100016-2', 'Contacto 16', 'proveedor16@correo.com', '3001000016', 'Calle 26 #36-46', 1),
('Proveedor Frescura 17', '900100017-9', 'Contacto 17', 'proveedor17@correo.com', '3001000017', 'Calle 27 #37-47', 1),
('Proveedor Frescura 18', '900100018-6', 'Contacto 18', 'proveedor18@correo.com', '3001000018', 'Calle 28 #38-48', 1),
('Proveedor Frescura 19', '900100019-3', 'Contacto 19', 'proveedor19@correo.com', '3001000019', 'Calle 29 #39-49', 1),
('Proveedor Frescura 20', '900100020-0', 'Contacto 20', 'proveedor20@correo.com', '3001000020', 'Calle 30 #40-50', 1),
('Proveedor Frescura 21', '900100021-7', 'Contacto 21', 'proveedor21@correo.com', '3001000021', 'Calle 31 #41-51', 1),
('Proveedor Frescura 22', '900100022-4', 'Contacto 22', 'proveedor22@correo.com', '3001000022', 'Calle 32 #42-52', 1),
('Proveedor Frescura 23', '900100023-1', 'Contacto 23', 'proveedor23@correo.com', '3001000023', 'Calle 33 #43-53', 1),
('Proveedor Frescura 24', '900100024-8', 'Contacto 24', 'proveedor24@correo.com', '3001000024', 'Calle 34 #44-54', 1),
('Proveedor Frescura 25', '900100025-5', 'Contacto 25', 'proveedor25@correo.com', '3001000025', 'Calle 35 #45-55', 1),
('Proveedor Frescura 26', '900100026-2', 'Contacto 26', 'proveedor26@correo.com', '3001000026', 'Calle 36 #46-56', 1),
('Proveedor Frescura 27', '900100027-9', 'Contacto 27', 'proveedor27@correo.com', '3001000027', 'Calle 37 #47-57', 1),
('Proveedor Frescura 28', '900100028-6', 'Contacto 28', 'proveedor28@correo.com', '3001000028', 'Calle 38 #48-58', 1),
('Proveedor Frescura 29', '900100029-3', 'Contacto 29', 'proveedor29@correo.com', '3001000029', 'Calle 39 #49-59', 1),
('Proveedor Frescura 30', '900100030-0', 'Contacto 30', 'proveedor30@correo.com', '3001000030', 'Calle 40 #50-60', 1),
('Proveedor Frescura 31', '900100031-7', 'Contacto 31', 'proveedor31@correo.com', '3001000031', 'Calle 41 #51-61', 1),
('Proveedor Frescura 32', '900100032-4', 'Contacto 32', 'proveedor32@correo.com', '3001000032', 'Calle 42 #52-62', 1),
('Proveedor Frescura 33', 'SYN-FT-900427-AG', 'Contacto 33', 'proveedor33@correo.com', '3001000033', 'Calle 43 #53-63', 1),
('Proveedor Frescura 34', '900100034-8', 'Contacto 34', 'proveedor34@correo.com', '3001000034', 'Calle 44 #54-64', 1),
('Proveedor Frescura 35', '900100035-5', 'Contacto 35', 'proveedor35@correo.com', '3001000035', 'Calle 45 #55-65', 1),
('Proveedor Frescura 36', '900100036-2', 'Contacto 36', 'proveedor36@correo.com', '3001000036', 'Calle 46 #56-66', 1),
('Proveedor Frescura 37', '900100037-9', 'Contacto 37', 'proveedor37@correo.com', '3001000037', 'Calle 47 #57-67', 1),
('Proveedor Frescura 38', '900100038-6', 'Contacto 38', 'proveedor38@correo.com', '3001000038', 'Calle 48 #58-68', 1),
('Proveedor Frescura 39', '900100039-3', 'Contacto 39', 'proveedor39@correo.com', '3001000039', 'Calle 49 #59-69', 1),
('Proveedor Frescura 40', '900100040-0', 'Contacto 40', 'proveedor40@correo.com', '3001000040', 'Calle 50 #60-70', 1),
('Proveedor Frescura 41', '900100041-7', 'Contacto 41', 'proveedor41@correo.com', '3001000041', 'Calle 51 #61-71', 1),
('Proveedor Frescura 42', '900100042-4', 'Contacto 42', 'proveedor42@correo.com', '3001000042', 'Calle 52 #62-72', 1),
('Proveedor Frescura 43', '900100043-1', 'Contacto 43', 'proveedor43@correo.com', '3001000043', 'Calle 53 #63-73', 1),
('Proveedor Frescura 44', '900100044-8', 'Contacto 44', 'proveedor44@correo.com', '3001000044', 'Calle 54 #64-74', 1),
('Proveedor Frescura 45', '900100045-5', 'Contacto 45', 'proveedor45@correo.com', '3001000045', 'Calle 55 #65-75', 1),
('Proveedor Frescura 46', '900100046-2', 'Contacto 46', 'proveedor46@correo.com', '3001000046', 'Calle 56 #66-76', 1),
('Proveedor Frescura 47', '900100047-9', 'Contacto 47', 'proveedor47@correo.com', '3001000047', 'Calle 57 #67-77', 1),
('Proveedor Frescura 48', '900100048-6', 'Contacto 48', 'proveedor48@correo.com', '3001000048', 'Calle 58 #68-78', 1),
('Proveedor Frescura 49', '900100049-3', 'Contacto 49', 'proveedor49@correo.com', '3001000049', 'Calle 59 #69-79', 1),
('Proveedor Frescura 50', '900100050-0', 'Contacto 50', 'proveedor50@correo.com', '3001000050', 'Calle 60 #70-80', 1);

-- Se registran 50 productos distribuidos entre las categorias.

INSERT INTO productos (nombre, descripcion, id_categoria, unidad_medida, precio_base) VALUES
('Manzana roja', 'Manzana roja fresco o empacado para comercializacion', 1, 'kg', 2875.5),
('Banano', 'Banano fresco o empacado para comercializacion', 2, 'kg', 3251.0),
('Naranja', 'Naranja fresco o empacado para comercializacion', 3, 'kg', 3626.5),
('Pera', 'Pera fresco o empacado para comercializacion', 4, 'kg', 4002.0),
('Mango', 'Mango fresco o empacado para comercializacion', 5, 'kg', 4377.5),
('Papaya', 'Papaya fresco o empacado para comercializacion', 6, 'kg', 4753.0),
('Piña', 'Piña fresco o empacado para comercializacion', 7, 'kg', 5128.5),
('Uva', 'Uva fresco o empacado para comercializacion', 8, 'kg', 5504.0),
('Fresa', 'Fresa fresco o empacado para comercializacion', 1, 'kg', 5879.5),
('Aguacate', 'Aguacate fresco o empacado para comercializacion', 2, 'kg', 6255.0),
('Tomate', 'Tomate fresco o empacado para comercializacion', 3, 'kg', 6630.5),
('Cebolla cabezona', 'Cebolla cabezona fresco o empacado para comercializacion', 4, 'kg', 7006.0),
('Zanahoria', 'Zanahoria fresco o empacado para comercializacion', 5, 'kg', 7381.5),
('Papa', 'Papa fresco o empacado para comercializacion', 6, 'kg', 7757.0),
('Lechuga', 'Lechuga fresco o empacado para comercializacion', 7, 'kg', 8132.5),
('Pepino', 'Pepino fresco o empacado para comercializacion', 8, 'kg', 8508.0),
('Brocoli', 'Brocoli fresco o empacado para comercializacion', 1, 'kg', 8883.5),
('Pimenton', 'Pimenton fresco o empacado para comercializacion', 2, 'kg', 9259.0),
('Yuca', 'Yuca fresco o empacado para comercializacion', 3, 'kg', 9634.5),
('Ajo', 'Ajo fresco o empacado para comercializacion', 4, 'kg', 10010.0),
('Leche entera', 'Leche entera fresco o empacado para comercializacion', 5, 'litro', 10385.5),
('Queso campesino', 'Queso campesino fresco o empacado para comercializacion', 6, 'kg', 10761.0),
('Yogur natural', 'Yogur natural fresco o empacado para comercializacion', 7, 'litro', 11136.5),
('Mantequilla', 'Mantequilla fresco o empacado para comercializacion', 8, 'kg', 11512.0),
('Crema de leche', 'Crema de leche fresco o empacado para comercializacion', 1, 'litro', 11887.5),
('Pollo', 'Pollo fresco o empacado para comercializacion', 2, 'kg', 12263.0),
('Carne de res', 'Carne de res fresco o empacado para comercializacion', 3, 'kg', 12638.5),
('Cerdo', 'Cerdo fresco o empacado para comercializacion', 4, 'kg', 13014.0),
('Pescado', 'Pescado fresco o empacado para comercializacion', 5, 'kg', 13389.5),
('Huevos', 'Huevos fresco o empacado para comercializacion', 6, 'kg', 13765.0),
('Arroz', 'Arroz fresco o empacado para comercializacion', 7, 'kg', 14140.5),
('Frijol', 'Frijol fresco o empacado para comercializacion', 8, 'kg', 14516.0),
('Lenteja', 'Lenteja fresco o empacado para comercializacion', 1, 'kg', 14891.5),
('Maiz', 'Maiz fresco o empacado para comercializacion', 2, 'kg', 15267.0),
('Avena', 'Avena fresco o empacado para comercializacion', 3, 'kg', 15642.5),
('Agua', 'Agua fresco o empacado para comercializacion', 4, 'litro', 16018.0),
('Jugo de naranja', 'Jugo de naranja fresco o empacado para comercializacion', 5, 'litro', 16393.5),
('Gaseosa', 'Gaseosa fresco o empacado para comercializacion', 6, 'litro', 16769.0),
('Limonada', 'Limonada fresco o empacado para comercializacion', 7, 'litro', 17144.5),
('Leche de almendras', 'Leche de almendras fresco o empacado para comercializacion', 8, 'litro', 17520.0),
('Atun enlatado', 'Atun enlatado fresco o empacado para comercializacion', 1, 'unidad', 17895.5),
('Maiz enlatado', 'Maiz enlatado fresco o empacado para comercializacion', 2, 'unidad', 18271.0),
('Arvejas enlatadas', 'Arvejas enlatadas fresco o empacado para comercializacion', 3, 'unidad', 18646.5),
('Sardinas', 'Sardinas fresco o empacado para comercializacion', 4, 'unidad', 19022.0),
('Tomate en conserva', 'Tomate en conserva fresco o empacado para comercializacion', 5, 'unidad', 19397.5),
('Pan tajado', 'Pan tajado fresco o empacado para comercializacion', 6, 'unidad', 19773.0),
('Arepas', 'Arepas fresco o empacado para comercializacion', 7, 'unidad', 20148.5),
('Pan integral', 'Pan integral fresco o empacado para comercializacion', 8, 'unidad', 20524.0),
('Galletas', 'Galletas fresco o empacado para comercializacion', 1, 'unidad', 20899.5),
('Tostadas', 'Tostadas fresco o empacado para comercializacion', 2, 'unidad', 21275.0);

-- USE erp_frescura_total;

-- START TRANSACTION;

-- UPDATE productos
-- SET id_categoria = CASE
--    WHEN id_producto BETWEEN 1 AND 10 THEN 1
--    WHEN id_producto BETWEEN 11 AND 20 THEN 2
--    WHEN id_producto BETWEEN 21 AND 25 THEN 3
--    WHEN id_producto BETWEEN 26 AND 30 THEN 4
--    WHEN id_producto BETWEEN 31 AND 35 THEN 5
--    WHEN id_producto BETWEEN 36 AND 40 THEN 6
--    WHEN id_producto BETWEEN 41 AND 45 THEN 7
--    WHEN id_producto BETWEEN 46 AND 50 THEN 8
-- END
-- WHERE id_producto BETWEEN 1 AND 50;

-- SELECT
-- p.id_producto,
--   p.nombre AS producto,
--    c.nombre AS categoria
-- FROM productos p
--INNER JOIN categorias_producto c
 --   ON p.id_categoria = c.id_categoria
-- ORDER BY p.id_producto;

-- Se relaciona cada producto con un proveedor.

INSERT INTO productos_proveedor (id_proveedor, id_producto) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 4),
(5, 5),
(6, 6),
(7, 7),
(8, 8),
(9, 9),
(10, 10),
(11, 11),
(12, 12),
(13, 13),
(14, 14),
(15, 15),
(16, 16),
(17, 17),
(18, 18),
(19, 19),
(20, 20),
(21, 21),
(22, 22),
(23, 23),
(24, 24),
(25, 25),
(26, 26),
(27, 27),
(28, 28),
(29, 29),
(30, 30),
(31, 31),
(32, 32),
(33, 33),
(34, 34),
(35, 35),
(36, 36),
(37, 37),
(38, 38),
(39, 39),
(40, 40),
(41, 41),
(42, 42),
(43, 43),
(44, 44),
(45, 45),
(46, 46),
(47, 47),
(48, 48),
(49, 49),
(50, 50);

-- Se registran 50 clientes mayoristas y minoristas.

INSERT INTO clientes (nombre, documento, email, telefono, direccion, id_tipo) VALUES
('Cliente Frescura 01', '1000000001', 'cliente01@correo.com', '3102000001', 'Carrera 21 #16-11', 1),
('Cliente Frescura 02', '1000000002', 'cliente02@correo.com', '3102000002', 'Carrera 22 #17-12', 2),
('Cliente Frescura 03', '1000000003', 'cliente03@correo.com', '3102000003', 'Carrera 23 #18-13', 1),
('Cliente Frescura 04', '1000000004', 'cliente04@correo.com', '3102000004', 'Carrera 24 #19-14', 2),
('Cliente Frescura 05', '1000000005', 'cliente05@correo.com', '3102000005', 'Carrera 25 #20-15', 1),
('Cliente Frescura 06', '1000000006', 'cliente06@correo.com', '3102000006', 'Carrera 26 #21-16', 2),
('Cliente Frescura 07', '1000000007', 'cliente07@correo.com', '3102000007', 'Carrera 27 #22-17', 1),
('Cliente Frescura 08', '1000000008', 'cliente08@correo.com', '3102000008', 'Carrera 28 #23-18', 2),
('Cliente Frescura 09', '1000000009', 'cliente09@correo.com', '3102000009', 'Carrera 29 #24-19', 1),
('Cliente Frescura 10', '1000000010', 'cliente10@correo.com', '3102000010', 'Carrera 30 #25-20', 2),
('Cliente Frescura 11', '1000000011', 'cliente11@correo.com', '3102000011', 'Carrera 31 #26-21', 1),
('Cliente Frescura 12', '1000000012', 'cliente12@correo.com', '3102000012', 'Carrera 32 #27-22', 2),
('Cliente Frescura 13', '1000000013', 'cliente13@correo.com', '3102000013', 'Carrera 33 #28-23', 1),
('Cliente Frescura 14', '1000000014', 'cliente14@correo.com', '3102000014', 'Carrera 34 #29-24', 2),
('Cliente Frescura 15', '1000000015', 'cliente15@correo.com', '3102000015', 'Carrera 35 #30-25', 1),
('Cliente Frescura 16', '1000000016', 'cliente16@correo.com', '3102000016', 'Carrera 36 #31-26', 2),
('Cliente Frescura 17', '1000000017', 'cliente17@correo.com', '3102000017', 'Carrera 37 #32-27', 1),
('Cliente Frescura 18', '1000000018', 'cliente18@correo.com', '3102000018', 'Carrera 38 #33-28', 2),
('Cliente Frescura 19', '1000000019', 'cliente19@correo.com', '3102000019', 'Carrera 39 #34-29', 1),
('Cliente Frescura 20', '1000000020', 'cliente20@correo.com', '3102000020', 'Carrera 40 #35-30', 2),
('Cliente Frescura 21', '1000000021', 'cliente21@correo.com', '3102000021', 'Carrera 41 #36-31', 1),
('Cliente Frescura 22', '1000000022', 'cliente22@correo.com', '3102000022', 'Carrera 42 #37-32', 2),
('Cliente Frescura 23', '1000000023', 'cliente23@correo.com', '3102000023', 'Carrera 43 #38-33', 1),
('Cliente Frescura 24', '1000000024', 'cliente24@correo.com', '3102000024', 'Carrera 44 #39-34', 2),
('Cliente Frescura 25', '1000000025', 'cliente25@correo.com', '3102000025', 'Carrera 45 #40-35', 1),
('Cliente Frescura 26', '1000000026', 'cliente26@correo.com', '3102000026', 'Carrera 46 #41-36', 2),
('Cliente Frescura 27', '1000000027', 'cliente27@correo.com', '3102000027', 'Carrera 47 #42-37', 1),
('Cliente Frescura 28', '1000000028', 'cliente28@correo.com', '3102000028', 'Carrera 48 #43-38', 2),
('Cliente Frescura 29', '1000000029', 'cliente29@correo.com', '3102000029', 'Carrera 49 #44-39', 1),
('Cliente Frescura 30', '1000000030', 'cliente30@correo.com', '3102000030', 'Carrera 50 #45-40', 2),
('Cliente Frescura 31', '1000000031', 'cliente31@correo.com', '3102000031', 'Carrera 51 #46-41', 1),
('Cliente Frescura 32', '1000000032', 'cliente32@correo.com', '3102000032', 'Carrera 52 #47-42', 2),
('Cliente Frescura 33', '1000000033', 'cliente33@correo.com', '3102000033', 'Carrera 53 #48-43', 1),
('Cliente Frescura 34', '1000000034', 'cliente34@correo.com', '3102000034', 'Carrera 54 #49-44', 2),
('Cliente Frescura 35', '1000000035', 'cliente35@correo.com', '3102000035', 'Carrera 55 #50-45', 1),
('Cliente Frescura 36', '1000000036', 'cliente36@correo.com', '3102000036', 'Carrera 56 #51-46', 2),
('Cliente Frescura 37', '1000000037', 'cliente37@correo.com', '3102000037', 'Carrera 57 #52-47', 1),
('Cliente Frescura 38', '1000000038', 'cliente38@correo.com', '3102000038', 'Carrera 58 #53-48', 2),
('Cliente Frescura 39', '1000000039', 'cliente39@correo.com', '3102000039', 'Carrera 59 #54-49', 1),
('Cliente Frescura 40', '1000000040', 'cliente40@correo.com', '3102000040', 'Carrera 60 #55-50', 2),
('Cliente Frescura 41', '1000000041', 'cliente41@correo.com', '3102000041', 'Carrera 61 #56-51', 1),
('Cliente Frescura 42', '1000000042', 'cliente42@correo.com', '3102000042', 'Carrera 62 #57-52', 2),
('Cliente Frescura 43', '1000000043', 'cliente43@correo.com', '3102000043', 'Carrera 63 #58-53', 1),
('Cliente Frescura 44', '1000000044', 'cliente44@correo.com', '3102000044', 'Carrera 64 #59-54', 2),
('Cliente Frescura 45', '1000000045', 'cliente45@correo.com', '3102000045', 'Carrera 65 #60-55', 1),
('Cliente Frescura 46', '1000000046', 'cliente46@correo.com', '3102000046', 'Carrera 66 #61-56', 2),
('Cliente Frescura 47', '1000000047', 'cliente47@correo.com', '3102000047', 'Carrera 67 #62-57', 1),
('Cliente Frescura 48', '1000000048', 'cliente48@correo.com', '3102000048', 'Carrera 68 #63-58', 2),
('Cliente Frescura 49', '1000000049', 'cliente49@correo.com', '3102000049', 'Carrera 69 #64-59', 1),
('Cliente Frescura 50', '1000000050', 'cliente50@correo.com', '3102000050', 'Carrera 70 #65-60', 2);

-- Se registran 50 lotes relacionados con productos y proveedores.

INSERT INTO lotes_inventario (numero_lote, id_producto, id_proveedor, fecha_ingreso, fecha_vencimiento, cantidad_inicial, cantidad, precio_compra, precio_venta, pasillo, estante, id_estado) VALUES
('LOT-2026-0001', 1, 1, '2026-10-02 08:00:00', '2026-12-16', 102, 102, 1900.0, 2650.0, 'P-2', 'E-2', 1),
('LOT-2026-0002', 2, 2, '2026-10-03 08:00:00', '2026-12-17', 104, 104, 2000.0, 2800.0, 'P-3', 'E-3', 1),
('LOT-2026-0003', 3, 3, '2026-10-04 08:00:00', '2026-12-18', 106, 106, 2100.0, 2950.0, 'P-4', 'E-4', 1),
('LOT-2026-0004', 4, 4, '2026-10-05 08:00:00', '2026-12-19', 108, 108, 2200.0, 3100.0, 'P-5', 'E-5', 1),
('LOT-2026-0005', 5, 5, '2026-10-06 08:00:00', '2026-12-20', 110, 110, 2300.0, 3250.0, 'P-1', 'E-6', 1),
('LOT-2026-0006', 6, 6, '2026-10-07 08:00:00', '2026-12-21', 112, 112, 2400.0, 3400.0, 'P-2', 'E-7', 1),
('LOT-2026-0007', 7, 7, '2026-10-08 08:00:00', '2026-12-22', 114, 114, 2500.0, 3550.0, 'P-3', 'E-8', 1),
('LOT-2026-0008', 8, 8, '2026-10-09 08:00:00', '2026-12-23', 116, 116, 2600.0, 3700.0, 'P-4', 'E-9', 1),
('LOT-2026-0009', 9, 9, '2026-10-10 08:00:00', '2026-12-24', 118, 118, 2700.0, 3850.0, 'P-5', 'E-10', 1),
('LOT-2026-0010', 10, 10, '2026-10-11 08:00:00', '2026-12-25', 120, 120, 2800.0, 4000.0, 'P-1', 'E-1', 1),
('LOT-2026-0011', 11, 11, '2026-10-12 08:00:00', '2026-12-26', 122, 122, 2900.0, 4150.0, 'P-2', 'E-2', 1),
('LOT-2026-0012', 12, 12, '2026-10-13 08:00:00', '2026-12-27', 124, 124, 3000.0, 4300.0, 'P-3', 'E-3', 1),
('LOT-2026-0013', 13, 13, '2026-10-14 08:00:00', '2026-12-28', 126, 126, 3100.0, 4450.0, 'P-4', 'E-4', 1),
('LOT-2026-0014', 14, 14, '2026-10-15 08:00:00', '2026-12-29', 128, 128, 3200.0, 4600.0, 'P-5', 'E-5', 1),
('LOT-2026-0015', 15, 15, '2026-10-16 08:00:00', '2026-12-30', 130, 130, 3300.0, 4750.0, 'P-1', 'E-6', 1),
('LOT-2026-0016', 16, 16, '2026-10-17 08:00:00', '2026-12-31', 132, 132, 3400.0, 4900.0, 'P-2', 'E-7', 1),
('LOT-2026-0017', 17, 17, '2026-10-18 08:00:00', '2027-01-01', 134, 134, 3500.0, 5050.0, 'P-3', 'E-8', 1),
('LOT-2026-0018', 18, 18, '2026-10-19 08:00:00', '2027-01-02', 136, 136, 3600.0, 5200.0, 'P-4', 'E-9', 1),
('LOT-2026-0019', 19, 19, '2026-10-20 08:00:00', '2027-01-03', 138, 138, 3700.0, 5350.0, 'P-5', 'E-10', 1),
('LOT-2026-0020', 20, 20, '2026-10-01 08:00:00', '2026-12-15', 140, 140, 3800.0, 5500.0, 'P-1', 'E-1', 1),
('LOT-2026-0021', 21, 21, '2026-10-02 08:00:00', '2026-12-16', 142, 142, 3900.0, 5650.0, 'P-2', 'E-2', 1),
('LOT-2026-0022', 22, 22, '2026-10-03 08:00:00', '2026-12-17', 144, 144, 4000.0, 5800.0, 'P-3', 'E-3', 1),
('LOT-2026-0023', 23, 23, '2026-10-04 08:00:00', '2026-12-18', 146, 146, 4100.0, 5950.0, 'P-4', 'E-4', 1),
('LOT-2026-0024', 24, 24, '2026-10-05 08:00:00', '2026-12-19', 148, 148, 4200.0, 6100.0, 'P-5', 'E-5', 1),
('LOT-2026-0025', 25, 25, '2026-10-06 08:00:00', '2026-12-20', 150, 150, 4300.0, 6250.0, 'P-1', 'E-6', 1),
('LOT-2026-0026', 26, 26, '2026-10-07 08:00:00', '2026-12-21', 152, 152, 4400.0, 6400.0, 'P-2', 'E-7', 1),
('LOT-2026-0027', 27, 27, '2026-10-08 08:00:00', '2026-12-22', 154, 154, 4500.0, 6550.0, 'P-3', 'E-8', 1),
('LOT-2026-0028', 28, 28, '2026-10-09 08:00:00', '2026-12-23', 156, 156, 4600.0, 6700.0, 'P-4', 'E-9', 1),
('LOT-2026-0029', 29, 29, '2026-10-10 08:00:00', '2026-12-24', 158, 158, 4700.0, 6850.0, 'P-5', 'E-10', 1),
('LOT-2026-0030', 30, 30, '2026-10-11 08:00:00', '2026-12-25', 160, 160, 4800.0, 7000.0, 'P-1', 'E-1', 1),
('LOT-2026-0031', 31, 31, '2026-10-12 08:00:00', '2026-12-26', 162, 162, 4900.0, 7150.0, 'P-2', 'E-2', 1),
('LOT-2026-0032', 32, 32, '2026-10-13 08:00:00', '2026-12-27', 164, 164, 5000.0, 7300.0, 'P-3', 'E-3', 1),
('LOT-2026-0033', 33, 33, '2026-10-14 08:00:00', '2026-12-28', 166, 166, 5100.0, 7450.0, 'P-4', 'E-4', 1),
('LOT-2026-0034', 34, 34, '2026-10-15 08:00:00', '2026-12-29', 168, 168, 5200.0, 7600.0, 'P-5', 'E-5', 1),
('LOT-2026-0035', 35, 35, '2026-10-16 08:00:00', '2026-12-30', 170, 170, 5300.0, 7750.0, 'P-1', 'E-6', 1),
('LOT-2026-0036', 36, 36, '2026-10-17 08:00:00', '2026-11-02', 172, 172, 5400.0, 7900.0, 'P-2', 'E-7', 2),
('LOT-2026-0037', 37, 37, '2026-10-18 08:00:00', '2026-11-03', 174, 174, 5500.0, 8050.0, 'P-3', 'E-8', 2),
('LOT-2026-0038', 38, 38, '2026-10-19 08:00:00', '2026-11-04', 176, 176, 5600.0, 8200.0, 'P-4', 'E-9', 2),
('LOT-2026-0039', 39, 39, '2026-10-20 08:00:00', '2026-11-05', 178, 178, 5700.0, 8350.0, 'P-5', 'E-10', 2),
('LOT-2026-0040', 40, 40, '2026-10-01 08:00:00', '2026-11-06', 180, 180, 5800.0, 8500.0, 'P-1', 'E-1', 2),
('LOT-2026-0041', 41, 41, '2026-10-02 08:00:00', '2026-11-07', 182, 182, 5900.0, 8650.0, 'P-2', 'E-2', 2),
('LOT-2026-0042', 42, 42, '2026-10-03 08:00:00', '2026-11-01', 184, 184, 6000.0, 8800.0, 'P-3', 'E-3', 2),
('LOT-2026-0043', 43, 43, '2026-10-04 08:00:00', '2026-11-02', 186, 186, 6100.0, 8950.0, 'P-4', 'E-4', 2),
('LOT-2026-0044', 44, 44, '2026-10-05 08:00:00', '2026-11-03', 188, 188, 6200.0, 9100.0, 'P-5', 'E-5', 2),
('LOT-2026-0045', 45, 45, '2026-10-06 08:00:00', '2026-11-04', 190, 190, 6300.0, 9250.0, 'P-1', 'E-6', 2),
('LOT-2026-0046', 46, 46, '2026-10-07 08:00:00', '2026-10-16', 192, 192, 6400.0, 9400.0, 'P-2', 'E-7', 3),
('LOT-2026-0047', 47, 47, '2026-10-08 08:00:00', '2026-10-17', 194, 194, 6500.0, 9550.0, 'P-3', 'E-8', 3),
('LOT-2026-0048', 48, 48, '2026-10-09 08:00:00', '2026-10-18', 196, 196, 6600.0, 9700.0, 'P-4', 'E-9', 3),
('LOT-2026-0049', 49, 49, '2026-10-10 08:00:00', '2026-11-29', 198, 198, 6700.0, 9850.0, 'P-5', 'E-10', 4),
('LOT-2026-0050', 50, 50, '2026-10-11 08:00:00', '2026-11-20', 200, 200, 6800.0, 10000.0, 'P-1', 'E-1', 4);
-- Se registran lotes en cuarentena y su motivo.

INSERT INTO registro_cuarentena (id_lote, motivo, usuario, resuelta, fecha_resolucion, notas_resolucion) VALUES
(1, 'Empaque con novedad durante la revision', 'Operario de bodega', 0, NULL, NULL),
(2, 'Empaque con novedad durante la revision', 'Operario de bodega', 0, NULL, NULL),
(3, 'Empaque con novedad durante la revision', 'Operario de bodega', 0, NULL, NULL),
(4, 'Empaque con novedad durante la revision', 'Operario de bodega', 0, NULL, NULL),
(5, 'Empaque con novedad durante la revision', 'Operario de bodega', 0, NULL, NULL);

-- Se registran inspecciones realizadas por usuarios con rol Inspector.

INSERT INTO inspecciones_calidad (id_lote, fecha_inspeccion, resultado, nombre_inspector, motivo_rechazo, notas, id_usuario) VALUES
(1, '2026-10-11 10:00:00', 'Aprobado', 'Carlos Andres Perez', NULL, 'Revision visual del lote', 2),
(2, '2026-10-12 10:00:00', 'Rechazado', 'Laura Camila Gomez', 'Empaque danado', 'Revision visual del lote', 3),
(3, '2026-10-13 10:00:00', 'Aprobado', 'Carlos Andres Perez', NULL, 'Revision visual del lote', 2),
(4, '2026-10-14 10:00:00', 'Rechazado', 'Laura Camila Gomez', 'Empaque danado', 'Revision visual del lote', 3),
(5, '2026-10-15 10:00:00', 'Aprobado', 'Carlos Andres Perez', NULL, 'Revision visual del lote', 2),
(6, '2026-10-16 10:00:00', 'Rechazado', 'Laura Camila Gomez', 'Empaque danado', 'Revision visual del lote', 3),
(7, '2026-10-17 10:00:00', 'Aprobado', 'Carlos Andres Perez', NULL, 'Revision visual del lote', 2),
(8, '2026-10-18 10:00:00', 'Rechazado', 'Laura Camila Gomez', 'Empaque danado', 'Revision visual del lote', 3),
(9, '2026-10-19 10:00:00', 'Aprobado', 'Carlos Andres Perez', NULL, 'Revision visual del lote', 2),
(10, '2026-10-20 10:00:00', 'Rechazado', 'Laura Camila Gomez', 'Empaque danado', 'Revision visual del lote', 3);

-- Se registran mermas asociadas a lotes rechazados.

INSERT INTO registro_mermas (id_lote, id_inspeccion, cantidad_perdida, motivo, usuario_registro) VALUES
(2, 2, 2.00, 'Producto rechazado en inspeccion', 'Carlos Andres Perez'),
(4, 4, 2.00, 'Producto rechazado en inspeccion', 'Carlos Andres Perez'),
(6, 6, 2.00, 'Producto rechazado en inspeccion', 'Carlos Andres Perez'),
(8, 8, 2.00, 'Producto rechazado en inspeccion', 'Carlos Andres Perez'),
(10, 10, 2.00, 'Producto rechazado en inspeccion', 'Carlos Andres Perez');

-- Se registran promociones para productos proximos a vencer.

INSERT INTO promociones (nombre, descripcion, tasa_descuento, aplica_estado_lote, aplica_categoria_producto, activa, fecha_inicio, fecha_fin) VALUES
('Descuento por proximidad de vencimiento', 'Descuento para lotes proximos a vencer', 0.50, 2, NULL, TRUE, '2026-10-01', '2026-12-31'),
('Promocion de frutas', 'Descuento especial para frutas seleccionadas', 0.10, 1, 1, TRUE, '2026-10-01', '2026-12-31');

-- Se registran 50 ventas asociadas a clientes.
INSERT INTO ventas (numero_venta, id_cliente, fecha_venta, subtotal, total_descuento, total_impuesto, monto_total, id_estado, usuario_registro) VALUES
('VEN-2026-0001', 1, '2026-10-02 11:00:00', '6200.00', '0.00', '1178.00', '7378.00', 2, 'Juan David Martinez'),
('VEN-2026-0002', 2, '2026-10-03 11:00:00', '6400.00', '0.00', '1216.00', '7616.00', 3, 'Sofia Ramirez Torres'),
('VEN-2026-0003', 3, '2026-10-04 11:00:00', '6600.00', '0.00', '1254.00', '7854.00', 4, 'Juan David Martinez'),
('VEN-2026-0004', 4, '2026-10-05 11:00:00', '6800.00', '0.00', '1292.00', '8092.00', 5, 'Sofia Ramirez Torres'),
('VEN-2026-0005', 5, '2026-10-06 11:00:00', '7000.00', '3500.00', '665.00', '4165.00', 1, 'Juan David Martinez'),
('VEN-2026-0006', 6, '2026-10-07 11:00:00', '7200.00', '0.00', '1368.00', '8568.00', 2, 'Sofia Ramirez Torres'),
('VEN-2026-0007', 7, '2026-10-08 11:00:00', '7400.00', '0.00', '1406.00', '8806.00', 3, 'Juan David Martinez'),
('VEN-2026-0008', 8, '2026-10-09 11:00:00', '7600.00', '0.00', '1444.00', '9044.00', 4, 'Sofia Ramirez Torres'),
('VEN-2026-0009', 9, '2026-10-10 11:00:00', '7800.00', '0.00', '1482.00', '9282.00', 5, 'Juan David Martinez'),
('VEN-2026-0010', 10, '2026-10-11 11:00:00', '8000.00', '4000.00', '760.00', '4760.00', 1, 'Sofia Ramirez Torres'),
('VEN-2026-0011', 11, '2026-10-12 11:00:00', '8200.00', '0.00', '1558.00', '9758.00', 2, 'Juan David Martinez'),
('VEN-2026-0012', 12, '2026-10-13 11:00:00', '8400.00', '0.00', '1596.00', '9996.00', 3, 'Sofia Ramirez Torres'),
('VEN-2026-0013', 13, '2026-10-14 11:00:00', '8600.00', '0.00', '1634.00', '10234.00', 4, 'Juan David Martinez'),
('VEN-2026-0014', 14, '2026-10-15 11:00:00', '8800.00', '0.00', '1672.00', '10472.00', 5, 'Sofia Ramirez Torres'),
('VEN-2026-0015', 15, '2026-10-16 11:00:00', '9000.00', '4500.00', '855.00', '5355.00', 1, 'Juan David Martinez'),
('VEN-2026-0016', 16, '2026-10-17 11:00:00', '9200.00', '0.00', '1748.00', '10948.00', 2, 'Sofia Ramirez Torres'),
('VEN-2026-0017', 17, '2026-10-18 11:00:00', '9400.00', '0.00', '1786.00', '11186.00', 3, 'Juan David Martinez'),
('VEN-2026-0018', 18, '2026-10-19 11:00:00', '9600.00', '0.00', '1824.00', '11424.00', 4, 'Sofia Ramirez Torres'),
('VEN-2026-0019', 19, '2026-10-20 11:00:00', '9800.00', '0.00', '1862.00', '11662.00', 5, 'Juan David Martinez'),
('VEN-2026-0020', 20, '2026-10-21 11:00:00', '10000.00', '5000.00', '950.00', '5950.00', 1, 'Sofia Ramirez Torres'),
('VEN-2026-0021', 21, '2026-10-22 11:00:00', '10200.00', '0.00', '1938.00', '12138.00', 2, 'Juan David Martinez'),
('VEN-2026-0022', 22, '2026-10-23 11:00:00', '10400.00', '0.00', '1976.00', '12376.00', 3, 'Sofia Ramirez Torres'),
('VEN-2026-0023', 23, '2026-10-24 11:00:00', '10600.00', '0.00', '2014.00', '12614.00', 4, 'Juan David Martinez'),
('VEN-2026-0024', 24, '2026-10-25 11:00:00', '10800.00', '0.00', '2052.00', '12852.00', 5, 'Sofia Ramirez Torres'),
('VEN-2026-0025', 25, '2026-10-26 11:00:00', '11000.00', '5500.00', '1045.00', '6545.00', 1, 'Juan David Martinez'),
('VEN-2026-0026', 26, '2026-10-27 11:00:00', '11200.00', '0.00', '2128.00', '13328.00', 2, 'Sofia Ramirez Torres'),
('VEN-2026-0027', 27, '2026-10-28 11:00:00', '11400.00', '0.00', '2166.00', '13566.00', 3, 'Juan David Martinez'),
('VEN-2026-0028', 28, '2026-10-01 11:00:00', '11600.00', '0.00', '2204.00', '13804.00', 4, 'Sofia Ramirez Torres'),
('VEN-2026-0029', 29, '2026-10-02 11:00:00', '11800.00', '0.00', '2242.00', '14042.00', 5, 'Juan David Martinez'),
('VEN-2026-0030', 30, '2026-10-03 11:00:00', '12000.00', '6000.00', '1140.00', '7140.00', 1, 'Sofia Ramirez Torres'),
('VEN-2026-0031', 31, '2026-10-04 11:00:00', '12200.00', '0.00', '2318.00', '14518.00', 2, 'Juan David Martinez'),
('VEN-2026-0032', 32, '2026-10-05 11:00:00', '12400.00', '0.00', '2356.00', '14756.00', 3, 'Sofia Ramirez Torres'),
('VEN-2026-0033', 33, '2026-10-06 11:00:00', '12600.00', '0.00', '2394.00', '14994.00', 4, 'Juan David Martinez'),
('VEN-2026-0034', 34, '2026-10-07 11:00:00', '12800.00', '0.00', '2432.00', '15232.00', 5, 'Sofia Ramirez Torres'),
('VEN-2026-0035', 35, '2026-10-08 11:00:00', '13000.00', '6500.00', '1235.00', '7735.00', 1, 'Juan David Martinez'),
('VEN-2026-0036', 36, '2026-10-09 11:00:00', '13200.00', '0.00', '2508.00', '15708.00', 2, 'Sofia Ramirez Torres'),
('VEN-2026-0037', 37, '2026-10-10 11:00:00', '13400.00', '0.00', '2546.00', '15946.00', 3, 'Juan David Martinez'),
('VEN-2026-0038', 38, '2026-10-11 11:00:00', '13600.00', '0.00', '2584.00', '16184.00', 4, 'Sofia Ramirez Torres'),
('VEN-2026-0039', 39, '2026-10-12 11:00:00', '13800.00', '0.00', '2622.00', '16422.00', 5, 'Juan David Martinez'),
('VEN-2026-0040', 40, '2026-10-13 11:00:00', '14000.00', '7000.00', '1330.00', '8330.00', 1, 'Sofia Ramirez Torres'),
('VEN-2026-0041', 41, '2026-10-14 11:00:00', '14200.00', '0.00', '2698.00', '16898.00', 2, 'Juan David Martinez'),
('VEN-2026-0042', 42, '2026-10-15 11:00:00', '14400.00', '0.00', '2736.00', '17136.00', 3, 'Sofia Ramirez Torres'),
('VEN-2026-0043', 43, '2026-10-16 11:00:00', '14600.00', '0.00', '2774.00', '17374.00', 4, 'Juan David Martinez'),
('VEN-2026-0044', 44, '2026-10-17 11:00:00', '14800.00', '0.00', '2812.00', '17612.00', 5, 'Sofia Ramirez Torres'),
('VEN-2026-0045', 45, '2026-10-18 11:00:00', '15000.00', '7500.00', '1425.00', '8925.00', 1, 'Juan David Martinez'),
('VEN-2026-0046', 46, '2026-10-19 11:00:00', '15200.00', '0.00', '2888.00', '18088.00', 2, 'Sofia Ramirez Torres'),
('VEN-2026-0047', 47, '2026-10-20 11:00:00', '15400.00', '0.00', '2926.00', '18326.00', 3, 'Juan David Martinez'),
('VEN-2026-0048', 48, '2026-10-21 11:00:00', '15600.00', '0.00', '2964.00', '18564.00', 4, 'Sofia Ramirez Torres'),
('VEN-2026-0049', 49, '2026-10-22 11:00:00', '15800.00', '0.00', '3002.00', '18802.00', 5, 'Juan David Martinez'),
('VEN-2026-0050', 50, '2026-10-23 11:00:00', '16000.00', '8000.00', '1520.00', '9520.00', 1, 'Sofia Ramirez Torres');
-- Se agrega un detalle por cada venta, relacionado con un lote.

INSERT INTO detalles_venta (id_venta, id_lote, cantidad_vendida, precio_unitario, descuento_aplicado, monto_descuento, tasa_impuesto, monto_impuesto, subtotal, total_linea) VALUES
(1, 1, 2, '3100.00', '0.00', '0.00', '0.19', '1178.00', '6200.00', '7378.00'),
(2, 2, 2, '3200.00', '0.00', '0.00', '0.19', '1216.00', '6400.00', '7616.00'),
(3, 3, 2, '3300.00', '0.00', '0.00', '0.19', '1254.00', '6600.00', '7854.00'),
(4, 4, 2, '3400.00', '0.00', '0.00', '0.19', '1292.00', '6800.00', '8092.00'),
(5, 5, 2, '3500.00', '0.50', '3500.00', '0.19', '665.00', '3500.00', '4165.00'),
(6, 6, 2, '3600.00', '0.00', '0.00', '0.19', '1368.00', '7200.00', '8568.00'),
(7, 7, 2, '3700.00', '0.00', '0.00', '0.19', '1406.00', '7400.00', '8806.00'),
(8, 8, 2, '3800.00', '0.00', '0.00', '0.19', '1444.00', '7600.00', '9044.00'),
(9, 9, 2, '3900.00', '0.00', '0.00', '0.19', '1482.00', '7800.00', '9282.00'),
(10, 10, 2, '4000.00', '0.50', '4000.00', '0.19', '760.00', '4000.00', '4760.00'),
(11, 11, 2, '4100.00', '0.00', '0.00', '0.19', '1558.00', '8200.00', '9758.00'),
(12, 12, 2, '4200.00', '0.00', '0.00', '0.19', '1596.00', '8400.00', '9996.00'),
(13, 13, 2, '4300.00', '0.00', '0.00', '0.19', '1634.00', '8600.00', '10234.00'),
(14, 14, 2, '4400.00', '0.00', '0.00', '0.19', '1672.00', '8800.00', '10472.00'),
(15, 15, 2, '4500.00', '0.50', '4500.00', '0.19', '855.00', '4500.00', '5355.00'),
(16, 16, 2, '4600.00', '0.00', '0.00', '0.19', '1748.00', '9200.00', '10948.00'),
(17, 17, 2, '4700.00', '0.00', '0.00', '0.19', '1786.00', '9400.00', '11186.00'),
(18, 18, 2, '4800.00', '0.00', '0.00', '0.19', '1824.00', '9600.00', '11424.00'),
(19, 19, 2, '4900.00', '0.00', '0.00', '0.19', '1862.00', '9800.00', '11662.00'),
(20, 20, 2, '5000.00', '0.50', '5000.00', '0.19', '950.00', '5000.00', '5950.00'),
(21, 21, 2, '5100.00', '0.00', '0.00', '0.19', '1938.00', '10200.00', '12138.00'),
(22, 22, 2, '5200.00', '0.00', '0.00', '0.19', '1976.00', '10400.00', '12376.00'),
(23, 23, 2, '5300.00', '0.00', '0.00', '0.19', '2014.00', '10600.00', '12614.00'),
(24, 24, 2, '5400.00', '0.00', '0.00', '0.19', '2052.00', '10800.00', '12852.00'),
(25, 25, 2, '5500.00', '0.50', '5500.00', '0.19', '1045.00', '5500.00', '6545.00'),
(26, 26, 2, '5600.00', '0.00', '0.00', '0.19', '2128.00', '11200.00', '13328.00'),
(27, 27, 2, '5700.00', '0.00', '0.00', '0.19', '2166.00', '11400.00', '13566.00'),
(28, 28, 2, '5800.00', '0.00', '0.00', '0.19', '2204.00', '11600.00', '13804.00'),
(29, 29, 2, '5900.00', '0.00', '0.00', '0.19', '2242.00', '11800.00', '14042.00'),
(30, 30, 2, '6000.00', '0.50', '6000.00', '0.19', '1140.00', '6000.00', '7140.00'),
(31, 31, 2, '6100.00', '0.00', '0.00', '0.19', '2318.00', '12200.00', '14518.00'),
(32, 32, 2, '6200.00', '0.00', '0.00', '0.19', '2356.00', '12400.00', '14756.00'),
(33, 33, 2, '6300.00', '0.00', '0.00', '0.19', '2394.00', '12600.00', '14994.00'),
(34, 34, 2, '6400.00', '0.00', '0.00', '0.19', '2432.00', '12800.00', '15232.00'),
(35, 35, 2, '6500.00', '0.50', '6500.00', '0.19', '1235.00', '6500.00', '7735.00'),
(36, 36, 2, '6600.00', '0.00', '0.00', '0.19', '2508.00', '13200.00', '15708.00'),
(37, 37, 2, '6700.00', '0.00', '0.00', '0.19', '2546.00', '13400.00', '15946.00'),
(38, 38, 2, '6800.00', '0.00', '0.00', '0.19', '2584.00', '13600.00', '16184.00'),
(39, 39, 2, '6900.00', '0.00', '0.00', '0.19', '2622.00', '13800.00', '16422.00'),
(40, 40, 2, '7000.00', '0.50', '7000.00', '0.19', '1330.00', '7000.00', '8330.00'),
(41, 41, 2, '7100.00', '0.00', '0.00', '0.19', '2698.00', '14200.00', '16898.00'),
(42, 42, 2, '7200.00', '0.00', '0.00', '0.19', '2736.00', '14400.00', '17136.00'),
(43, 43, 2, '7300.00', '0.00', '0.00', '0.19', '2774.00', '14600.00', '17374.00'),
(44, 44, 2, '7400.00', '0.00', '0.00', '0.19', '2812.00', '14800.00', '17612.00'),
(45, 45, 2, '7500.00', '0.50', '7500.00', '0.19', '1425.00', '7500.00', '8925.00'),
(46, 1, 2, '7600.00', '0.00', '0.00', '0.19', '2888.00', '15200.00', '18088.00'),
(47, 2, 2, '7700.00', '0.00', '0.00', '0.19', '2926.00', '15400.00', '18326.00'),
(48, 3, 2, '7800.00', '0.00', '0.00', '0.19', '2964.00', '15600.00', '18564.00'),
(49, 4, 2, '7900.00', '0.00', '0.00', '0.19', '3002.00', '15800.00', '18802.00'),
(50, 5, 2, '8000.00', '0.50', '8000.00', '0.19', '1520.00', '8000.00', '9520.00');

-- Se generan facturas de ejemplo para las ventas.

INSERT INTO facturas (id_venta, numero_factura, cufe, enlace_qr, subtotal, total_descuento, monto_impuesto, monto_total) VALUES
(1, 'FAC-2026-0001', 'CUFE-SIMULADO-FT-0001', 'https://frescura.local/qr/FAC-2026-0001', '6200.00', '0.00', '1178.00', '7378.00'),
(2, 'FAC-2026-0002', 'CUFE-SIMULADO-FT-0002', 'https://frescura.local/qr/FAC-2026-0002', '6400.00', '0.00', '1216.00', '7616.00'),
(3, 'FAC-2026-0003', 'CUFE-SIMULADO-FT-0003', 'https://frescura.local/qr/FAC-2026-0003', '6600.00', '0.00', '1254.00', '7854.00'),
(4, 'FAC-2026-0004', 'CUFE-SIMULADO-FT-0004', 'https://frescura.local/qr/FAC-2026-0004', '6800.00', '0.00', '1292.00', '8092.00'),
(5, 'FAC-2026-0005', 'CUFE-SIMULADO-FT-0005', 'https://frescura.local/qr/FAC-2026-0005', '7000.00', '3500.00', '665.00', '4165.00'),
(6, 'FAC-2026-0006', 'CUFE-SIMULADO-FT-0006', 'https://frescura.local/qr/FAC-2026-0006', '7200.00', '0.00', '1368.00', '8568.00'),
(7, 'FAC-2026-0007', 'CUFE-SIMULADO-FT-0007', 'https://frescura.local/qr/FAC-2026-0007', '7400.00', '0.00', '1406.00', '8806.00'),
(8, 'FAC-2026-0008', 'CUFE-SIMULADO-FT-0008', 'https://frescura.local/qr/FAC-2026-0008', '7600.00', '0.00', '1444.00', '9044.00'),
(9, 'FAC-2026-0009', 'CUFE-SIMULADO-FT-0009', 'https://frescura.local/qr/FAC-2026-0009', '7800.00', '0.00', '1482.00', '9282.00'),
(10, 'FAC-2026-0010', 'CUFE-SIMULADO-FT-0010', 'https://frescura.local/qr/FAC-2026-0010', '8000.00', '4000.00', '760.00', '4760.00'),
(11, 'FAC-2026-0011', 'CUFE-SIMULADO-FT-0011', 'https://frescura.local/qr/FAC-2026-0011', '8200.00', '0.00', '1558.00', '9758.00'),
(12, 'FAC-2026-0012', 'CUFE-SIMULADO-FT-0012', 'https://frescura.local/qr/FAC-2026-0012', '8400.00', '0.00', '1596.00', '9996.00'),
(13, 'FAC-2026-0013', 'CUFE-SIMULADO-FT-0013', 'https://frescura.local/qr/FAC-2026-0013', '8600.00', '0.00', '1634.00', '10234.00'),
(14, 'FAC-2026-0014', 'CUFE-SIMULADO-FT-0014', 'https://frescura.local/qr/FAC-2026-0014', '8800.00', '0.00', '1672.00', '10472.00'),
(15, 'FAC-2026-0015', 'CUFE-SIMULADO-FT-0015', 'https://frescura.local/qr/FAC-2026-0015', '9000.00', '4500.00', '855.00', '5355.00'),
(16, 'FAC-2026-0016', 'CUFE-SIMULADO-FT-0016', 'https://frescura.local/qr/FAC-2026-0016', '9200.00', '0.00', '1748.00', '10948.00'),
(17, 'FAC-2026-0017', 'CUFE-SIMULADO-FT-0017', 'https://frescura.local/qr/FAC-2026-0017', '9400.00', '0.00', '1786.00', '11186.00'),
(18, 'FAC-2026-0018', 'CUFE-SIMULADO-FT-0018', 'https://frescura.local/qr/FAC-2026-0018', '9600.00', '0.00', '1824.00', '11424.00'),
(19, 'FAC-2026-0019', 'CUFE-SIMULADO-FT-0019', 'https://frescura.local/qr/FAC-2026-0019', '9800.00', '0.00', '1862.00', '11662.00'),
(20, 'FAC-2026-0020', 'CUFE-SIMULADO-FT-0020', 'https://frescura.local/qr/FAC-2026-0020', '10000.00', '5000.00', '950.00', '5950.00'),
(21, 'FAC-2026-0021', 'CUFE-SIMULADO-FT-0021', 'https://frescura.local/qr/FAC-2026-0021', '10200.00', '0.00', '1938.00', '12138.00'),
(22, 'FAC-2026-0022', 'CUFE-SIMULADO-FT-0022', 'https://frescura.local/qr/FAC-2026-0022', '10400.00', '0.00', '1976.00', '12376.00'),
(23, 'FAC-2026-0023', 'CUFE-SIMULADO-FT-0023', 'https://frescura.local/qr/FAC-2026-0023', '10600.00', '0.00', '2014.00', '12614.00'),
(24, 'FAC-2026-0024', 'CUFE-SIMULADO-FT-0024', 'https://frescura.local/qr/FAC-2026-0024', '10800.00', '0.00', '2052.00', '12852.00'),
(25, 'FAC-2026-0025', 'CUFE-SIMULADO-FT-0025', 'https://frescura.local/qr/FAC-2026-0025', '11000.00', '5500.00', '1045.00', '6545.00'),
(26, 'FAC-2026-0026', 'CUFE-SIMULADO-FT-0026', 'https://frescura.local/qr/FAC-2026-0026', '11200.00', '0.00', '2128.00', '13328.00'),
(27, 'FAC-2026-0027', 'CUFE-SIMULADO-FT-0027', 'https://frescura.local/qr/FAC-2026-0027', '11400.00', '0.00', '2166.00', '13566.00'),
(28, 'FAC-2026-0028', 'CUFE-SIMULADO-FT-0028', 'https://frescura.local/qr/FAC-2026-0028', '11600.00', '0.00', '2204.00', '13804.00'),
(29, 'FAC-2026-0029', 'CUFE-SIMULADO-FT-0029', 'https://frescura.local/qr/FAC-2026-0029', '11800.00', '0.00', '2242.00', '14042.00'),
(30, 'FAC-2026-0030', 'CUFE-SIMULADO-FT-0030', 'https://frescura.local/qr/FAC-2026-0030', '12000.00', '6000.00', '1140.00', '7140.00'),
(31, 'FAC-2026-0031', 'CUFE-SIMULADO-FT-0031', 'https://frescura.local/qr/FAC-2026-0031', '12200.00', '0.00', '2318.00', '14518.00'),
(32, 'FAC-2026-0032', 'CUFE-SIMULADO-FT-0032', 'https://frescura.local/qr/FAC-2026-0032', '12400.00', '0.00', '2356.00', '14756.00'),
(33, 'FAC-2026-0033', 'CUFE-SIMULADO-FT-0033', 'https://frescura.local/qr/FAC-2026-0033', '12600.00', '0.00', '2394.00', '14994.00'),
(34, 'FAC-2026-0034', 'CUFE-SIMULADO-FT-0034', 'https://frescura.local/qr/FAC-2026-0034', '12800.00', '0.00', '2432.00', '15232.00'),
(35, 'FAC-2026-0035', 'CUFE-SIMULADO-FT-0035', 'https://frescura.local/qr/FAC-2026-0035', '13000.00', '6500.00', '1235.00', '7735.00'),
(36, 'FAC-2026-0036', 'CUFE-SIMULADO-FT-0036', 'https://frescura.local/qr/FAC-2026-0036', '13200.00', '0.00', '2508.00', '15708.00'),
(37, 'FAC-2026-0037', 'CUFE-SIMULADO-FT-0037', 'https://frescura.local/qr/FAC-2026-0037', '13400.00', '0.00', '2546.00', '15946.00'),
(38, 'FAC-2026-0038', 'CUFE-SIMULADO-FT-0038', 'https://frescura.local/qr/FAC-2026-0038', '13600.00', '0.00', '2584.00', '16184.00'),
(39, 'FAC-2026-0039', 'CUFE-SIMULADO-FT-0039', 'https://frescura.local/qr/FAC-2026-0039', '13800.00', '0.00', '2622.00', '16422.00'),
(40, 'FAC-2026-0040', 'CUFE-SIMULADO-FT-0040', 'https://frescura.local/qr/FAC-2026-0040', '14000.00', '7000.00', '1330.00', '8330.00'),
(41, 'FAC-2026-0041', 'CUFE-SIMULADO-FT-0041', 'https://frescura.local/qr/FAC-2026-0041', '14200.00', '0.00', '2698.00', '16898.00'),
(42, 'FAC-2026-0042', 'CUFE-SIMULADO-FT-0042', 'https://frescura.local/qr/FAC-2026-0042', '14400.00', '0.00', '2736.00', '17136.00'),
(43, 'FAC-2026-0043', 'CUFE-SIMULADO-FT-0043', 'https://frescura.local/qr/FAC-2026-0043', '14600.00', '0.00', '2774.00', '17374.00'),
(44, 'FAC-2026-0044', 'CUFE-SIMULADO-FT-0044', 'https://frescura.local/qr/FAC-2026-0044', '14800.00', '0.00', '2812.00', '17612.00'),
(45, 'FAC-2026-0045', 'CUFE-SIMULADO-FT-0045', 'https://frescura.local/qr/FAC-2026-0045', '15000.00', '7500.00', '1425.00', '8925.00'),
(46, 'FAC-2026-0046', 'CUFE-SIMULADO-FT-0046', 'https://frescura.local/qr/FAC-2026-0046', '15200.00', '0.00', '2888.00', '18088.00'),
(47, 'FAC-2026-0047', 'CUFE-SIMULADO-FT-0047', 'https://frescura.local/qr/FAC-2026-0047', '15400.00', '0.00', '2926.00', '18326.00'),
(48, 'FAC-2026-0048', 'CUFE-SIMULADO-FT-0048', 'https://frescura.local/qr/FAC-2026-0048', '15600.00', '0.00', '2964.00', '18564.00'),
(49, 'FAC-2026-0049', 'CUFE-SIMULADO-FT-0049', 'https://frescura.local/qr/FAC-2026-0049', '15800.00', '0.00', '3002.00', '18802.00'),
(50, 'FAC-2026-0050', 'CUFE-SIMULADO-FT-0050', 'https://frescura.local/qr/FAC-2026-0050', '16000.00', '8000.00', '1520.00', '9520.00');
-- Se registran conductores y vehiculos para las entregas.

INSERT INTO conductores (nombre, numero_licencia, telefono, email, activo) VALUES
('Conductor 01', 'LIC-FT-1001', '3203000001', 'conductor01@frescura.com', 1),
('Conductor 02', 'LIC-FT-1002', '3203000002', 'conductor02@frescura.com', 1),
('Conductor 03', 'LIC-FT-1003', '3203000003', 'conductor03@frescura.com', 1),
('Conductor 04', 'LIC-FT-1004', '3203000004', 'conductor04@frescura.com', 1),
('Conductor 05', 'LIC-FT-1005', '3203000005', 'conductor05@frescura.com', 1),
('Conductor 06', 'LIC-FT-1006', '3203000006', 'conductor06@frescura.com', 1),
('Conductor 07', 'LIC-FT-1007', '3203000007', 'conductor07@frescura.com', 1),
('Conductor 08', 'LIC-FT-1008', '3203000008', 'conductor08@frescura.com', 1),
('Conductor 09', 'LIC-FT-1009', '3203000009', 'conductor09@frescura.com', 1),
('Conductor 10', 'LIC-FT-1010', '3203000010', 'conductor10@frescura.com', 1);

INSERT INTO vehiculos (placa, modelo, capacidad, estado) VALUES
('FTX-101', 'Camioneta de carga 1', 1100, 'Activo'),
('FTX-102', 'Camioneta de carga 2', 1200, 'Activo'),
('FTX-103', 'Camioneta de carga 3', 1300, 'Activo'),
('FTX-104', 'Camioneta de carga 4', 1400, 'Activo'),
('FTX-105', 'Camioneta de carga 5', 1500, 'Activo'),
('FTX-106', 'Camioneta de carga 6', 1600, 'Activo'),
('FTX-107', 'Camioneta de carga 7', 1700, 'Activo'),
('FTX-108', 'Camioneta de carga 8', 1800, 'Activo'),
('FTX-109', 'Camioneta de carga 9', 1900, 'Activo'),
('FTX-110', 'Camioneta de carga 10', 2000, 'Activo');

-- Se crean rutas y asignaciones de entrega.

INSERT INTO rutas_entrega (nombre_ruta, usuario_creacion, hora_salida_estimada, hora_llegada_estimada, estado) VALUES
('Ruta de entrega 01', 'Andres Felipe Castro', '2026-11-02 08:00:00', '2026-11-02 12:00:00', 'Planificada'),
('Ruta de entrega 02', 'Andres Felipe Castro', '2026-11-03 08:00:00', '2026-11-03 12:00:00', 'En Transito'),
('Ruta de entrega 03', 'Andres Felipe Castro', '2026-11-04 08:00:00', '2026-11-04 12:00:00', 'Completada'),
('Ruta de entrega 04', 'Andres Felipe Castro', '2026-11-05 08:00:00', '2026-11-05 12:00:00', 'Cancelada'),
('Ruta de entrega 05', 'Andres Felipe Castro', '2026-11-06 08:00:00', '2026-11-06 12:00:00', 'Planificada'),
('Ruta de entrega 06', 'Andres Felipe Castro', '2026-11-07 08:00:00', '2026-11-07 12:00:00', 'En Transito'),
('Ruta de entrega 07', 'Andres Felipe Castro', '2026-11-08 08:00:00', '2026-11-08 12:00:00', 'Completada'),
('Ruta de entrega 08', 'Andres Felipe Castro', '2026-11-09 08:00:00', '2026-11-09 12:00:00', 'Cancelada'),
('Ruta de entrega 09', 'Andres Felipe Castro', '2026-11-10 08:00:00', '2026-11-10 12:00:00', 'Planificada'),
('Ruta de entrega 10', 'Andres Felipe Castro', '2026-11-11 08:00:00', '2026-11-11 12:00:00', 'En Transito');

INSERT INTO asignaciones_entrega (id_ruta, id_vehiculo, id_conductor, usuario_asignacion, notas) VALUES
(1, 1, 1, 'Andres Felipe Castro', 'Asignacion de prueba'),
(2, 2, 2, 'Andres Felipe Castro', 'Asignacion de prueba'),
(3, 3, 3, 'Andres Felipe Castro', 'Asignacion de prueba'),
(4, 4, 4, 'Andres Felipe Castro', 'Asignacion de prueba'),
(5, 5, 5, 'Andres Felipe Castro', 'Asignacion de prueba'),
(6, 6, 6, 'Andres Felipe Castro', 'Asignacion de prueba'),
(7, 7, 7, 'Andres Felipe Castro', 'Asignacion de prueba'),
(8, 8, 8, 'Andres Felipe Castro', 'Asignacion de prueba'),
(9, 9, 9, 'Andres Felipe Castro', 'Asignacion de prueba'),
(10, 10, 10, 'Andres Felipe Castro', 'Asignacion de prueba');

-- Se relacionan las ventas con las rutas de entrega.

INSERT INTO ventas_ruta (id_ruta, id_venta, orden_entrega, direccion_destino, fecha_entrega, recibido_por, observaciones) VALUES
(1, 1, 1, 'Direccion de entrega del cliente 01', '2026-11-02 14:00:00', 'Cliente Frescura 01', 'Entrega de prueba'),
(2, 2, 1, 'Direccion de entrega del cliente 02', '2026-11-03 14:00:00', 'Cliente Frescura 02', 'Entrega de prueba'),
(3, 3, 1, 'Direccion de entrega del cliente 03', '2026-11-04 14:00:00', 'Cliente Frescura 03', 'Entrega de prueba'),
(4, 4, 1, 'Direccion de entrega del cliente 04', '2026-11-05 14:00:00', 'Cliente Frescura 04', 'Entrega de prueba'),
(5, 5, 1, 'Direccion de entrega del cliente 05', '2026-11-06 14:00:00', 'Cliente Frescura 05', 'Entrega de prueba'),
(6, 6, 1, 'Direccion de entrega del cliente 06', '2026-11-07 14:00:00', 'Cliente Frescura 06', 'Entrega de prueba'),
(7, 7, 1, 'Direccion de entrega del cliente 07', '2026-11-08 14:00:00', 'Cliente Frescura 07', 'Entrega de prueba'),
(8, 8, 1, 'Direccion de entrega del cliente 08', '2026-11-09 14:00:00', 'Cliente Frescura 08', 'Entrega de prueba'),
(9, 9, 1, 'Direccion de entrega del cliente 09', '2026-11-10 14:00:00', 'Cliente Frescura 09', 'Entrega de prueba'),
(10, 10, 1, 'Direccion de entrega del cliente 10', '2026-11-11 14:00:00', 'Cliente Frescura 10', 'Entrega de prueba'),
(1, 11, 2, 'Direccion de entrega del cliente 11', '2026-11-12 14:00:00', 'Cliente Frescura 11', 'Entrega de prueba'),
(2, 12, 2, 'Direccion de entrega del cliente 12', '2026-11-13 14:00:00', 'Cliente Frescura 12', 'Entrega de prueba'),
(3, 13, 2, 'Direccion de entrega del cliente 13', '2026-11-14 14:00:00', 'Cliente Frescura 13', 'Entrega de prueba'),
(4, 14, 2, 'Direccion de entrega del cliente 14', '2026-11-15 14:00:00', 'Cliente Frescura 14', 'Entrega de prueba'),
(5, 15, 2, 'Direccion de entrega del cliente 15', '2026-11-16 14:00:00', 'Cliente Frescura 15', 'Entrega de prueba'),
(6, 16, 2, 'Direccion de entrega del cliente 16', '2026-11-17 14:00:00', 'Cliente Frescura 16', 'Entrega de prueba'),
(7, 17, 2, 'Direccion de entrega del cliente 17', '2026-11-18 14:00:00', 'Cliente Frescura 17', 'Entrega de prueba'),
(8, 18, 2, 'Direccion de entrega del cliente 18', '2026-11-19 14:00:00', 'Cliente Frescura 18', 'Entrega de prueba'),
(9, 19, 2, 'Direccion de entrega del cliente 19', '2026-11-20 14:00:00', 'Cliente Frescura 19', 'Entrega de prueba'),
(10, 20, 2, 'Direccion de entrega del cliente 20', '2026-11-01 14:00:00', 'Cliente Frescura 20', 'Entrega de prueba'),
(1, 21, 3, 'Direccion de entrega del cliente 21', '2026-11-02 14:00:00', 'Cliente Frescura 21', 'Entrega de prueba'),
(2, 22, 3, 'Direccion de entrega del cliente 22', '2026-11-03 14:00:00', 'Cliente Frescura 22', 'Entrega de prueba'),
(3, 23, 3, 'Direccion de entrega del cliente 23', '2026-11-04 14:00:00', 'Cliente Frescura 23', 'Entrega de prueba'),
(4, 24, 3, 'Direccion de entrega del cliente 24', '2026-11-05 14:00:00', 'Cliente Frescura 24', 'Entrega de prueba'),
(5, 25, 3, 'Direccion de entrega del cliente 25', '2026-11-06 14:00:00', 'Cliente Frescura 25', 'Entrega de prueba'),
(6, 26, 3, 'Direccion de entrega del cliente 26', '2026-11-07 14:00:00', 'Cliente Frescura 26', 'Entrega de prueba'),
(7, 27, 3, 'Direccion de entrega del cliente 27', '2026-11-08 14:00:00', 'Cliente Frescura 27', 'Entrega de prueba'),
(8, 28, 3, 'Direccion de entrega del cliente 28', '2026-11-09 14:00:00', 'Cliente Frescura 28', 'Entrega de prueba'),
(9, 29, 3, 'Direccion de entrega del cliente 29', '2026-11-10 14:00:00', 'Cliente Frescura 29', 'Entrega de prueba'),
(10, 30, 3, 'Direccion de entrega del cliente 30', '2026-11-11 14:00:00', 'Cliente Frescura 30', 'Entrega de prueba'),
(1, 31, 4, 'Direccion de entrega del cliente 31', '2026-11-12 14:00:00', 'Cliente Frescura 31', 'Entrega de prueba'),
(2, 32, 4, 'Direccion de entrega del cliente 32', '2026-11-13 14:00:00', 'Cliente Frescura 32', 'Entrega de prueba'),
(3, 33, 4, 'Direccion de entrega del cliente 33', '2026-11-14 14:00:00', 'Cliente Frescura 33', 'Entrega de prueba'),
(4, 34, 4, 'Direccion de entrega del cliente 34', '2026-11-15 14:00:00', 'Cliente Frescura 34', 'Entrega de prueba'),
(5, 35, 4, 'Direccion de entrega del cliente 35', '2026-11-16 14:00:00', 'Cliente Frescura 35', 'Entrega de prueba'),
(6, 36, 4, 'Direccion de entrega del cliente 36', '2026-11-17 14:00:00', 'Cliente Frescura 36', 'Entrega de prueba'),
(7, 37, 4, 'Direccion de entrega del cliente 37', '2026-11-18 14:00:00', 'Cliente Frescura 37', 'Entrega de prueba'),
(8, 38, 4, 'Direccion de entrega del cliente 38', '2026-11-19 14:00:00', 'Cliente Frescura 38', 'Entrega de prueba'),
(9, 39, 4, 'Direccion de entrega del cliente 39', '2026-11-20 14:00:00', 'Cliente Frescura 39', 'Entrega de prueba'),
(10, 40, 4, 'Direccion de entrega del cliente 40', '2026-11-01 14:00:00', 'Cliente Frescura 40', 'Entrega de prueba'),
(1, 41, 5, 'Direccion de entrega del cliente 41', '2026-11-02 14:00:00', 'Cliente Frescura 41', 'Entrega de prueba'),
(2, 42, 5, 'Direccion de entrega del cliente 42', '2026-11-03 14:00:00', 'Cliente Frescura 42', 'Entrega de prueba'),
(3, 43, 5, 'Direccion de entrega del cliente 43', '2026-11-04 14:00:00', 'Cliente Frescura 43', 'Entrega de prueba'),
(4, 44, 5, 'Direccion de entrega del cliente 44', '2026-11-05 14:00:00', 'Cliente Frescura 44', 'Entrega de prueba'),
(5, 45, 5, 'Direccion de entrega del cliente 45', '2026-11-06 14:00:00', 'Cliente Frescura 45', 'Entrega de prueba'),
(6, 46, 5, 'Direccion de entrega del cliente 46', '2026-11-07 14:00:00', 'Cliente Frescura 46', 'Entrega de prueba'),
(7, 47, 5, 'Direccion de entrega del cliente 47', '2026-11-08 14:00:00', 'Cliente Frescura 47', 'Entrega de prueba'),
(8, 48, 5, 'Direccion de entrega del cliente 48', '2026-11-09 14:00:00', 'Cliente Frescura 48', 'Entrega de prueba'),
(9, 49, 5, 'Direccion de entrega del cliente 49', '2026-11-10 14:00:00', 'Cliente Frescura 49', 'Entrega de prueba'),
(10, 50, 5, 'Direccion de entrega del cliente 50', '2026-11-11 14:00:00', 'Cliente Frescura 50', 'Entrega de prueba');

-- Se comprueba que el proveedor 33 tenga el NIT solicitado.
SELECT id_proveedor, nombre, nit
FROM proveedores
WHERE id_proveedor = 33;

-- Se comprueba la cantidad de registros de las tablas principales.
SELECT 'proveedores' AS tabla, COUNT(*) AS total FROM proveedores
UNION ALL SELECT 'productos', COUNT(*) FROM productos
UNION ALL SELECT 'clientes', COUNT(*) FROM clientes
UNION ALL SELECT 'lotes_inventario', COUNT(*) FROM lotes_inventario
UNION ALL SELECT 'ventas', COUNT(*) FROM ventas;
