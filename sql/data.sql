-- =============================================================================
-- PETSALUD · DATOS SEMILLA FICTICIOS PARA SPRINT 1 (LEY 1581 DE 2012)
-- Clínica Veterinaria PetSalud S.A.S. · Cabecera del Llano, Bucaramanga
-- =============================================================================

-- Conexion en UTF-8 completo: sin esto, al importar desde la consola de MySQL
-- (o XAMPP en Windows) las tildes y la ñ se guardan dañadas (ej. 'SofÃ­a').
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 1. Inserción de los 5 Roles obligatorios
INSERT INTO roles (id_rol, nombre_rol, descripcion) VALUES
(1, 'ADMIN', 'Administrador general del sistema, usuarios, inventario y dashboard'),
(2, 'RECEPCIONISTA', 'Gestión de citas, recepción de pacientes, registro de mascotas y caja'),
(3, 'VETERINARIO', 'Atención clínica, diagnóstico, formulación médica y vacunación'),
(4, 'AUXILIAR_FARMACIA', 'Control de inventario de farmacia, alertas y entrega de fórmulas'),
(5, 'PROPIETARIO', 'Dueño de mascotas con acceso a portal, citas, carné QR y fórmulas');

-- 2. Inserción de Usuarios Iniciales (Todos con hash BCrypt $2a$10$ real y verificado)
-- Clave general de prueba: PetSalud2026
-- Clave de Laura (Propietaria): Laura2026
-- Clave de Paula (Auxiliar inactiva para probar SDD-05): Paula2026
INSERT INTO usuarios (id_usuario, documento, nombre_completo, correo, telefono, password_hash, tarjeta_profesional, activo, fecha_registro, id_rol) VALUES
(1, '1098100001', 'Carlos Andrés Mendoza', 'admin@petsalud.com', '3152001001', '$2a$10$XJ8X3wmHiHnW9Q4iADzKaewxOYk1AnVXwToBnAOXdn4FVky7iGZ4u', NULL, 1, '2026-11-13 08:00:00', 1),
(2, '1098100002', 'Sofía Valentina Rincón', 'recepcion@petsalud.com', '3152001002', '$2a$10$XJ8X3wmHiHnW9Q4iADzKaewxOYk1AnVXwToBnAOXdn4FVky7iGZ4u', NULL, 1, '2026-11-13 08:05:00', 2),
(3, '1098100003', 'Dra. Ana María Gómez', 'vet@petsalud.com', '3152001003', '$2a$10$XJ8X3wmHiHnW9Q4iADzKaewxOYk1AnVXwToBnAOXdn4FVky7iGZ4u', 'TP-12345', 1, '2026-11-13 08:10:00', 3),
(4, '1098100004', 'Dr. Julián David Herrera', 'vet2@petsalud.com', '3152001004', '$2a$10$XJ8X3wmHiHnW9Q4iADzKaewxOYk1AnVXwToBnAOXdn4FVky7iGZ4u', 'TP-67890', 1, '2026-11-13 08:12:00', 3),
(5, '1098100005', 'Camila Andrea Torres', 'farmacia@petsalud.com', '3152001005', '$2a$10$XJ8X3wmHiHnW9Q4iADzKaewxOYk1AnVXwToBnAOXdn4FVky7iGZ4u', NULL, 1, '2026-11-13 08:15:00', 4),
(6, '1098100006', 'Paula Andrea Rey', 'paula.inactiva@petsalud.com', '3152001006', '$2a$10$T800PN58qGxhy0u2uF9LqupSfHGx.B.2HjP8EAanVQ5ZbGCQgQBPy', NULL, 0, '2026-11-13 08:18:00', 4),
(7, '1098765432', 'Laura Camila Suárez', 'laura@mail.com', '3004567890', '$2a$10$NXQh9DgDcD1gclma1CI.UO96p9tOZEP2xni6BmbgJsc8gIsy5TnOa', NULL, 1, '2026-11-13 08:20:00', 5);

-- 3. Inserción de Medicamentos, Vacunas e Insumos (Incluye ítems para probar alertas SDD-09)
INSERT INTO medicamentos (id_medicamento, codigo_sku, nombre, presentacion, tipo, stock_actual, stock_minimo, precio_unitario, fecha_vencimiento, activo) VALUES
(1, 'MED-0001', 'Vacuna Antirrábica Canina/Felina', 'Frasco monodosis 1 ml', 'VACUNA', 40, 10, 45000.00, '2027-08-15', 1),
(2, 'MED-0002', 'Vacuna Polivalente Séxtuple', 'Frasco monodosis 1 ml', 'VACUNA', 28, 8, 65000.00, '2027-06-30', 1),
(3, 'MED-0003', 'Amoxicilina + Ácido Clavulánico 250mg', 'Caja x 14 tabletas', 'MEDICAMENTO', 100, 15, 28000.00, '2027-05-20', 1),
(4, 'MED-0004', 'Meloxicam Veterinario 2mg', 'Blíster x 10 tabletas', 'MEDICAMENTO', 3, 8, 22000.00, '2027-03-10', 1),
(5, 'MED-0005', 'Doxiciclina 100mg Vet', 'Caja x 20 tabletas', 'MEDICAMENTO', 18, 6, 34000.00, '2026-12-05', 1),
(6, 'MED-0006', 'Jeringa Desechable 3ml Aguja 21G', 'Unidad estéril', 'INSUMO', 250, 50, 1500.00, '2028-01-15', 1),
(7, 'MED-0007', 'Antiparasitario Interno Total', 'Tableta masticable', 'MEDICAMENTO', 4, 10, 19500.00, '2026-12-10', 1);

-- 4. Inserción de Mascotas iniciales (Propietaria Laura Suárez)
INSERT INTO mascotas (id_mascota, codigo_mascota, nombre, especie, raza, sexo, fecha_nacimiento, peso_kg, activo, id_propietario) VALUES
(1, 'MAS-0001', 'Toby', 'PERRO', 'Criollo', 'MACHO', '2024-03-15', 12.50, 1, 7),
(2, 'MAS-0002', 'Luna', 'GATO', 'Siamés', 'HEMBRA', '2025-01-10', 4.20, 1, 7);
