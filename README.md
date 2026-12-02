# Ofta App

**Ofta App** es una aplicación Android Kotlin + Jetpack Compose con arquitectura MVVM para registrar, consultar, validar y documentar exámenes oftalmológicos. Producto profesional desarrollado para **MG Ingeniería**.

> **Datos ficticios, solo para demostración.** Ofta App no emite diagnósticos, no reemplaza el criterio de un profesional de salud y no debe utilizarse con información clínica real. Todos los RUT, nombres, contactos y resultados incluidos son ficticios.

## Funcionalidades

- Inicio de sesión local con roles ficticios: Administrador, Oftalmólogo, TENS y Paciente. El login real no se elimina en producción.
- Acceso directo de demostración al menú principal **solo en build debug** (`BuildConfig.DEMO_ACCESO_DIRECTO=true`); release usa el flujo normal.
- Pacientes con Nombres/Apellidos separados, RUT chileno canónico y validación módulo 11, nacimiento/edad, teléfono +56 9, correo y previsión.
- Exámenes con fecha no futura y no anterior al nacimiento, **hora editable HH:mm**, tipo, profesional, ojo, estado y resultados clínicos numéricos opcionales.
- Adjuntos PDF/JPG/PNG de hasta 10 MiB, copiados al almacenamiento interno.
- Persistencia Room offline-first y flujos observables. No hay respaldo general de Android. FHIR R4 complementario opcional si configuras `FHIR_BASE_URL` / `FHIR_LAN_BASE_URL`.
- Búsqueda sin tildes ni mayúsculas por nombre, RUT, tipo, sucursal, profesional, estado o teléfono; historial ordenado por fecha/hora.
- Estados visibles con texto, icono y forma; confirmaciones destructivas; mensajes Snackbar; estados vacíos y reintentos.
- **Google Drive**: OAuth 2.0 con Google Sign-In mediante Credential Manager + AuthorizationClient, alcance mínimo `drive.file`, cola WorkManager, idempotencia y estados Sincronizado/Pendiente/Error.
- Informe **PDF A4** con `android.graphics.pdf.PdfDocument`, secciones clínicas, resultados, paginación, pie de datos ficticios y nombre `Examen_AAAA-MM-DD_HHmm.pdf`.
- **Accesibilidad**: tema claro, oscuro siguiendo sistema, Alto contraste, Texto grande, contraste WCAG calculado, TalkBack/Compose semantics, 48 dp, 200%, adjuntos con descripción, simulación de daltonismo y sin información solo por color.
- **R8/ProGuard** activado en release, sin firma de producción en la variante entregada.
- Centro oftalmológico configurable para el PDF; no se inventan licencias profesionales ni identificadores de profesional.

## Requisitos

- Android Studio con Android SDK 37, JDK 17 y conexión inicial para descargar Gradle/dependencias.
- Paquete `com.equipo7.oftaapp` (no cambiar sin actualizar OAuth, FileProvider y base de datos).
- Android mínimo 26; target 37.

## Compilar y probar

Abrir `OftaAppKotlin` y configurar `local.properties` **excluido de Git**:

```properties
sdk.dir=/ruta/al/Android/Sdk
```

PowerShell desde `OftaAppKotlin`:

```powershell
./gradlew.bat testDebugUnitTest
./gradlew.bat assembleDebug
./gradlew.bat assembleRelease
```

Artefactos locales generados en `app/build/outputs/apk/debug/` y `app/build/outputs/apk/release/`. La release no se firma con producción; firmar posteriormente es un paso manual separado. No hay secretos, tokens, client secrets ni contraseñas en el repositorio.

## Google Drive (pendiente manual del titular)

Sin credencial no se detiene el resto del producto. El estado mostrará **Google Drive no configurado**. El titular de la cuenta debe habilitar Drive API, configurar el proyecto OAuth Android y colocar el **ID de cliente web público** en `local.properties` o entorno, nunca un secret:

```properties
GOOGLE_WEB_CLIENT_ID=
```

```powershell
./gradlew.bat assembleDebug -PGOOGLE_WEB_CLIENT_ID=TU_ID_DE_CLIENTE_WEB
```

Registrar paquete `com.equipo7.oftaapp`, SHA-1 del certificado real y probar como usuario autorizado. En Mi perfil, el titular inicia sesión y autoriza Google él mismo. El destino por defecto es `Ofta App/Pacientes`; no se incrusta un ID de carpeta. Estructura exacta:

```text
Ofta App/
└── Pacientes/
    └── Apellidos Nombres - 12.345.678-5/
        └── Examen_2026-12-02_0930.pdf
```

Solo se envían datos a la carpeta autorizada en Drive. Sin red se conserva PDF local y trabajo pendiente. La sincronización se marca realizada únicamente tras confirmación de Drive. Token expirado, cuota, red, no configurado y autorización cancelada tienen mensajes propios. Pruebas usan MockWebServer/cliente simulado, nunca la cuenta real.

Ver [docs/CONFIGURAR_GOOGLE_DRIVE.md](docs/CONFIGURAR_GOOGLE_DRIVE.md).

## PDF e informe

Ver [docs/PDF_PROFESIONAL.md](docs/PDF_PROFESIONAL.md). Toda hoja incluye `Página X de Y`, `Datos ficticios, solo para demostración.` y `Documento generado por Ofta App.`. A4, margen 40 pt, tabla sin depender de color, número de documento, fecha de emisión, secciones ordenadas y línea `Firma y timbre del profesional`.

## Validaciones y accesibilidad

- [docs/VALIDACIONES.md](docs/VALIDACIONES.md): regla, caso válido, inválido, prueba y rangos clínicos justificados.
- [docs/ACCESIBILIDAD.md](docs/ACCESIBILIDAD.md): contraste real, dark/alto contraste, TalkBack, 200%, simulaciones CVD y evidencia.
- [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md): MVVM, capas, modelo, Drive y WorkManager.
- [docs/DEMO.md](docs/DEMO.md): recorrido 60–90 segundos sin login en debug.

## Mejoras adicionales aplicadas

1. Búsqueda sin tildes/mayúsculas y RUT insensible a puntuación.
2. Historial por paciente ordenado y tipos filtrables; lista global ordenada.
3. Estados vacíos con acción cuando corresponde.
4. Confirmación antes de eliminar y Snackbar de resultado.
5. Sincronización visible con icono + texto y reintento WorkManager.
6. R8/ProGuard release sin firma productiva.
7. No hay animaciones intrusivas; no se agrega movimiento que deba reducirse.
8. Accesibilidad persistente y semántica TalkBack/200%.
9. No registrar RUT, nombres, teléfonos, correos, resultados, tokens ni rutas personales en logs.
10. PDF profesional con datos ficticios y firma en blanco.
