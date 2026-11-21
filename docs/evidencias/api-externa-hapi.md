# Evidencia — API externa HAPI FHIR (IE 3.1.4)

**Fecha de verificación:** 2026-11-21.

```bash
curl -i https://hapi.fhir.org/baseR4/metadata
# -> 200 OK (CapabilityStatement del servidor público HAPI FHIR R4)
```

## Integración en la app

- URL configurable: `EXTERNA_BASE_URL` (propiedad Gradle o variable de entorno), valor por defecto `https://hapi.fhir.org/baseR4/` (`OftaAppKotlin/app/build.gradle.kts:22-24`).
- Expuesta al código como `BuildConfig.EXTERNA_BASE_URL` (`app/build.gradle.kts:35`).
- Pantalla de integración: `OftaAppKotlin/app/src/main/java/com/equipo7/oftaapp/ui/screens/PerfilScreen.kt` — sección "API externa integrada" (l. 373), acción "Consultar API externa (HAPI público)" (l. 427) y endpoint mostrado en pantalla (l. 433).
- Uso: demostración de solo lectura con pacientes sintéticos; **no** guarda ni envía datos al servidor público. La fuente de verdad de la app sigue siendo Room (offline-first).

## Alcance

La API externa es opcional e independiente del backend propio (`FHIR_BASE_URL` → `http://localhost:8080/fhir/` en la build verificada). Si no hay red, la app continúa funcionando con datos locales.
