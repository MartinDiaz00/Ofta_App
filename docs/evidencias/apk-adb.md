# Evidencia — APK release firmada e instalación por ADB

**Fecha de verificación:** 2026-11-21.

## Artefacto

`OftaAppKotlin/app/build/outputs/apk/release/app-release.apk` — APK release firmada, `versionCode 2` / `versionName 1.1.0`. La firma se lee de `OftaAppKotlin/keystore.properties` (ignorado por Git); la llave `.jks` no está en el repositorio.

## Compilación y despliegue (dispositivo físico)

```bash
cd OftaAppKotlin
./gradlew.bat assembleRelease --no-daemon -PFHIR_BASE_URL=http://localhost:8080/fhir/

adb devices                                  # ZY22LGGDNZ  device
adb -s ZY22LGGDNZ reverse tcp:8080 tcp:8080
adb -s ZY22LGGDNZ install -r app/build/outputs/apk/release/app-release.apk
# -> Success
```

`adb reverse` es necesario porque en el teléfono `localhost` apunta al propio dispositivo: el puerto 8080 se redirige al backend que corre en el PC. La URL compilada quedó como `http://localhost:8080/fhir/` y se confirma en la app: **Perfil → Probar conexión API/HAPI FHIR**.

## Comprobación rápida posterior

```bash
curl -i http://localhost:8080/api/status       # 200
curl -i http://localhost:8080/fhir/metadata    # 200
```

## Smoke final en el teléfono (2026-11-21)

Con la APK recompilada tras revertir el visor embebido:

1. Login con cuenta demo (`admin.ofta` / `1234`, completada desde **Ver cuentas demo**).
2. **Perfil → Consultar API externa (HAPI público)** → `API externa OK · 3 nombres sintéticos · https://hapi.fhir.org/baseR4/` (Desmond Underwood, Florence Calderon, Quincy Kowalski).
3. **Exámenes → exa-001** → el detalle ya no muestra «Ver retina sintética con zoom»; solo «Ver PDF» y «Compartir PDF».
4. **Ver PDF** vuelve a generar el informe y abrirlo con la app del sistema via `FileProvider`; sin crashes en `logcat`.
5. Tras recompilar con la foto automática: **Exámenes → Registrar nuevo examen** → «Registrar examen». El detalle muestra `Documentos adjuntos` con `fondo_ojo_XX.jpg`. Repetido en cinco exámenes nuevos: `fondo_ojo_18.jpg`, `fondo_ojo_14.jpg`, `fondo_ojo_07.jpg`, `fondo_ojo_19.jpg` y `fondo_ojo_08.jpg` (sin repeticiones). El formulario indica: «Al guardar se adjuntará automáticamente una foto real de fondo de ojo…».
6. Con la build debug instalada temporalmente para poder usar `run-as`, se creó un examen con `fondo_ojo_13.jpg`, se tocó **Ver PDF** y se extrajo `files/reportes/informe_exa-ab5706cc-e36c-4640-85aa-61a6a331ec04.pdf`. El PDF con foto ocupa 741.242 bytes y contiene 1 objeto `/Subtype /Image`; un informe antiguo sin foto ocupa 33.586 bytes y contiene 0. El adjunto JPG sigue listado en el detalle. Después se reinstaló la APK release.
