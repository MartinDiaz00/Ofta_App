# Ofta App

**Ofta App** es una aplicaciÃ³n Android profesional **Kotlin + Jetpack Compose + MVVM** para registrar, consultar, validar y documentar exÃ¡menes oftalmolÃ³gicos. Producto para **MG IngenierÃ­a**. Paquete `com.equipo7.oftaapp`. Spanish (Chile). **Sin artÃ­culos acadÃ©micos.**

> **Datos ficticios, solo para demostraciÃ³n.** Ofta App **no emite diagnÃ³sticos**, no reemplaza el criterio de un profesional de salud y **no debe usarse con informaciÃ³n clÃ­nica real**. Todos los **RUT, nombres, contactos, clÃ­nica, cuentas y resultados** son **ficticios**. **No fotos clÃ­nicas reales.** Footer PDF exacto: `Datos ficticios, solo para demostraciÃ³n`.

---

## 1. Requisitos

- Android Studio + Android SDK **37**, **JDK 17**, Kotlin, Gradle wrapper.
- Android **min 26**, **target 37**.
- ConexiÃ³n inicial para descargar Gradle/dependencias.
- `local.properties` **excluido de Git** (`sdk.dir`, `GOOGLE_WEB_CLIENT_ID`, FHIR opcional). **No secretos.**

## 2. Build & tests (PowerShell, desde `OftaAppKotlin`)

```powershell
.\gradlew.bat testDebugUnitTest        # 212 tests
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease          # R8, SIN firma de producciÃ³n
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon
```

- `app/build/outputs/apk/debug/app-debug.apk` (firmado con debug keystore; instalable).
- `app/build/outputs/apk/release/app-release-unsigned.apk` (R8, **unsigned**, **no instalable**; firmar `apksigner` por separado con keystore seguro, **no commitear** `.jks`/`.keystore`/`keystore.properties`/`secrets.properties`/`local.properties`/`google-services.json`).
- Artefactos locales copiados a `deliverables/Ofta-App-2.0.0-debug.apk` y `Ofta-App-2.0.0-release-unsigned.apk` (`*.apk` **no commiteado**).
- **No hay GitHub release automÃ¡tica**; no se empujan tokens.

## 3. Arquitectura

**MVVM**; UI no accede a `Repository`/Drive/Room directo; **no** `Firebase`; **no** API clÃ­nica nueva silenciosa. Persistencia **Room (SQLite) on-device**, offline-first, source-of-truth; **PDF** a **Google Drive**; **WorkManager** cola offline; **Room v3** + migraciones; `@EncryptedSharedPreferences` para prefs/Drive token (`Android Keystore`).

Ver `docs/ARQUITECTURA.md`.

### Base de datos (quÃ© decir si preguntan)

> â€œUso **Room (SQLite en el dispositivo)**, offline-first, para pacientes, exÃ¡menes, documentos, usuarios/roles y preferencias. **No es Neon/Postgres**. Genero **PDF** y sincronizo **solo el PDF** a **Google Drive** (`drive.file`, `Ofta App/Pacientes/<Apellidos Nombres - RUT>/Examen_AAAA-MM-DD_HHmm.pdf`). **No Firebase**, **no OneDrive**, **no API clÃ­nica nueva**, **no secretos**, **solo datos ficticios**. **Neon no estÃ¡ conectada a la app.**â€

Neon aditivo **no conectado**: `docs/NEON.md`, `docs/neon_additive.sql`, `tools/neon-provision.mjs`. **No secretos.**

### FHIR

`FhirRemoteService` **R4 opcional/best-effort** si `FHIR_BASE_URL`/`FHIR_LAN_BASE_URL`, **sin reemplazar Room/Drive**, **no garantiza conectividad**, **no secretos**, `Patient`/`DiagnosticReport`, `PUT`, **no PII logging**. **No es base principal.**

## 4. SesiÃ³n demo (ficticia) al inicio

- **1 Administrador** `admin.ofta` â€” `Rol.ADMINISTRADOR`
- **1 OftalmÃ³logo (mÃ©dico)** `dra.fernandez` â€” `Rol.OFTALMOLOGO`
- **1 TENS (TÃ©cnico de EnfermerÃ­a)** `tens.martinez` â€” `Rol.TENS`
- **1 Paciente** `paciente.demo` â†’ `pac-001` â€” `Rol.PACIENTE`

**`Rol.descripcion`** + permisos reales por rol. Demo password sintÃ©tica `1234`; **producciÃ³n login real intacto**; `DEMO_ACCESO_DIRECTO` **solo debug**; pool sintÃ©tico; `usuarioDao.contar()==0` resembrar; **fresh DB**. **Roles/login no se eliminan.** **`passwordHash/passwordSalt` no se sincronizan.**

**Paciente `pac-001`: exactamente 3 exÃ¡menes:** **Validado** `VALIDADO`, **Pendiente/en espera** `PENDIENTE`, **Observado** `OBSERVADO` (motivo). `ENTREGADO` no incluido. VALIDADO/OBSERVADO con PDF; PENDIENTE sin doc. (Sin `20 ojos` clÃ­nicos reales; **no imÃ¡genes clÃ­nicas reales**.)

### Roles (realista Chile)

- **Administrador**: usuarios/roles + pacientes + centro + exÃ¡menes + validar/observar/entregar + eliminar docs + ver todo.
- **OftalmÃ³logo**: pacientes + ver todo + editar + validar/observar/entregar + PDF; no registra, no usuarios, no borra docs.
- **TENS**: pacientes + captura **Pendiente** + editar Pendiente/Observado + devolver Observadoâ†’Pendiente + adjuntos + eliminar docs + ver todo; no valida/observa/entrega.
- **Paciente**: solo sus exÃ¡menes + informe + accesibilidad.

## 5. ExÃ¡menes, validaciÃ³n, agenda

- `dd/MM/aaaa`; **`HH:mm` `00:00â€“23:59`** editable; **`dd/MM/aaaa`**; no antes de nacimiento; nacimiento no futura; edad **0â€“120**; `RutChileno` **mÃ³dulo 11**; canÃ³nico `12.345.678-5`, `K`â†’`K`, error exacto `El RUT ingresado no es vÃ¡lido. Revisa el dÃ­gito verificador.`; no verificaciÃ³n externa.
- **RUT sintÃ©tico 10.000.000â€“26.000.000**, no `50.xxx`, no duplicados; nombres/apellidos **2â€“60**.
- **Agenda:** **no rechaza dÃ­as futuros**; puedes agendar **hoy / ayer / maÃ±ana / futuro**; `errorFechaExamen` no bloquea futuro; **UI sin `maxDate`, sin clamp `inicial`, label â€œFecha del examenâ€**. *(Originalmente â€œno futuraâ€; revertido por pedido.)*
- Campos clÃ­nicos opcionales numÃ©ricos `.`/`,` + rangos; `PENDIENTE/VALIDADO/OBSERVADO/ENTREGADO`; `ReglasExamen` por rol + motivo; `VALIDADO/ENTREGADO` exige doc; `OBSERVADO` motivo; `ENTREGADO` final; TENS `OBSERVADOâ†’PENDIENTE`.
- **Deshabilitar guardar con errores.** No editar paciente con errores.
- **Adjuntos** `PDF/JPG/PNG` â‰¤ **10 MiB**; interno; no binarios a FHIR/Drive-PDF extra.
- **Centro PDF configurable**, `pdf_center` persistente; nÃºmero de doc; fecha emisiÃ³n; `Firma y timbre del profesional` en blanco.

Ver `docs/VALIDACIONES.md`.

## 6. PDF profesional (`android.graphics.pdf.PdfDocument` SOLO)

**A4 595Ã—842, 40 pt**; secciones ordenadas; identidad + edad; examen; **resultados sin depender solo de color**; observaciones/conclusiÃ³n; `Firma y timbre del profesional`; **`PÃ¡gina X de Y`**; **`Datos ficticios, solo para demostraciÃ³n. Documento generado por Ofta App.`**; `Examen_AAAA-MM-DD_HHmm.pdf`. **Sin dependencias restrictivas.** (No imÃ¡genes clÃ­nicas reales; no 20 ojos reales.) Ver `docs/PDF_PROFESIONAL.md`.

## 7. Google Drive (funciona; reconectar tras reinstalar)

OAuth 2.0 **Credential Manager + AuthorizationClient**; **`drive.file`**; Web client ID `GOOGLE_WEB_CLIENT_ID` en `local.properties` excluido / `-P` / env; **no secret**; **no `google-services.json`**; paquete `com.equipo7.oftaapp`; SHA-1 real; `martin.dg006@gmail.com` test user (app **Testing**); Drive API on; **Google Drive NO es OneDrive**; no `FHIR_BASE_URL` aquÃ­. **No garantiza â€œSIEMPREâ€**; no token/contraseÃ±a en app/chat/APK.

`Ofta App/Pacientes/<Apellidos Nombres - RUT>/Examen_AAAA-MM-DD_HHmm.pdf`; sanitize; RUT normalizado; reusa carpeta; idempotente; WorkManager; `SINCRONIZADO/PENDIENTE/ERROR`; PDF local; `drive.file`. Ver `docs/CONFIGURAR_GOOGLE_DRIVE.md`. **`adb uninstall` borra token local.**

## 8. Accesibilidad (WCAG / Android)

Claro, oscuro, **Alto contraste** persistente, **Texto grande** persistente, `MaterialTheme.colorScheme`, `sp`, `48dp`, `contentDescription`, TalkBack/Compose semantics, `Role`, focus, reduced motion-safe, texto+icono+forma (no solo color). WCAG **â‰¥4.5** normal / **â‰¥3** large. Paleta `#0B7A63`â†’corregida **`#0F766E`**, `#F4FAF8`, `#212121`; **no `#4DB6AC` texto (~2.44)**. `docs/CONTRASTE.md`. CVD **protanopia/deuteranopia/tritanopia/acromatopsia** simulaciones; no depender solo color. No academic. Ver `docs/ACCESIBILIDAD.md`.

## 9. Seguridad / datos

`allowBackup=false`, FileProvider limitado, logs sin PII/tokens, `local.properties` excluido, no `DROP/DELETE/TRUNCATE` Neon, no `apps.googleusercontent.com`/`GOCSPX-`/`npg_`/PAT en commit, no `.jks`, `.keystore`, `secrets.properties`, `keystore.properties`. **Si un secreto queda expuesto en chat/git, rota/revoca.**

## 10. Entregables

`deliverables/Ofta-App-2.0.0-debug.apk`, `deliverables/Ofta-App-2.0.0-release-unsigned.apk`. `docs/`. `app/schemas`. `tools/neon-provision.mjs`. Release sin firma producciÃ³n. `adb uninstall` + `adb install`. **Commit local `MartinDiaz00`; push separado.**

---

**Calidad:** no promete diagnÃ³stico, no siempre-conexiÃ³n, no FHIR/Drive e2e sin backend/secreto real, no GitHub release/firma producciÃ³n automÃ¡tica, no restaurar assets borrados sin verificar, no verificaciÃ³n externa RUT.

