# Ofta_App — MVP académico de gestión de exámenes oftalmológicos

Aplicación Android desarrollada para la asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles**. Su objetivo es centralizar el registro y la consulta de exámenes oftalmológicos de demostración.

> **Aviso:** todos los datos incluidos son ficticios. Este MVP es académico; no realiza diagnósticos y no reemplaza la evaluación ni el criterio de un profesional de salud.

## Funcionalidades

- Inicio de sesión con cuentas de demostración por rol, validación por campo y mostrar/ocultar contraseña.
- Resumen de exámenes y pacientes de ejemplo.
- Listado de exámenes con búsqueda por paciente, tipo, estado, fecha o sucursal.
- Registro y edición de exámenes con validación de campos, fecha y RUT formateado mientras se escribe.
- Selección de profesional desde los usuarios con rol Oftalmólogo registrados en Room.
- Detalle del examen, documentos adjuntos e informe PDF.
- Respaldo automático del informe en **Google Drive**: crea o reutiliza una carpeta por paciente y sube el PDF dentro; conserva una copia local diferenciada si la nube no está disponible.
- Accesibilidad con texto grande y selector independiente de daltonismo: **Normal, Deuteranopia y Protanopia**, persistente entre sesiones.
- Al registrar un examen nuevo se adjunta automáticamente una fundoscopía real de demostración, elegida sin repetir de un conjunto de 20 JPG con licencia libre; la imagen también queda al final del informe PDF y se puede subir un PDF o imagen propio.
- Selección de fecha mediante calendario nativo de Android.
- Filtros visibles por estado: todos, pendientes y completados.
- Ficha de paciente con filtro por tipo de examen.
- Notificación local automática cuando un examen queda validado o entregado (Android puede solicitar permiso).
- Roles: TENS registra y corrige exámenes observados; Oftalmólogo valida, entrega y también puede crear pacientes; Administrador gestiona usuarios.
- Persistencia offline-first con Room/SQLite como fuente de verdad; funciona sin red. Opcionalmente sincroniza con el backend FHIR configurable (`FHIR_BASE_URL`) y consulta la API externa pública HAPI FHIR (`EXTERNA_BASE_URL`, IE 3.1.4).

## Tecnologías

- Kotlin y Jetpack Compose.
- Material 3.
- MVVM con ViewModel y StateFlow.
- Room para almacenamiento local.
- FileProvider para abrir el PDF generado.
- Google Identity Services y Google Drive API v3 (carpeta principal configurable y permiso `drive`).
- Notificaciones locales de Android.

## Revisión de la rúbrica

Se incluye una revisión paso a paso de los indicadores EP2 y EP3 en `docs/academico/REVISION_RUBRICA_EP2_EP3.md`. Incluye las funciones presentes, las pruebas unitarias ejecutadas, las pruebas manuales pendientes y la evidencia externa que debe mantenerse en GitHub/Trello.

## Abrir el proyecto

1. Instala Android Studio con un Android SDK compatible con el `compileSdk` configurado en `OftaAppKotlin/app/build.gradle.kts`.
2. Descomprime el repositorio y abre la carpeta `OftaAppKotlin` en Android Studio.
3. Espera a que termine la sincronización de Gradle. Se necesita conexión la primera vez para descargar las dependencias.
4. Selecciona un emulador o conecta un dispositivo Android con depuración USB.
5. Ejecuta la configuración `app`.

Para habilitar la subida real a Google Drive, registra el paquete y el SHA-1 en Google Cloud siguiendo [`docs/CONFIGURAR_GOOGLE_DRIVE.md`](docs/CONFIGURAR_GOOGLE_DRIVE.md). Sin esa configuración, la app conserva los informes en el respaldo local.

También puedes ejecutar `gradlew.bat assembleDebug` desde PowerShell dentro de `OftaAppKotlin` después de que Gradle haya descargado las dependencias.

## Cuentas de demostración

Todas las cuentas utilizan la contraseña de demostración `1234`:

| Rol | Usuario |
|---|---|
| Administrador | `admin.ofta` |
| Oftalmólogo | `dra.fernandez` |
| Oftalmólogo | `dr.silva` |
| TENS | `tens.martinez` |
| TENS | `tens.rojas` |
| Paciente | `paciente.demo` |

Estas cuentas son solo para probar el MVP. No reutilices contraseñas reales.

## Estructura principal

- `app/src/main/java/com/equipo7/oftaapp/ui`: pantallas y componentes Compose.
- `model`: modelos del dominio.
- `viewmodel`: estado de pantalla y lógica de presentación.
- `repository`: acceso a los datos de la aplicación.
- `data/local`: entidades, DAO y base de datos Room.
- `notifications`: notificaciones locales.
- `network/googledrive`: autorización, API REST v3, tokens y respaldo local de Google Drive.
- `util/PdfReport.kt`: generación del informe PDF.

## Pruebas

Se agregaron pruebas unitarias para validaciones, reglas de estado y permisos por rol en `app/src/test/java/com/equipo7/oftaapp/` (`ValidadoresTest`, `ReglasExamenTest`, `ReglasRolTest`, `FiltrosExamenTest`, entre otras). Desde la carpeta `OftaAppKotlin` se ejecutan con `gradlew.bat testDebugUnitTest --no-daemon`; la compilación se verifica con `gradlew.bat assembleDebug --no-daemon`.

## Estado y pendientes (continuación)

**Avance reciente (verificado):** RUT/validaciones de paciente corregidas y reforzadas (formato `xx.xxx.xxx-x`, permite RUTs de prueba/aleatorios, sin salto de cursor al tipear), app compilada y reinstalada en dispositivo USB, backend **HAPI FHIR real** operativo en Docker, botón de conexión FHIR funcional (metadata + conteos) y sincronización de `Patient` verificada (201). Detalle y pasos de retomado en `CONTINUAR_EN_CASA.txt` (raíz del workspace) y en `INFORME_FINAL_TERCERA_EVALUACION.md`.

**Pendiente:**
- E2E completo contra HAPI real (incl. sync de `DiagnosticReport`/exámenes y conteos > 0).
- Pruebas por todos los roles y permisos; cambios de estado y notificaciones.
- Adjuntos/PDF end-to-end y casos de error/sin red.
- Revisión UI/UX final, evidencias finales en informe y APK de entrega si corresponde.

## Limitaciones conocidas

- La autenticación utiliza cuentas de demostración locales; no es un sistema de autenticación de producción.
- Los registros de ejemplo son ficticios y están destinados a pruebas académicas.
- HAPI FHIR en Docker usa almacenamiento en memoria (los datos del servidor se reinician con el contenedor); requiere Docker Desktop activo y `adb reverse` para pruebas USB con `127.0.0.1`.
