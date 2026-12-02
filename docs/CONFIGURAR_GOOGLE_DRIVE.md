# Configuración y prueba de Google Drive

**Ofta App · MG Ingeniería · datos ficticios.** OAuth 2.0 + Google Sign-In **Credential Manager** + **AuthorizationClient**, Google Drive API v3, alcance mínimo **`https://www.googleapis.com/auth/drive.file`**. No se solicita acceso a todo Drive. Drive transporta solo PDF; FHIR es independiente y no forma parte de esta integración.

No se necesitan `google-services.json`, contraseña Google, API key, client secret, refresh token ni token embebido. No escribas credenciales en Kotlin, README, logs o commits. No incluir `local.properties`, `secrets.properties`, `keystore.properties`, `.env`, `.jks`, `.p12`, `.pfx`. El **ID de cliente web público** no es secreto, pero se configura por entorno.

## Pendiente manual del titular

Si no hay credencial, **detén solo la parte Drive**: estado `NO_CONFIGURADO`/`Google Drive no configurado`, no se inventa sincronización, Room/PDF siguen funcionando y la sincronización queda pendiente. No solicites contraseñas. El titular debe realizar los siguientes pasos él mismo:

1. En **Google Cloud Console**, crear/seleccionar proyecto; habilitar **Google Drive API**; configurar consent screen, scopes y usuarios de prueba si aplica.
2. Crear cliente **OAuth Android**: paquete exacto `com.equipo7.oftaapp`; registrar **SHA-1** del certificado debug y, para release firmada, SHA-1 del certificado real; `./gradlew.bat signingReport`. No registrar secreto en app.
3. Crear cliente **OAuth Web** para Credential Manager `serverClientId`; obtener **ID de cliente web público**. No confundirlo con client secret; no existe secreto que pegar en Android.
4. En `OftaAppKotlin/local.properties` (excluido Git) o variable `GOOGLE_WEB_CLIENT_ID`, poner únicamente ese ID. Alternativa sin persistir:

```powershell
./gradlew.bat assembleDebug -PGOOGLE_WEB_CLIENT_ID=TU_ID_DE_CLIENTE_WEB_PUBLICO
```

```properties
GOOGLE_WEB_CLIENT_ID=TU_ID_DE_CLIENTE_WEB_PUBLICO
```

5. Recompilar. En **Mi perfil → Cuenta → Conectar Google Drive**, el titular inicia sesión y selecciona la cuenta autorizada **él mismo** y acepta `drive.file`. El recorrido sugiere elegir `martin.dg006@gmail.com`, pero la app no incrusta ni compara esa cuenta ni solicita su contraseña. Si no se concede acceso, no se marca conectado. OftaApp no hace login Google real para acceso interno; Credential Manager selecciona cuenta y AuthorizationClient concede acceso Drive.
6. Conectividad, dispositivo/emulador con Play services soportado. Sin conexión, trabajo persistente `PENDIENTE`; al volver red se reintenta. Token expirado/revocado → `ERROR`, volver a conectar. Cuota/espacio → `ERROR`, mensaje claro, no ocultar. `Cancelled` → `ERROR/PENDIENTE`, no `SINCRONIZADO`.

## Jerarquía exacta y nombres

```text
Ofta App/
└── Pacientes/
    └── Apellidos Nombres - 12.345.678-5/
        └── Examen_2026-12-02_0930.pdf
```

`Apellidos Nombres` usa apellidos + nombres; `RUT` canónico `12.345.678-5`. Archivo `Examen_AAAA-MM-DD_HHmm.pdf`, fecha/hora del examen, padding; `HHmm`. Carpetas raíz y `Pacientes` son creadas por la app y reutilizadas por nombre + parent. Carpeta paciente se busca por `appProperties.rutNormalizado`, no por nombre; renombrar paciente actualiza nombre sin duplicar; RUT canónico distingue homónimos. Archivo por `appProperties.examenId` o nombre exacto; `PATCH` actualiza mismo archivo, no segunda copia. Reintentos idempotentes.

Sanitiza `/`, `\`, `:`, `*`, `?`, `"`, `<`, `>`, `|`, controles; longitud; prohibidos; nombres vacíos fallback. No se envía nada a otros destinos en esta integración ni documentos adjuntos originales, solo **PDF generado**. No se leen tokens/datos en tests. Privacidad: `allowBackup=false`, FileProvider limitado, logs sin datos.

## WorkManager, estados, reintentos

Flujo: Room/PDF local → `DriveSyncScheduler` trabajo único por `examenId`, red, `ExistingWorkPolicy.REPLACE`, tag, backoff exponencial → `DriveUploadWorker` → regenerar PDF → `GoogleDriveRepository` → `GoogleDriveService` → actualizar `ExamenDao`. No bloquea guardado Room; no local se llama `SINCRONIZADO`.

- **`PENDIENTE`**: no configurado, offline, espera red, retry, procesando; PDF local conservado.
- **`SINCRONIZADO`**: Drive confirmó ID tras subida/actualización real; icono `CloudDone` + texto.
- **`ERROR`**: token revocado/expirado, cuota, permisos, configuración o retries agotados; icono `CloudOff` + texto; no inferir éxito.
- Token expirado `TokenDriveInvalidoException`, invalida token y permite reconectar; red `RedDriveException`, retry; cuota `CuotaDriveException`, no retry indefinido; red/temporal vs definitivo. Mensajes españoles, no body clínico ni token.
- `ExamenRepository.sincronizarPendentes`, `DriveSyncScheduler.programar`, conexión perfil reintentan; `cancelarRespaldos` cancela tags; logout cancela + `desconectar`, limpia token/cache; no acceso compartido con siguiente usuario. `drive.file` limita app-created/authorized files.

## Probar sin cuenta real

`GoogleDriveServiceTest` usa **MockWebServer/cliente simulado** `ProveedorTokenGoogleDrive`; verifica búsqueda/creación raíz/paciente, RUT, nombres, resumable PATCH/no duplicado, sanitización, 401, cuota, red; no toca cuenta real. `ExamenRepositoryTest` usa `DriveSyncScheduler` mock; no llamadas Drive UI. WorkManager no prueba OAuth real en CI. Tests PDF instrumentados separados. `./gradlew.bat testDebugUnitTest`.

## Prueba manual del titular

1. APK + `GOOGLE_WEB_CLIENT_ID`, SHA1, API + OAuth.
2. `Mi perfil → Cuenta`, conectar, revisar scope `drive.file`, aceptar.
3. Crear examen ficticio, esperar `SINCRONIZADO` (no inferir por ausencia de error).
4. Verificar `Ofta App/Pacientes/Apellidos Nombres - RUT/Examen_AAAA-MM-DD_HHmm.pdf`, abrir PDF, footer, fecha/hora.
5. Reintentar/editar sin duplicados; sin red offline + reintentar; revocar token → `ERROR` + reconectar; cuota clara; no hay destino alternativo.
6. PDF manual compartido otra app es acción del usuario, no envío adicional por Ofta App.
