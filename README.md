# Ofta App

**Ofta App** es una aplicación Android profesional desarrollada con **Kotlin + Jetpack Compose + MVVM** para registrar, consultar, validar y documentar exámenes oftalmológicos. Producto para **MG Ingeniería**. Idioma **Español (Chile)**. Paquete `com.equipo7.oftaapp`. **Sin contenido académico.**

> **Datos ficticios, solo para demostración.** Ofta App **no emite diagnósticos**, no reemplaza el criterio de un profesional de salud y **no debe utilizarse con información clínica real**. Todos los **RUT, nombres, contactos, datos clínicos, cuentas y resultados** son **ficticios**. **No hay fotos clínicas reales.** El pie obligatorio del informe PDF es exactamente `Datos ficticios, solo para demostración`.

---

## 1. Requisitos

- Android Studio + Android SDK **37**, **JDK 17**, Kotlin, Gradle wrapper.
- Android **mínimo 26**, **target 37**.
- Conexión inicial para descargar Gradle y dependencias.
- `local.properties` **excluido de Git** (`sdk.dir`, `GOOGLE_WEB_CLIENT_ID`, FHIR opcional, secretos). **No secretos.**

## 2. Compilar y probar (PowerShell, desde `OftaAppKotlin`)

```powershell
.\gradlew.bat testDebugUnitTest        # 212 tests
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease          # R8
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon
```

- Debug: `app\build\outputs\apk\debug\app-debug.apk`.
- Release: `app\build\outputs\apk\release\app-release-unsigned.apk` (R8, **sin firma**; `app-release.apk` si firmas con `apksigner`).
- Artefactos en `deliverables\`. **`*.apk` no se commitea.**
- **`assembleRelease` por sí solo no genera instalable sin firma.** Firmar aparte con `apksigner`, keystore **fuera del repo**, **no imprimir contraseñas**, **no commitear** `.jks`, `.keystore`, `keystore.properties`, `secrets.properties`, `local.properties`, `google-services.json`.
- **No hay GitHub release automática.** **No hay producción signing**; `v2.0.0-final` usa firma de keystore disponible, no equivale a producción.

## 3. Arquitectura

**MVVM**; UI no accede a `Repository`, `Room`, Drive ni red directo; **no** `Firebase`; **no** API clínica nueva silenciosa. **Room (SQLite) on-device**, offline-first, source-of-truth; **PDF** + **Google Drive**; **WorkManager** cola offline; Room **v3** + migraciones; preferencias/token cifrados con `Android Keystore`. Ver `docs/ARQUITECTURA.md`.

### Base de datos (qué responder si preguntan)

> “Uso **Room (SQLite en el dispositivo)**, offline-first, para pacientes, exámenes, documentos, usuarios/roles y preferencias. **No es Neon/Postgres**. Genero **PDF** y sincronizo **solo el PDF** a **Google Drive** (`drive.file`, `Ofta App/Pacientes/<Apellidos Nombres - RUT>/Examen_AAAA-MM-DD_HHmm.pdf`). **No Firebase**, **no OneDrive**, **no API clínica nueva**, **no secretos**, **solo datos ficticios**. **Neon no está conectada a la app.**”

Neon aditivo **no conectado**: `docs/NEON.md`, `docs/neon_additive.sql`, `tools/neon-provision.mjs`. **No secretos.**

### FHIR

`FhirRemoteService` **R4 opcional / best-effort** (`FHIR_BASE_URL` / `FHIR_LAN_BASE_URL`, `Patient` / `DiagnosticReport`, `PUT`, **OkHttp, no Retrofit**, **no PII logging**). **No reemplaza Room/Drive; no garantiza conectividad; no es base principal; no secretos.**

## 4. Sesión de demostración (ficticia)

- **1 Administrador** `admin.ofta` — `Rol.ADMINISTRADOR`
- **1 Oftalmólogo (médico)** `dra.fernandez` — `Rol.OFTALMOLOGO`
- **1 TENS (Técnico de Enfermería)** `tens.martinez` — `Rol.TENS`
- **1 Paciente** `paciente.demo` → `pac-001` — `Rol.PACIENTE`

**`Rol.descripcion`** + permisos reales por rol. Contraseña sintética de demo `1234`; **producción login real intacto**; `DEMO_ACCESO_DIRECTO` **solo debug**; release `DEMO_ACCESO_DIRECTO=false`; pool sintético; resembrar con DB vacía; **roles/login no se eliminan**; **`passwordHash`/`passwordSalt` no se sincronizan**.

### Paciente `pac-001`: exactamente 3 exámenes

1. **Validado** (`VALIDADO`)
2. **Pendiente / en espera** (`PENDIENTE`)
3. **Observado** (`OBSERVADO`, con motivo)

`ENTREGADO` no incluido. `VALIDADO`/`OBSERVADO` con PDF; `PENDIENTE` sin documento. **Sin 20 ojos clínicos reales; sin fotos clínicas reales.**

### Roles (Chile, realistas)

- **Administrador**: usuarios/roles + pacientes + centro + exámenes + validar/observar/entregar + eliminar documentos + ver todo.
- **Oftalmólogo**: pacientes + ver todo + editar + validar/observar/entregar + PDF; **no registra exámenes**, no usuarios, no elimina documentos.
- **TENS**: pacientes + captura **Pendiente** + editar **Pendiente/Observado** + **devolver Observado→Pendiente** + adjuntos + eliminar documentos + ver todo; no valida/observa/entrega.
- **Paciente**: solo sus exámenes + informe + accesibilidad.

## 5. Exámenes, validación y agenda

- Fechas `dd/MM/aaaa`; hora editable **`HH:mm` `00:00–23:59`**; no anterior al nacimiento; nacimiento no futura; edad **0–120**.
- RUT **módulo 11**; canónico `12.345.678-5`; `k`→`K`; error exacto `El RUT ingresado no es válido. Revisa el dígito verificador.`; **no verificación externa**.
- RUT sintético **10.000.000–26.000.000**, no `50.xxx`, sin duplicados; nombres/apellidos **2–60**; teléfono **+56 9** + 8; correo opcional válido.
- Clínicos opcionales numéricos con `.` o `,`, rangos: agudeza **0.01–2.00**, PIO **5.0–60.0 mmHg**, esfera **-30.00–+30.00**, longitud axial **15.0–40.0 mm**.
- **Agenda:** **no rechaza días futuros**; puedes agendar hoy/ayer/mañana/futuro; `errorFechaExamen` no bloquea; **UI sin `maxDate`, sin clamp `inicial`, etiqueta “Fecha del examen”.** *(“No futura” original revertido.)*
- Estados `PENDIENTE`, `VALIDADO`, `OBSERVADO`, `ENTREGADO`; `ReglasExamen` por rol; `OBSERVADO` motivo; `VALIDADO`/`ENTREGADO` doc; `ENTREGADO` final. **Deshabilitar guardar con errores.**
- **Adjuntos** `PDF`, `JPG`, `PNG` ≤ **10 MiB**; interno; no binarios extra.
- **Centro PDF** configurable; número de documento; fecha de emisión; firma en blanco `Firma y timbre del profesional`.

## 6. PDF profesional

**Solo `android.graphics.pdf.PdfDocument`.** A4, 40 pt, secciones ordenadas, identidad + edad, examen, resultados **no solo por color**, observaciones/conclusión, `Firma y timbre del profesional`, **`Página X de Y`**, **`Datos ficticios, solo para demostración. Documento generado por Ofta App.`**, `Examen_AAAA-MM-DD_HHmm.pdf`. **Sin dependencias restrictivas.** No imágenes clínicas reales. Ver `docs/PDF_PROFESIONAL.md`.

## 7. Google Drive

**OAuth 2.0 Credential Manager + AuthorizationClient**; **`drive.file`**; **Web** `GOOGLE_WEB_CLIENT_ID` en `local.properties` excluido / `-P` / env; **no secret**; **no `google-services.json`**; `com.equipo7.oftaapp`; SHA-1 real; **Google Drive NO es OneDrive**; Drive API; `martin.dg006@gmail.com` test user; app **Testing**. **No garantiza “SIEMPRE”.** `Ofta App/Pacientes/<Apellidos Nombres - RUT>/Examen_AAAA-MM-DD_HHmm.pdf`; sanitize; reusa carpeta; idempotente; WorkManager; `SINCRONIZADO`, `PENDIENTE`, `ERROR`; PDF local. **`adb uninstall` borra token local.** Ver `docs/CONFIGURAR_GOOGLE_DRIVE.md`.

## 8. Accesibilidad (WCAG / Android)

Claro, oscuro, **Alto contraste**, **Texto grande** persistentes; `MaterialTheme.colorScheme`; `sp`; **48 dp**; `contentDescription`; TalkBack; Compose semantics; `Role`; foco; texto+icono+forma (**no solo color**); estados clínicos; CVD **protanopia**, **deuteranopia**, **tritanopia**, **acromatopsia**; sin información solo por color; **200%**; sin animaciones intrusivas. **WCAG ≥4.5 normal / ≥3 large.** Paleta `#0B7A63`, corregida `#0F766E`, `#F4FAF8`, `#212121`; **no `#4DB6AC` como texto (~2.44)**. `docs/CONTRASTE.md`, `docs/ACCESIBILIDAD.md`.

## 9. Seguridad

`allowBackup=false`; FileProvider limitado; logs sin PII/tokens; `local.properties` excluido; `.gitignore`; no `GOCSPX-`, no `npg_`, no PAT, no `apps.googleusercontent.com` en commit; no `.jks`/`.keystore`; no `DROP/DELETE/TRUNCATE` Neon. **Si un secreto queda expuesto, rota/revoca.**

## 10. Documentación y entregables

`docs/VALIDACIONES.md`, `docs/ACCESIBILIDAD.md`, `docs/CONTRASTE.md`, `docs/CONFIGURAR_GOOGLE_DRIVE.md`, `docs/PDF_PROFESIONAL.md`, `docs/DEMO.md`, `docs/ARQUITECTURA.md`, `docs/NEON.md`, `docs/neon_additive.sql`, `app/schemas`, `tools/neon-provision.mjs`. `deliverables\Ofta-App-2.0.0-debug.apk`, `deliverables\Ofta-App-2.0.0-release-unsigned.apk`, `deliverables\Ofta-App-2.0.0-release.apk`. `adb uninstall` + `adb install`.

---

**Sin promesas falsas:** no diagnóstico; no información clínica real; no `SIEMPRE`; no FHIR/Drive E2E sin backend/secreto real; no producción signing; no fotos clínicas reales; no restaurar assets sin verificar; no verificación externa de RUT.
