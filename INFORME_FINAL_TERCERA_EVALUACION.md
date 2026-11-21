# Informe final — Tercera evaluación (Ofta_App / DSY1105)

**Fecha del informe:** 2026-11-21  
**Workspace:** `C:\Users\ignac\Desktop\APPM\Ofta_App-main`  
**Criterio:** este informe distingue ejecuciones **verificadas en este entorno** de los ítems que requieren **confirmación humana**. No se inventan despliegues, capturas, commits ni tableros.

## 1. Estado verificado

| Ítem | Resultado observado |
|---|---|
| Android (build + tests + cobertura) | `./gradlew.bat assembleDebug testDebugUnitTest jacocoTargetedReport assembleRelease lintDebug --no-daemon -PFHIR_BASE_URL=http://localhost:8080/fhir/` → **BUILD SUCCESSFUL**, **147 tests**; cobertura dirigida: **95,4 % de líneas** y **91,8 % de instrucciones**. Reporte: `OftaAppKotlin\app\build\reports\jacoco\targeted\report.xml`. |
| APK release | `OftaAppKotlin\app\build\outputs\apk\release\app-release.apk` firmada (`versionCode 2`, `versionName 1.1.0`; secretos fuera del repo). |
| Dispositivo y red | Instalada en `ZY22LGGDNZ` mediante `adb`; `adb reverse tcp:8080 tcp:8080`; `FHIR_BASE_URL` compilada como `http://localhost:8080/fhir/`. |
| Backend `ofta-fhir-service` | `http://localhost:8080` activo: `/api/status` **200**, `/fhir/metadata` **200**, `/swagger-ui/index.html` **200**, `/v3/api-docs` **200**, `/api/rbac/policy` **200**. `mvn test` → **11 tests, 0 fallos** (incluye tests de RBAC). |
| RBAC en escrituras FHIR | `POST /fhir/Patient` sin cabecera → **403**; con `X-User-Role: PACIENTE` → **403**; con `X-User-Role: TENS` → **201**. Lecturas públicas en la demo. |
| API externa (IE 3.1.4) | HAPI público `https://hapi.fhir.org/baseR4/`: `curl .../metadata` → **200**; integrada en `PerfilScreen` mediante `EXTERNA_BASE_URL` (`BuildConfig.EXTERNA_BASE_URL`), solo lectura. |
| PDF | «Ver PDF» genera el informe y lo abre con la app del sistema vía `FileProvider`; «Compartir PDF» sigue igual. La JPG automática se dibuja al final del PDF, después de observaciones y documento asociado, y permanece como adjunto. Sin visor embebido ni retina sintética. |
| Foto automática del examen | 20 JPG reales de fondo de ojo en `app/src/main/assets/fotos_examenes/`. Al registrar un examen nuevo se elige una sin repetir hasta agotar el ciclo; se guarda como adjunto Room. Verificado en dispositivo: exámenes creados con `fondo_ojo_18.jpg`, `fondo_ojo_14.jpg`, `fondo_ojo_07.jpg`, `fondo_ojo_19.jpg` y `fondo_ojo_08.jpg` (todos distintos). |
| Accesibilidad | Semántica TalkBack (`role`/`contentDescription`) en tarjetas y selectores clicables; escala de texto respeta la del sistema y aplica 1,2× cuando está activada; contraste de placeholders mejorado. |
| Persistencia | Room offline-first como fuente de verdad; sincronización FHIR opcional y best-effort con backend propio. |

## 2. Evidencias documentadas

- `docs/evidencias/swagger-rbac.md` — curls exactos y códigos 200/403/201.
- `docs/evidencias/api-externa-hapi.md` — verificación HAPI y configuración `EXTERNA_BASE_URL`.
- `docs/evidencias/apk-adb.md` — firma, build, `adb reverse` e instalación.
- `docs/evidencias/cobertura.md` — comando, 147 tests, 95,4 % de líneas y 91,8 % de instrucciones.
- `docs/evidencias/fotos_examenes.md` — origen, licencias y atribución de las 20 fundoscopías reales.
- `docs/evidencias/colaboracion-trello-github.md` — plantilla, títulos de commit y enlaces de evidencia (sin commits reales).
- `docs/evidencias/runbook-cambio-en-vivo.md` — guion ensayado < 5 min para IE 3.1.3 con rollback.

## 3. Ajustes realizados en esta sesión

- `README.md`: se eliminó la contradicción «no necesita conexión a Internet»; ahora describe persistence offline-first con Room y las dos integraciones opcionales (`FHIR_BASE_URL`, `EXTERNA_BASE_URL`).
- `FormularioExamenViewModel.kt` y `FormularioExamenScreen.kt`: la fecha inicial del formulario pasa de mañana a **hoy**, la validación permite hoy (rechaza solo fechas anteriores) y el selector usa la misma regla, alineada con `docs/academico/ADECUACION_EP4_EP5.md`.
- `DetalleExamenScreen.kt`: eliminado el visor embebido y el botón «Ver retina sintética con zoom»; borrado `VisorDocumentos.kt`. «Ver PDF» vuelve a abrir el archivo con la app externa y «Compartir PDF» queda intacto.
- `PdfReport.kt`, `DocumentoRepository.kt` y `DetalleExamenScreen.kt`: el informe incluye la fundoscopía al final cuando el examen tiene una JPG adjunta; el `DocumentoAdjunto` se mantiene en la lista de archivos y el PDF se abre externamente como antes.
- Auto-foto: `DocumentoRepository.copiarFotoExamenAutomatica()` elige de 20 JPG reales mediante cola aleatoria persistida en SharedPreferences; `ExamenRepository.guardar()` la adjunta solo en exámenes nuevos; `FormularioExamenScreen.kt` informa del comportamiento.
- Smoke final en `ZY22LGGDNZ` con APK recompilada: login demo, Perfil → **Consultar API externa** (3 nombres sintéticos reales), detalle sin opción de retina y cinco exámenes nuevos con fotos automáticas distintas; build y tests OK (`BUILD SUCCESSFUL`).
- Verificación del PDF en `ZY22LGGDNZ`: con build debug se generó el informe de un examen con JPG adjunta; el PDF pasó de 33.586 bytes a 741.242 bytes y contiene 1 objeto `/Subtype /Image`, frente a 0 en un informe sin foto. El JPG (`fondo_ojo_13.jpg`) sigue visible en `Documentos adjuntos`.
- `docs/evidencias/*` (7 archivos nuevos) y este informe actualizado.
- **No se realizaron commits ni staged changes.**

## 4. Requiere confirmación humana

1. **Trello:** dueño del tablero, miembros y URL definitiva de las tarjetas de evidencia.
2. **GitHub:** remote del repositorio, autoría de los commits y PR donde se vincularán las evidencias.
3. **Demo real:** fecha/hora de la defensa y ejecución del runbook en vivo con el dispositivo y el backend disponibles.

## 5. Tabla final de requisitos

| Requisito | Estado | Evidencia |
|---|---|---|
| Retrofit + HAPI FHIR | **Verificado** | Backend R4 en `/fhir/*`, metadata 200, cliente Android con `FHIR_BASE_URL`. |
| Funcionamiento de la app | **Verificado en dispositivo** | APK release instalada en `ZY22LGGDNZ`, login demo, API externa, PDF externo y prueba FHIR con `adb reverse`. |
| Interfaces y accesibilidad | **Verificado en dispositivo** | Material 3, TalkBack, escala de texto y contraste comprobados en el teléfono. |
| Foto automática del examen | **Verificado en dispositivo** | 20 JPG reales con licencia libre; cinco exámenes nuevos con adjuntos `fondo_ojo_18/14/07/19/08.jpg`, sin repeticiones; la JPG también se verifica dentro del PDF. |
| Navegación por roles | **Verificado** | Flujo login → listado → detalle → formulario con permisos por rol. |
| Backend / microservicio | **Verificado** | Spring Boot + HAPI FHIR, Swagger/OpenAPI, RBAC, 11 tests. |
| Despliegue | **Verificado en local** | Backend en `http://localhost:8080`; despliegue Docker no ejecutado en esta sesión. |
| Pruebas y cobertura | **Verificado** | 147 tests, JaCoCo dirigido 95,4 % de líneas y 91,8 % de instrucciones, reporte XML. |
| API externa | **Verificado** | HAPI público 200 e integración en Perfil. |
| APK firmada | **Verificado** | `app-release.apk` instalada vía `adb install -r`. |
| Colaboración GitHub/Trello | **Pendiente de confirmación humana** | Plantilla y títulos propuestos en `docs/evidencias/colaboracion-trello-github.md`. |

---
*Estado consolidado a 2026-11-21. Las verificaciones técnicas quedan registradas en `docs/evidencias/`; la colaboración externa y la fecha de demo dependen del equipo.*
