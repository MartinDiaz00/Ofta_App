# Evidencia — Cobertura JaCoCo dirigida

**Fecha de verificación:** 2026-11-21.

## Comando ejecutado

```bash
cd OftaAppKotlin
./gradlew.bat assembleDebug testDebugUnitTest assembleRelease lintDebug --no-daemon -PFHIR_BASE_URL=http://localhost:8080/fhir/
./gradlew.bat jacocoTargetedReport --no-daemon -PFHIR_BASE_URL=http://localhost:8080/fhir/
# -> BUILD SUCCESSFUL
```

## Resultado

- **147 tests** unitarios ejecutados, 0 fallos.
- **Cobertura de líneas dirigida: 95,4 %** (1640 líneas cubiertas / 79 no cubiertas; objetivo de rúbrica > 90 %).
- **Cobertura de instrucciones dirigida: 91,8 %** (13475 instrucciones cubiertas / 1208 no cubiertas).
- Reporte XML: `OftaAppKotlin\app\build\reports\jacoco\targeted\report.xml`.
- Reportes HTML/CSV: `OftaAppKotlin\app\build\reports\jacoco\targeted\html\` y `...\report.csv`.

La tarea `jacocoTargetedReport` se define en `OftaAppKotlin/app/build.gradle.kts:123-169` y mide ViewModels, repositorios, red, modelos y utilidades, excluyendo infraestructura Android (archivos/PDF) y clases generadas.
