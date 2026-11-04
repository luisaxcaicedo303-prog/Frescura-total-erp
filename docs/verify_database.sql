-- =====================================================================================
-- verify_database.sql - Comprobaciones de coherencia para correr en MySQL 8 DESPUÉS de database.sql
--
-- Cada consulta devuelve las filas que VIOLAN una regla: lo esperado es que TODAS salgan vacías.
-- Fecha de referencia de los datos: 2026-10-30. Si corres esto otro día, reemplaza el literal
-- '2026-10-30' por CURDATE() en las consultas 3, 4, 5 y 6 (o ejecuta antes updateStatuses).
-- =====================================================================================
USE erp_frescura_total;

-- 1. Cantidad de cada lote = inicial - ventas NO canceladas - mermas
SELECT * FROM (
  SELECT l.id_lote, l.cantidad AS guardada,
         l.cantidad_inicial
           - COALESCE((SELECT SUM(d.cantidad_vendida) FROM detalles_venta d
                       JOIN ventas v ON v.id_venta = d.id_venta
                       WHERE d.id_lote = l.id_lote AND v.id_estado <> 5), 0)
           - COALESCE((SELECT SUM(m.cantidad_perdida) FROM registro_mermas m
                       WHERE m.id_lote = l.id_lote), 0) AS calculada
  FROM lotes_inventario l
) t WHERE ABS(guardada - calculada) > 0.001;

-- 2. Cantidades fuera de rango (negativas o mayores que la inicial)
SELECT id_lote FROM lotes_inventario WHERE cantidad < 0 OR cantidad > cantidad_inicial;

-- 3. Estado Disponible exige 8 días o más para vencer
SELECT id_lote FROM lotes_inventario WHERE id_estado = 1 AND DATEDIFF(fecha_vencimiento, '2026-10-30') < 8;

-- 4. Estado Próximo a Vencer exige entre 0 y 7 días
SELECT id_lote FROM lotes_inventario
WHERE id_estado = 2 AND (DATEDIFF(fecha_vencimiento, '2026-10-30') < 0 OR DATEDIFF(fecha_vencimiento, '2026-10-30') > 7);

-- 5. Estado Vencido exige fecha pasada; y todo lote con fecha pasada debe ser Vencido o Rechazado
SELECT id_lote FROM lotes_inventario WHERE id_estado = 3 AND DATEDIFF(fecha_vencimiento, '2026-10-30') >= 0;
SELECT id_lote FROM lotes_inventario WHERE DATEDIFF(fecha_vencimiento, '2026-10-30') < 0 AND id_estado NOT IN (3, 5);

-- 6. Lotes en cuarentena: exactamente un registro abierto; y registros abiertos solo en lotes en cuarentena
SELECT l.id_lote FROM lotes_inventario l
WHERE l.id_estado = 4
  AND (SELECT COUNT(*) FROM registro_cuarentena r WHERE r.id_lote = l.id_lote AND r.resuelta = FALSE) <> 1;
SELECT r.id_registro FROM registro_cuarentena r
JOIN lotes_inventario l ON l.id_lote = r.id_lote WHERE r.resuelta = FALSE AND l.id_estado <> 4;

-- 7. Mermas y inspecciones: la inspección de una merma debe ser del MISMO lote y de resultado Rechazado
SELECT m.id_registro FROM registro_mermas m
JOIN inspecciones_calidad i ON i.id_inspeccion = m.id_inspeccion
WHERE i.id_lote <> m.id_lote OR i.resultado <> 'Rechazado';

-- 8. Toda inspección Rechazada tiene exactamente una merma, y esa merma es igual a lo que quedaba (inicial - ventas)
SELECT i.id_inspeccion FROM inspecciones_calidad i
WHERE i.resultado = 'Rechazado'
  AND (SELECT COUNT(*) FROM registro_mermas m WHERE m.id_inspeccion = i.id_inspeccion) <> 1;
SELECT l.id_lote FROM lotes_inventario l
WHERE l.id_estado = 5
  AND (l.cantidad <> 0
       OR ABS(COALESCE((SELECT SUM(m.cantidad_perdida) FROM registro_mermas m WHERE m.id_lote = l.id_lote), 0)
              - (l.cantidad_inicial - COALESCE((SELECT SUM(d.cantidad_vendida) FROM detalles_venta d
                                                 JOIN ventas v ON v.id_venta = d.id_venta
                                                 WHERE d.id_lote = l.id_lote AND v.id_estado <> 5), 0))) > 0.001);

-- 9. Solo usuarios con rol Inspector inspeccionan, y el nombre coincide con el usuario
SELECT i.id_inspeccion FROM inspecciones_calidad i
JOIN usuarios u ON u.id_usuario = i.id_usuario JOIN roles r ON r.id_rol = u.id_rol
WHERE r.nombre_rol <> 'Inspector' OR u.nombre <> i.nombre_inspector;

-- 10. Ninguna venta de lote vencido, aún no ingresado, o dentro de su ventana de cuarentena
SELECT d.id_detalle FROM detalles_venta d
JOIN ventas v ON v.id_venta = d.id_venta JOIN lotes_inventario l ON l.id_lote = d.id_lote
WHERE DATE(v.fecha_venta) > l.fecha_vencimiento OR v.fecha_venta < l.fecha_ingreso;
SELECT d.id_detalle FROM detalles_venta d
JOIN ventas v ON v.id_venta = d.id_venta JOIN registro_cuarentena r ON r.id_lote = d.id_lote
WHERE v.fecha_venta >= r.fecha_registro AND (r.fecha_resolucion IS NULL OR v.fecha_venta <= r.fecha_resolucion);

-- 11. Descuento del 50% si y solo si al vender faltaban 7 días o menos
SELECT d.id_detalle FROM detalles_venta d
JOIN ventas v ON v.id_venta = d.id_venta JOIN lotes_inventario l ON l.id_lote = d.id_lote
WHERE (DATEDIFF(l.fecha_vencimiento, DATE(v.fecha_venta)) <= 7) <> (d.descuento_aplicado = 0.50);

-- 12. Aritmética de líneas y totales de venta; facturas iguales a su venta; ninguna factura para ventas canceladas
SELECT id_detalle FROM detalles_venta
WHERE ABS(subtotal - ROUND(cantidad_vendida * precio_unitario, 2)) > 0.011
   OR ABS(monto_descuento - ROUND(subtotal * descuento_aplicado, 2)) > 0.011
   OR ABS(monto_impuesto - ROUND((subtotal - monto_descuento) * tasa_impuesto, 2)) > 0.011
   OR ABS(total_linea - (subtotal - monto_descuento + monto_impuesto)) > 0.011;
SELECT v.id_venta FROM ventas v
WHERE ABS(v.subtotal - (SELECT SUM(subtotal) FROM detalles_venta WHERE id_venta = v.id_venta)) > 0.011
   OR ABS(v.total_descuento - (SELECT SUM(monto_descuento) FROM detalles_venta WHERE id_venta = v.id_venta)) > 0.011
   OR ABS(v.total_impuesto - (SELECT SUM(monto_impuesto) FROM detalles_venta WHERE id_venta = v.id_venta)) > 0.011
   OR ABS(v.monto_total - (v.subtotal - v.total_descuento + v.total_impuesto)) > 0.011;
SELECT v.id_venta FROM ventas v LEFT JOIN facturas f ON f.id_venta = v.id_venta
WHERE (v.id_estado = 5 AND f.id_factura IS NOT NULL)
   OR (v.id_estado <> 5 AND f.id_factura IS NULL)
   OR (f.id_factura IS NOT NULL AND (f.monto_total <> v.monto_total OR f.subtotal <> v.subtotal));

-- 13. Cada lote viene de un proveedor ACTIVO que sí suministra ese producto
SELECT l.id_lote FROM lotes_inventario l
WHERE NOT EXISTS (SELECT 1 FROM productos_proveedor p WHERE p.id_proveedor = l.id_proveedor AND p.id_producto = l.id_producto)
   OR l.id_proveedor IN (SELECT id_proveedor FROM proveedores WHERE activo = FALSE);

-- 14. Logística: estado de venta coherente con el de su ruta, y entregas posteriores a la venta
SELECT vr.id FROM ventas_ruta vr
JOIN ventas v ON v.id_venta = vr.id_venta JOIN rutas_entrega r ON r.id_ruta = vr.id_ruta
WHERE NOT ((r.estado = 'Completada'  AND v.id_estado = 4 AND vr.fecha_entrega IS NOT NULL AND vr.recibido_por IS NOT NULL)
        OR (r.estado = 'En Transito' AND v.id_estado = 3 AND vr.fecha_entrega IS NULL)
        OR (r.estado = 'Planificada' AND v.id_estado = 2 AND vr.fecha_entrega IS NULL));
SELECT vr.id FROM ventas_ruta vr JOIN ventas v ON v.id_venta = vr.id_venta
WHERE vr.fecha_entrega IS NOT NULL AND vr.fecha_entrega <= v.fecha_venta;
SELECT a.id_asignacion FROM asignaciones_entrega a
JOIN vehiculos v ON v.id_vehiculo = a.id_vehiculo JOIN conductores c ON c.id_conductor = a.id_conductor
WHERE v.estado <> 'Activo' OR c.activo = FALSE;

-- 15. Resumen de conteos (debe dar 50 en proveedores, productos, clientes y facturas; 56 lotes; 53 ventas)
SELECT 'proveedores' AS tabla, COUNT(*) AS total FROM proveedores
UNION ALL SELECT 'productos', COUNT(*) FROM productos
UNION ALL SELECT 'clientes', COUNT(*) FROM clientes
UNION ALL SELECT 'lotes_inventario', COUNT(*) FROM lotes_inventario
UNION ALL SELECT 'ventas', COUNT(*) FROM ventas
UNION ALL SELECT 'facturas', COUNT(*) FROM facturas;

-- 16. Bodega: el texto pasillo/estante de cada lote debe coincidir con el estante al que apunta id_estante
SELECT l.id_lote FROM lotes_inventario l
JOIN estantes_bodega e ON e.id_estante = l.id_estante
JOIN pasillos_bodega p ON p.id_pasillo = e.id_pasillo
WHERE l.pasillo <> p.codigo OR l.estante <> e.codigo;

-- 17. Bodega: ningún estante puede tener más posiciones ocupadas que su capacidad
SELECT e.id_estante FROM estantes_bodega e
JOIN lotes_inventario l ON l.id_estante = e.id_estante
GROUP BY e.id_estante, e.capacidad_posiciones
HAVING SUM(l.posiciones_ocupadas) > e.capacidad_posiciones;

-- 18. Bodega: el lote debe estar en un pasillo de la sección que corresponde a la categoría de su producto
SELECT l.id_lote FROM lotes_inventario l
JOIN productos pr ON pr.id_producto = l.id_producto
JOIN categorias_producto c ON c.id_categoria = pr.id_categoria
JOIN estantes_bodega e ON e.id_estante = l.id_estante
JOIN pasillos_bodega p ON p.id_pasillo = e.id_pasillo
JOIN secciones_bodega s ON s.id_seccion = p.id_seccion
WHERE LOWER(c.nombre) <> LOWER(s.nombre)
  AND NOT (c.nombre = 'Panaderia' AND s.nombre = 'Panadería')
  AND NOT (c.nombre = 'Lacteos' AND s.nombre = 'Lácteos');
-- 19. Ventas: la tasa de IVA de cada detalle debe ser la tasa de la categoría del producto vendido
SELECT d.id_detalle FROM detalles_venta d
JOIN lotes_inventario l ON l.id_lote = d.id_lote
JOIN productos p ON p.id_producto = l.id_producto
JOIN categorias_producto c ON c.id_categoria = p.id_categoria
WHERE d.tasa_impuesto <> c.tasa_iva;

-- 20. Clientes: el documento con dígito de verificación (guion) debe ser NIT
SELECT id_cliente FROM clientes WHERE documento LIKE '%-%' AND tipo_documento <> 'NIT';

-- 21. Facturas: el QR guarda el texto de simulación con el número y el CUFE de la factura
SELECT id_factura FROM facturas
WHERE enlace_qr NOT LIKE 'SIMULACION ACADEMICA%'
   OR enlace_qr NOT LIKE CONCAT('%', numero_factura, '%')
   OR enlace_qr NOT LIKE CONCAT('%', cufe);
