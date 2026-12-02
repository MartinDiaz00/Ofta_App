# Recorrido de video pitch (60–90 segundos)

**Ofta App · MG Ingeniería · datos ficticios, solo para demostración.** Este recorrido omite login **únicamente en build debug**. En release el acceso directo no existe y se conserva el login local.

## Requisitos

- `./gradlew.bat assembleDebug`.
- Instalar `app/build/outputs/apk/debug/app-debug.apk`.
- Datos demo semilla seguros y válidos creados localmente. No hay credenciales reales.
- Para mostrar Drive real, conectar cuenta autorizada manualmente desde Mi perfil. Sin esa credencial, mostrar **Pendiente/No configurado** sin interrumpir el recorrido; no afirmar sincronización.

## Guion recomendado

| Tiempo | Pantalla | Acción |
|---|---|---|
| 0–8 s | Menú principal | Abrir app y mostrar rol `Administrador`, datos ficticios, accesibilidad. |
| 8–18 s | Exámenes | Buscar nombre con/sin tildes o RUT; filtros estado; hora HH:mm; cards. |
| 18–32 s | Registrar examen | Elegir paciente ficticio, fecha no futura, **hora editable**, tipo y profesional; completar AV/PIO y conclusión; adjuntar PDF/JPG/PNG opcional. |
| 32–43 s | Guardar | Guardar sin errores; Room; estado independiente; ver `Sincronizado` si Drive confirma, `Pendiente` si offline o `Error` con motivo; PDF local siempre precede a Drive. |
| 43–52 s | Historial | Volver a Exámenes; orden fecha/hora; filtrar; buscar sin tildes; ficha paciente. |
| 52–63 s | Detalle | Ver datos, resultados tabla, observaciones/conclusión, hora editable, adjunto y estado Drive; editar hora y ver resultado. |
| 63–75 s | PDF | `Ver PDF`; A4; identificación; examen; resultados; firma; pie `Página X de Y`, `Datos ficticios, solo para demostración.`; compartir opcional. |
| 75–90 s | Mi perfil | Datos personales; Rol y permisos; Accesibilidad; Cuenta; **Alto contraste**, **Texto grande**, daltonismo; Drive; cerrar sesión. |

Durante la demo no mostrar credenciales, tokens, local.properties ni datos personales reales. No prometer diagnóstico. Usar datos ficticios; si FHIR se muestra, solo con backend de demostración explícitamente autorizado.
