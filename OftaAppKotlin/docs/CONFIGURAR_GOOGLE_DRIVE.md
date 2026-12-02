# Configurar Google Drive

## 1. Configuración de Google Cloud

1. Crea o selecciona un proyecto en Google Cloud Console.
2. Habilita **Google Drive API**.
3. Configura la pantalla de consentimiento OAuth y publica la app o agrega los usuarios de prueba necesarios.
4. Crea un cliente OAuth **Android** con el package name `com.equipo7.oftaapp` y la huella SHA-1 del certificado de la variante que se instalará.
5. Crea también un cliente OAuth de tipo **Web**. Copia su **client ID** a la configuración local de compilación como `GOOGLE_WEB_CLIENT_ID`.
6. El campo quedará disponible como `BuildConfig.GOOGLE_WEB_CLIENT_ID`. Si está ausente o vacío, el repositorio informa Drive como **no configurado** y no intenta seleccionar una cuenta.

El client ID identifica el cliente OAuth y no es un secreto. **No agregues un client secret, access token, refresh token ni credenciales de una cuenta al código, recursos, documentación o control de versiones.** No se solicita acceso offline ni se guarda refresh token.

## 2. Dependencias externas requeridas

Esta integración no modifica Gradle. La integración principal debe asegurar estas dependencias en el catálogo/módulo:

- `androidx.credentials:credentials`
- `androidx.credentials:credentials-play-services-auth`
- `com.google.android.libraries.identity.googleid:googleid`
- `androidx.work:work-runtime-ktx`
- `com.google.android.gms:play-services-auth` (ya presente)
- `androidx.security:security-crypto` (ya presente)

`Credential Manager` requiere Google Play services para la opción de cuentas Google utilizada aquí. WorkManager debe poder inicializarse con la configuración estándar de la app.

## 3. Por qué se usan dos APIs de Google

La combinación cumple dos responsabilidades diferentes:

1. **Credential Manager / Google Sign-In** muestra el selector de cuentas. Se construye un `GetCredentialRequest` con `GetGoogleIdOption`, usando el client ID web y `setFilterByAuthorizedAccounts(false)`. `GoogleIdTokenCredential` permite identificar la cuenta elegida. Su **ID token no es un access token de Drive y no se envía a Drive**.
2. **AuthorizationClient** recibe esa cuenta en `AuthorizationRequest.setAccount(...)` y solicita un access token con el único scope:
   `https://www.googleapis.com/auth/drive.file`.

El scope `drive.file` limita el acceso a los archivos creados o abiertos por esta app. No se usa el scope amplio `drive`. El access token y la cuenta seleccionada se guardan únicamente en `EncryptedSharedPreferences` con clave maestra de Android Keystore. Si el almacenamiento cifrado no puede inicializarse, la conexión falla de forma explícita: no existe almacenamiento de credenciales en texto plano.

## 4. Jerarquía e idempotencia

La app busca o crea esta estructura:

```text
Ofta App/
└── Pacientes/
    └── Apellidos Nombres - RUT canónico/
        └── Examen_AAAA-MM-DD_HHmm.pdf
```

- El parámetro heredado `carpetaRaizId` de `GoogleDriveService` es el contenedor opcional de `Ofta App`; `root` significa Mi unidad. Si la app recibe `GOOGLE_DRIVE_PARENT_FOLDER_ID`, `Ofta App` se crea dentro de ese contenedor.
- `Ofta App` y `Pacientes` se buscan por nombre, tipo carpeta, padre y estado no eliminado.
- La carpeta del paciente se busca por `appProperties.rutNormalizado`, nunca por el ID interno del paciente. Si el nombre visible cambia, se actualiza con `PATCH`.
- El PDF se busca dentro de la carpeta del paciente por `appProperties.examenId` **o** por su nombre. Si ya existe, la subida reanudable comienza con `PATCH`; solamente se usa `POST` cuando no existe. El ID devuelto se persiste en `ExamenOftalmologico.driveFileId`.
- Se reemplazan `/ \ : * ? " < > |` y caracteres de control en nombres visibles, con longitudes acotadas. Los identificadores de `appProperties` no se sanitizan como nombres.

## 5. APIs de integración

### Autorización desde Perfil

La API recomendada es:

- `GoogleDriveRepository.conectar(activity): Result<PendingIntent?>`
- `GoogleDriveRepository.completarConexion(intent)` (sin cambios)
- `GoogleDriveRepository.estado()` (sin cambios)
- `GoogleDriveRepository.desconectar()` (sin cambios)

`conectar` necesita la `Activity` visible porque Credential Manager no debe mostrar UI con un `Application`. La UI actual debe cambiar la llamada antigua `repositorio.conectar()` por `repositorio.conectar(actividad)` y seguir lanzando el `PendingIntent` devuelto con `StartIntentSenderForResult`, como ya hace. La sobrecarga sin argumentos queda solo para compatibilidad de compilación y devuelve un error explícito; no omite la selección de cuenta.

También se deben retirar de Perfil los textos heredados que anuncian «respaldo local activo»: ese fallback ya no representa sincronización. `EstadoGoogleDrive.detalle` contiene un texto seguro para mostrar.

### Programar una subida desde ExamenRepository

Después de guardar o editar el examen y sus documentos:

```kotlin
DriveSyncScheduler(context).programar(examen.id)
```

El scheduler actualiza el examen a `PENDIENTE` y usa trabajo único por `examenId`, `NetworkType.CONNECTED`, política `REPLACE` y backoff exponencial. Su input contiene solamente `examenId`. El flujo antiguo de corrutinas y `GoogleDriveRepository.guardarExamen(pacienteId, ...)` quedó obsoleto y falla deliberadamente: no debe mantenerse en paralelo porque podría duplicar trabajos. Al integrar el scheduler, `ExamenRepository.cancelarRespaldos()` también debe llamar a `DriveSyncScheduler.cancelarTodos()` para conservar el comportamiento de cierre de sesión de Root.

`DriveUploadWorker` obtiene `applicationContext as OftaApplication`, lee examen, paciente y documentos desde Room, genera el informe con `DocumentoRepository` y llama a:

```kotlin
googleDriveRepository.sincronizarExamen(examen, paciente, pdf)
```

Estados persistidos:

- `PENDIENTE`: al programar y antes de cada reintento temporal.
- `SINCRONIZADO`: únicamente después de una respuesta real y válida de subida de Drive.
- `ERROR`: token revocado/ausente, cuota, configuración inválida, error definitivo o agotamiento de reintentos.

No se escriben nombres, RUT, correos, rutas de PDF ni tokens en logs, input de WorkManager o eventos del monitor. `GoogleDriveMonitor.eventos` expone `PENDIENTE`, `SINCRONIZADO` y `ERROR`; `mensajes` conserva el flujo de texto que ya consume `OftaNavHost`.

## 6. Errores y pruebas

- HTTP 401: `TokenDriveInvalidoException`; se elimina el access token cifrado y se requiere reconexión.
- HTTP 403 con razón de almacenamiento/cuota: `CuotaDriveException`.
- HTTP 403 por límite temporal de frecuencia, 408, 429 y 5xx: `RedDriveException`, elegible para reintento.
- `IOException` de OkHttp: `RedDriveException`.
- Otras respuestas no exitosas: `OperacionDriveException`, sin reintento automático.

`GoogleDriveServiceTest` usa un proveedor de token simulado, OkHttp y `MockWebServer`; no selecciona ni necesita una cuenta real. Cubre jerarquía, reutilización/PATCH, cambio de nombre, sanitización, 401, cuota, límites temporales y red.
