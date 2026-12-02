# Runbook ensayado — modificación en vivo < 5 min (IE 3.1.3)

**Cambio elegido (una línea, visible y reversible):** etiqueta del campo de usuario en el login.

- Archivo: `OftaAppKotlin/app/src/main/java/com/equipo7/oftaapp/ui/screens/LoginScreen.kt`
- Línea exacta: **264**
- Antes: `label = { Text("Usuario") },`
- Después: `label = { Text("Usuario demo") },`

No toca lógica de negocio, red, Room ni firma. **Este documento no aplica el cambio**: es solo el guion ensayado.

## Preparación (antes de la evaluación, sincronizar con el equipo)

```bash
cd OftaAppKotlin
./gradlew.bat :app:assembleDebug --no-daemon -PFHIR_BASE_URL=http://localhost:8080/fhir/
adb -s ZY22LGGDNZ reverse tcp:8080 tcp:8080
```

Tener Android Studio abierto en `LoginScreen.kt` con el cursor en la línea 264, dispositivo `ZY22LGGDNZ` conectado y backend en `http://localhost:8080`.

## Ejecución cronometrada (objetivo < 5 min)

| Tiempo | Acción | Comprobación |
|---|---|---|
| 0:00–0:30 | Abrir `LoginScreen.kt`, ir a la línea 264 | La línea original `Text("Usuario")` es visible |
| 0:30–0:45 | Editar solo esa línea a `Text("Usuario demo")` | Diff de una línea; `Ctrl+S` |
| 0:45–1:30 | Android Studio → **Apply Changes / Live Edit** en el dispositivo | La app reinicia la pantalla de login |
| 1:30–2:00 | Mostrar el campo de usuario en el teléfono | La etiqueta dice **Usuario demo** |
| 2:00–2:30 | Narrar: ubicación, cambio, por qué es seguro | — |
| 2:30–3:00 | (Opcional) abrir Perfil → "Probar conexión API/HAPI FHIR" | `FHIR OK (http://localhost:8080/fhir/)` |
| 3:00–3:30 | Explicar rollback y ejecutarlo | Vuelve a `Usuario` |

**Fallback sin Live Edit:** `./gradlew.bat :app:assembleDebug --no-daemon` y `adb -s ZY22LGGDNZ install -r app/build/outputs/apk/debug/app-debug.apk`. Precalentar Gradle antes de la demo para no superar 5 minutos.

## Rollback

1. Restaurar la línea 264 a `label = { Text("Usuario") },`.
2. Apply Changes / recompilar y reinstalar.
3. Verificar en pantalla que la etiqueta volvió a **Usuario**.

**Tiempo total ensayado:** ~3 minutos (margen para preguntas). Sin cambios en archivos fuera de esta línea.
