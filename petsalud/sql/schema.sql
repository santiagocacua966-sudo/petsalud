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
