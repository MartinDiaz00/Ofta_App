-- Ofta App · Neon Postgres · ESQUEMA ADITIVO (NO BORRA NADA)
-- Requisitos de seguridad:
--   * NO DROP / DELETE / TRUNCATE.
--   * CREATE SCHEMA IF NOT EXISTS, CREATE TABLE IF NOT EXISTS, CREATE INDEX IF NOT EXISTS.
--   * INSERT ... ON CONFLICT DO NOTHING (aditivo/idempotente).
--   * NO tabla de usuarios/roles/logins; NO passwordHash/passwordSalt; NO secretos.
--   * SOLO datos ficticios. App sigue en Room (source-of-truth) + Google Drive PDF.
-- Conexión (secreto) NUNCA va aquí: NEON_DATABASE_URL en local.properties excluido, no en app.

CREATE SCHEMA IF NOT EXISTS ofta_app;

-- PacienteEntity (Room "pacientes") mirror
CREATE TABLE IF NOT EXISTS ofta_app.pacientes (
    id               text PRIMARY KEY,
    rut              text NOT NULL,
    "nombreCompleto" text NOT NULL,
    "fechaNacimiento" text,
    correo           text,
    "telefonoPrincipal" text,
    "telefonoSecundario" text,
    prevision        text DEFAULT 'Sin especificar',
    activo           boolean DEFAULT true,
    nombres          text,
    apellidos        text
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_ofta_pacientes_rut ON ofta_app.pacientes (rut);

-- ExamenEntity (Room "examenes") mirror; NO incluye password ni secretos.
CREATE TABLE IF NOT EXISTS ofta_app.examenes (
    id               text PRIMARY KEY,
    "pacienteId"     text REFERENCES ofta_app.pacientes (id),
    "tipoExamen"     text,
    fecha            text,
    hora             text,
    sucursal         text,
    profesional      text,
    "ojoEvaluado"    text,
    estado           text,
    observaciones    text,
    "creadoPorId"    text,
    "createdAt"      bigint,
    "updatedAt"      bigint,
    conclusion       text DEFAULT '',
    "agudezaVisualDerecha" text DEFAULT '',
    "agudezaVisualIzquierda" text DEFAULT '',
    "presionIntraocularDerecha" text DEFAULT '',
    "presionIntraocularIzquierda" text DEFAULT '',
    "refraccionEsferica" text DEFAULT '',
    "longitudAxial"  text DEFAULT '',
    sincronizacion   text DEFAULT 'PENDIENTE',
    "detalleSincronizacion" text DEFAULT '',
    "driveFileId"    text
);
CREATE INDEX IF NOT EXISTS ix_ofta_examenes_paciente ON ofta_app.examenes ("pacienteId");
CREATE INDEX IF NOT EXISTS ix_ofta_examenes_estado ON ofta_app.examenes (estado);
CREATE INDEX IF NOT EXISTS ix_ofta_examenes_fecha ON ofta_app.examenes (fecha);

-- DocumentoExamenEntity (Room "documentos_examen") mirror; solo METADATOS, no binarios.
CREATE TABLE IF NOT EXISTS ofta_app.documentos_examen (
    id               text PRIMARY KEY,
    "examenId"       text REFERENCES ofta_app.examenes (id),
    "nombreOriginal" text,
    "rutaInterna"    text,
    "mimeType"       text,
    "tamanoBytes"    bigint,
    "createdAt"      bigint
);
CREATE INDEX IF NOT EXISTS ix_ofta_documentos_examen ON ofta_app.documentos_examen ("examenId");

-- Smoke SINTÉTICO aditivo (no borra; no real). RUT canónico sintético válido módulo-11.
INSERT INTO ofta_app.pacientes (id, rut, "nombreCompleto", "fechaNacimiento", correo, "telefonoPrincipal", prevision, activo, nombres, apellidos)
VALUES ('neon-smoke-001', '12.345.678-5', 'Demo Neon Sintético', '1990-01-01', 'demo.neon@ofta-demo.test', '+56912345678', 'Sin especificar', true, 'Demo', 'Neon Sintético')
ON CONFLICT (id) DO NOTHING;
