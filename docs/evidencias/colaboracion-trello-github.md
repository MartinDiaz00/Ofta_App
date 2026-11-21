# Plantilla de colaboración — Trello / GitHub

**Estado:** plantilla y títulos propuestos. **No se realizaron commits ni se crearon tableros/PRs.** Completar con la cuenta real del grupo y el remote definitivo (pendiente de confirmación humana).

## Títulos de commit sugeridos (uno por cambio, sin agrupar evidencias ajenas)

1. `docs(readme): precisar offline-first y APIs FHIR opcionales`
2. `fix(formulario): usar fecha actual y rechazar fechas anteriores a hoy`
3. `docs(evidencias): Swagger/RBAC, API externa HAPI, APK/ADB y cobertura`
4. `docs(informe): actualizar estado final de tercera evaluación`
5. `test(coverage): reporte JaCoCo dirigido 95.66% (143 pruebas)`

> Nota: el ítem 2 modifica `FormularioExamenViewModel.kt`; el ítem 5 corresponde al trabajo de cobertura ya realizado por otro agente. No incluir `keystore.properties`, `.jks`, `local.properties` ni capturas con datos personales.

## Trello — tarjetas sugeridas

| Tarjeta | Checklist | Evidencia adjunta / enlace |
|---|---|---|
| EP4.2 Swagger y RBAC | `curl` de 5 endpoints; 403/403/201 por rol | `docs/evidencias/swagger-rbac.md` |
| EP4.3 API externa HAPI | `metadata` 200; botón en Perfil | `docs/evidencias/api-externa-hapi.md` |
| EP4.6 Cobertura >90 % | 147 tests; 95,4 % líneas / 91,8 % instrucciones; XML | `docs/evidencias/cobertura.md` |
| EP4.7 APK release | Firma, install `-r`, `adb reverse` | `docs/evidencias/apk-adb.md` |
| Foto automática del examen | 20 JPG reales, ciclo sin repetición, adjunto verificado | `docs/evidencias/fotos_examenes.md` |
| PDF con foto del examen | Imagen real al final del informe; JPG conservado como adjunto | `docs/evidencias/apk-adb.md` |
| EP5 3.1.3 Cambio en vivo | Runbook ensayado <5 min | `docs/evidencias/runbook-cambio-en-vivo.md` |
| EP5 3.3.2 Colaboración | Commits propios, PR revisado | Este archivo + historial de GitHub |

## GitHub — plantilla de descripción de PR

```markdown
### Cambio
<una línea: qué cambia y por qué>

### Evidencia
- Swagger/RBAC: docs/evidencias/swagger-rbac.md
- API externa: docs/evidencias/api-externa-hapi.md
- APK firmada + ADB: docs/evidencias/apk-adb.md
- Foto automática: docs/evidencias/fotos_examenes.md
- Foto dentro del PDF: docs/evidencias/apk-adb.md
- Cobertura (147 tests, 95,4 % líneas / 91,8 % instrucciones): docs/evidencias/cobertura.md
- Modificación en vivo (<5 min): docs/evidencias/runbook-cambio-en-vivo.md

### Verificación local
./gradlew.bat assembleDebug testDebugUnitTest jacocoTargetedReport --no-daemon

### Checklist
- [ ] Sin secretos ni keystore en el diff
- [ ] Gradle BUILD SUCCESSFUL / 147 tests
- [ ] Revisado por otro integrante
```

**Confirmación humana requerida:** dueño/URL del tablero Trello, remote de GitHub y autoría de los commits, y momento real de la demo.
