# Neon Postgres · Ofta App · SOLO ADITIVO · SIN SECRETOS EN APP

## Estado honesto
- **App Android = Room (SQLite) source-of-truth + Google Drive PDF**, funciona hoy. **Neon NO está conectada a la app.**
- Requisitos previos chocan con app→Neon directo: **sin APIs nuevas, sin Firebase, sin secretos, Room source-of-truth, solo datos ficticios, preservar roles/login, no `passwordHash/passwordSalt`**.
- Una `connection string` de Neon con **contraseña** **NO** puede incrustarse en **APK** (extraíble). **No se guarda en código/README/commits/logs/salida.**
- **No se borra nada**: `CREATE … IF NOT EXISTS`, `INSERT … ON CONFLICT DO NOTHING`. Sin `DROP/DELETE/TRUNCATE`. No tabla `usuarios`. No roles/login.
- App→Neon real + seguro requiere **backend** (o RLS + clave pública segura); no se hace a ciegas y **no se garantiza “siempre funcionar”**.

## Si pegas una connection string con contraseña: ROTA
Si la pusiste en chat/email, **revoca/rota ya** en Neon la contraseña `npg_…`. Luego pon la nueva **tú** en:
`local.properties` (excluido por `.gitignore`, **no imprimir**, **no subir**, **no APK**):
```properties
NEON_DATABASE_URL=postgresql://USUARIO:NUEVA_PASS@HOST.neon.tech/neondb?sslmode=require&channel_binding=require
```
No pongas `neondb_owner` + password en Android. No se usa en Gradle `buildConfigField`. No se guarda en `google-services.json`. No se sincroniza `passwordHash/passwordSalt`.

## Provisionar (aditivo) sin imprimir secreto
```powershell
# Node 18+ ; no npm.ps1 en Windows PS 5.1:
C:\Program Files\nodejs\npm.cmd install postgres
node tools/neon-provision.mjs
```
Lee `NEON_DATABASE_URL` de entorno o `local.properties`, aplica `docs/neon_additive.sql`, inserta sintético `ON CONFLICT DO NOTHING`, imprime solo recuentos agregados. **No imprime secretos.**

## Esquema
- `ofta_app.pacientes` (mirror `PacienteEntity`; único `rut`).
- `ofta_app.examenes` (mirror `ExamenEntity`; **sin** secretos; clínico opcional como texto; `sincronizacion`, `driveFileId`).
- `ofta_app.documentos_examen` (solo metadatos; no binarios).
- Sintético: `neon-smoke-001`, `12.345.678-5`, `+56912345678`, `demo.neon@ofta-demo.test`. Nada real. (No `+56911111111`/`+56955555555`.)

## App→Neon (si algún día se aprueba revertir límites)
Room sigue source-of-truth; outbox aditivo; `ON CONFLICT`; **sin** `DELETE`; `ON DELETE CASCADE` solo app-local existente, no se toca; `drive.file` Drive independiente; sin imprimir secretos; sin enviar datos reales. Preferir **backend/RLS**; **no** `neondb_owner` + `npg_…` en APK.
