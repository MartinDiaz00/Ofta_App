# Arquitectura Ofta App

**Ofta App · MG Ingeniería** — aplicación Android Kotlin + Jetpack Compose MVVM. Todos los datos clínicos incluidos son ficticios.

## Capas

```text
Compose UI (screens/components)
   ↓ eventos
ViewModels + UiState (StateFlow)
   ↓
Domain (modelos, reglas, validadores puros)
   ↓
Repositories
   ├── Room / SQLite local
   ├── Documentos internos
   └── GoogleDriveRepository
          ↓
DriveSyncScheduler → WorkManager → DriveUploadWorker → Drive API v3
```

- Paquete obligatorio `com.equipo7.oftaapp`; `OftaApplication` construye dependencias.
- UI no accede al Repository, Room, APIs ni tokens. `DetalleExamenScreen`, `PerfilScreen` y navegación consumen ViewModels/callbacks.
- `ExamenesViewModel`, `FormularioExamenViewModel`, `PacientesViewModel`, `DetalleExamenViewModel`, `PacienteDetalleViewModel`, `PerfilViewModel`, `SesionViewModel` gestionan estados y eventos.
- `PacienteRepository`, `ExamenRepository`, `DocumentoRepository`, `PreferenciasRepository`, `GoogleDriveRepository` encapsulan persistencia.
- Validadores (`RutChileno`, `Validadores`, `ValidacionClinica`, `ValidacionDocumentos`, `Fechas`) son independientes de Android/UI.
- Room v3 incluye `Migration(2,3)`, nombres, resultados, conclusión y sincronización. No hay acceso DAO desde UI.
- No se agrega Firebase. Google Drive envía el PDF; FHIR R4 es una sincronización clínica complementaria configurable independiente (`FhirRemoteService`), sin reemplazar Room ni Drive.

## Examen

`ExamenOftalmologico` conserva datos básicos y resultados numéricos normalizados. `EntradaExamen` es la entrada validada de `ExamenRepository`. Estados clínicos `PENDIENTE`, `VALIDADO`, `OBSERVADO`, `ENTREGADO`; sincronización `PENDIENTE`, `SINCRONIZADO`, `ERROR`, independientes.

`ExamenRepository.guardar` valida dominio otra vez antes de Room, guarda adjunto con transacción, revierte archivo temporal si falla DB, encola Drive y no revierte el registro local por fallo de sincronización.

## Drive

`GoogleDriveAuth` combina Credential Manager/Google Sign-In con `AuthorizationClient`, scope `drive.file`. Token/account se almacenan en `EncryptedSharedPreferences` con Keystore si está disponible; no se incluyen secretos. Sin client ID, `NO_CONFIGURADO` no bloquea Room/PDF.

`DriveSyncScheduler` usa trabajo único por `examenId`, red, backoff exponencial. `DriveUploadWorker` regenera PDF desde Room, escribe solo destino autorizado y actualiza `ExamenDao`. Ver [CONFIGURAR_GOOGLE_DRIVE.md](CONFIGURAR_GOOGLE_DRIVE.md).

## PDF

`PdfReport` usa `android.graphics.pdf.PdfDocument`, layout previo, total páginas y A4. `DocumentoRepository.generarInforme` ejecuta IO. PDF local precede a Drive. `FileProvider` limita apertura/compartición. Ver [PDF_PROFESIONAL.md](PDF_PROFESIONAL.md).

## Accesibilidad

Tema `OftaAppTheme` claro/oscuro/alto contraste y texto grande; `MaterialTheme.colorScheme`; `Busqueda`, `ModoDaltonismo`, `MatrizDaltonismo`, `Contraste`. No se almacenan datos clínicos en logs. No hay animaciones obligatorias; nada depende de movimiento.
