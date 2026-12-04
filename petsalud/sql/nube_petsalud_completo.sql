-- PetSalud: esquema + datos de prueba en un solo archivo (para la nube)
CREATE DATABASE IF NOT EXISTS petsalud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE petsalud;

-- =============================================================================
-- PETSALUD · MODELO ENTIDAD-RELACIÓN (MER) PARA MYSQL 8 EN LA NUBE (RAILWAY/AIVEN)
-- Clínica Veterinaria PetSalud S.A.S. - Bucaramanga, Santander
-- =============================================================================

-- Conexion en UTF-8 completo: sin esto, al importar desde la consola de MySQL
-- (o XAMPP en Windows) las tildes y la ñ se guardan dañadas (ej. 'SofÃ­a').
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS detalles_formula;
DROP TABLE IF EXISTS vacunas_aplicadas;
DROP TABLE IF EXISTS consultas;
DROP TABLE IF EXISTS citas;
DROP TABLE IF EXISTS medicamentos;
DROP TABLE IF EXISTS mascotas;
DROP TABLE IF EXISTS usuarios;
DROP TABLE IF EXISTS roles;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Tabla roles (5 roles del sistema)
CREATE TABLE roles (
    id_rol BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_rol VARCHAR(30) NOT NULL UNIQUE,
    descripcion VARCHAR(150)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Tabla usuarios (Administradores, Recepcionistas, Veterinarios, Auxiliares y Propietarios)
CREATE TABLE usuarios (
    id_usuario BIGINT AUTO_INCREMENT PRIMARY KEY,
    documento VARCHAR(15) NOT NULL UNIQUE,
    nombre_completo VARCHAR(120) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    telefono VARCHAR(15),
    password_hash VARCHAR(60) NOT NULL,
    tarjeta_profesional VARCHAR(20),
    activo TINYINT(1) NOT NULL DEFAULT 1,
    fecha_registro DATETIME NOT NULL,
    id_rol BIGINT NOT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Tabla mascotas (Ficha clínica única y código MAS-#### para QR)
CREATE TABLE mascotas (
    id_mascota BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_mascota VARCHAR(8) NOT NULL UNIQUE,
    nombre VARCHAR(40) NOT NULL,
    especie VARCHAR(20) NOT NULL,
    raza VARCHAR(40),
    sexo VARCHAR(10) NOT NULL,
    fecha_nacimiento DATE,
    peso_kg DECIMAL(5,2) NOT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    id_propietario BIGINT NOT NULL,
    CONSTRAINT fk_mascota_propietario FOREIGN KEY (id_propietario) REFERENCES usuarios(id_usuario),
    CONSTRAINT chk_mascota_peso CHECK (peso_kg > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Tabla citas
CREATE TABLE citas (
    id_cita BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_cita VARCHAR(8) NOT NULL UNIQUE,
    fecha_hora DATETIME NOT NULL,
    tipo VARCHAR(25) NOT NULL,
    motivo VARCHAR(255),
    estado VARCHAR(20) NOT NULL,
    motivo_cancelacion VARCHAR(255),
    id_mascota BIGINT NOT NULL,
    id_veterinario BIGINT NOT NULL,
    CONSTRAINT fk_cita_mascota FOREIGN KEY (id_mascota) REFERENCES mascotas(id_mascota),
    CONSTRAINT fk_cita_veterinario FOREIGN KEY (id_veterinario) REFERENCES usuarios(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Tabla consultas
CREATE TABLE consultas (
    id_consulta BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_consulta VARCHAR(8) NOT NULL UNIQUE,
    tipo_atencion VARCHAR(25) NOT NULL,
    fecha_hora_llegada DATETIME NOT NULL,
    peso_kg DECIMAL(5,2),
    temperatura_c DECIMAL(4,1),
    anamnesis TEXT,
    diagnostico TEXT,
    tratamiento TEXT,
    estado VARCHAR(25) NOT NULL,
    valor_consulta DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    metodo_pago VARCHAR(20),
    fecha_pago DATETIME,
    id_mascota BIGINT NOT NULL,
    id_veterinario BIGINT NOT NULL,
    id_recepcionista BIGINT NOT NULL,
    id_auxiliar BIGINT NULL,
    id_cita BIGINT NULL UNIQUE,
    CONSTRAINT fk_consulta_mascota FOREIGN KEY (id_mascota) REFERENCES mascotas(id_mascota),
    CONSTRAINT fk_consulta_veterinario FOREIGN KEY (id_veterinario) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_consulta_recepcionista FOREIGN KEY (id_recepcionista) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_consulta_auxiliar FOREIGN KEY (id_auxiliar) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_consulta_cita FOREIGN KEY (id_cita) REFERENCES citas(id_cita)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Tabla medicamentos (Inventario de farmacia: medicamentos, vacunas e insumos)
CREATE TABLE medicamentos (
    id_medicamento BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_sku VARCHAR(10) NOT NULL UNIQUE,
    nombre VARCHAR(80) NOT NULL,
    presentacion VARCHAR(60),
    tipo VARCHAR(20) NOT NULL,
    stock_actual INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL DEFAULT 5,
    precio_unitario DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fecha_vencimiento DATE NOT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT chk_med_stock CHECK (stock_actual >= 0),
    CONSTRAINT chk_med_min CHECK (stock_minimo >= 0),
    CONSTRAINT chk_med_precio CHECK (precio_unitario >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Tabla vacunas_aplicadas
CREATE TABLE vacunas_aplicadas (
    id_vacuna BIGINT AUTO_INCREMENT PRIMARY KEY,
    lote VARCHAR(20) NOT NULL,
    fecha_aplicacion DATE NOT NULL,
    fecha_proxima_dosis DATE,
    valor DECIMAL(12,2) NOT NULL,
    id_mascota BIGINT NOT NULL,
    id_consulta BIGINT NOT NULL,
    id_veterinario BIGINT NOT NULL,
    id_medicamento BIGINT NOT NULL,
    CONSTRAINT fk_vacuna_mascota FOREIGN KEY (id_mascota) REFERENCES mascotas(id_mascota),
    CONSTRAINT fk_vacuna_consulta FOREIGN KEY (id_consulta) REFERENCES consultas(id_consulta),
    CONSTRAINT fk_vacuna_veterinario FOREIGN KEY (id_veterinario) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_vacuna_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Tabla detalles_formula
CREATE TABLE detalles_formula (
    id_detalle BIGINT AUTO_INCREMENT PRIMARY KEY,
    cantidad INT NOT NULL,
    dosis VARCHAR(120) NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    entregado TINYINT(1) NOT NULL DEFAULT 0,
    id_consulta BIGINT NOT NULL,
    id_medicamento BIGINT NOT NULL,
    CONSTRAINT fk_detalle_consulta FOREIGN KEY (id_consulta) REFERENCES consultas(id_consulta),
    CONSTRAINT fk_detalle_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento),
    CONSTRAINT chk_detalle_cant CHECK (cantidad > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== DATOS DE PRUEBA =====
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
