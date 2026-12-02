# Matriz de validaciones Ofta App

Producto profesional para **MG Ingeniería**. **Todos los datos son ficticios.** Reglas puras independientes de UI en `util/RutChileno`, `Validadores`, `Fechas`, `ValidacionClinica`, `ValidacionDocumentos`; ViewModel muestra por campo y `ExamenRepository`/`PacienteRepository` repite antes de persistir. Guardar permanece deshabilitado con errores. No se verifican RUT ni servicios externos; no se transmiten datos para validar.

## Matriz

| Regla | Caso válido | Caso inválido | Prueba que cubre | Mensaje / normalización |
|---|---|---|---|---|
| RUT estructura | `12.345.678-5`, `11111111-1`, body 7/8, k→K | body letras, 6/9 dígitos, DV incorrecto, vacío | `RutChilenoTest.aceptaRutsConDigitoVerificadorCorrecto`, `.rechazaDigitoVerificadorIncorrectoConMensajeExacto`, `.exigeCuerpoNumericoDeSieteUOchoDigitos`, `ValidadoresTest.delegaValidacionYFormatoDeRut`, `PacienteRepositoryTest` | canónico puntos/guion; exacto `El RUT ingresado no es válido. Revisa el dígito verificador.` |
| RUT obligatorio, canónico y único | `12.345.678-k` → `12.345.678-K`, `123456785` → canónico | dos pacientes normalizados iguales, RUT vacío | `RutChilenoTest.aceptaKMinusculaYLaNormaliza`, `PacienteRepositoryTest.rutDuplicadoSeRechaza`, DB unique `index_pacientes_rut` | no consulta externa; `Validadores.rutLimpio/rutNormalizado`; canónico persistido |
| Módulo 11 | body `12345678`→5, `11111111`→1, `11111112`→K, `7654321`→6 | DV esperado distinto; `12.345.678-9` | `RutChilenoTest.calculaTodosLosCasosDelModuloOnce`, `.aceptaKMinusculaYLaNormaliza` | factores cíclicos 2,3,4,5,6,7 derecha→izquierda; resto11→0, resto10→K; detalle [evidencia RUT](#evidencia-ejecutada-del-algoritmo-rut) |
| Nombres | `María José`, `Ana María Pérez`, `Juan de la Cruz`, `O'Connor`, `Muñoz`, `Pérez-García`, `Mary Jane` | vacío, 1 carácter, >60, números, símbolos, dobles espacios | `ValidadoresTest.validaNombresIndividualesYCompletos`, `PacientesViewModelTest`, `PacienteRepositoryTest`, `PacientesViewModelTest` | Nombres obligatorios **2–60** separados de Apellidos; trim; colapsar escapes solo donde corresponde; sin dobles espacios; Unicode letras + espacio/guion/apóstrofo |
| Fecha nacimiento | `02/12/2026` edad0, `02/12/1906` edad120, `10/01/2000` | futura, `31/02`, vacía, edad121 | `FechasValidacionTest.nacimientoEsObligatorioNoFuturoYAdmiteHastaCientoVeinteAnios`, `PacienteRepositoryTest`, `ValidadoresTest` | obligatoria, `dd/MM/aaaa` estricta, no futura, edad 0–120 inclusive; `Fechas.edad(...,hoy)` |
| Fecha examen | hoy, `10/01/2000` si nació ese día, histórico no futuro | futura, antes nacimiento, `31/02`, vacía | `FechasValidacionTest.examenEsObligatorioNoFuturoYNoAnteriorAlNacimiento`, `ExamenRepositoryTest`, `FormularioExamenViewModelTest` | obligatoria; no futura; no anterior nacimiento; `Fechas.aIso` una sola conversión; fecha picker `maxDate=hoy` |
| Hora examen | `00:00`, `09:30`, `23:59`; editar registro/detalle | `24:00`, `12:60`, `9:00`, `12:5`, segundos, texto, vacío | `FechasValidacionTest.horaEsEstrictamenteHhMm`, `ValidadoresTest`, `FormularioExamenViewModelTest`, `DetalleExamenViewModelTest`, `ExamenRepositoryTest` | `HH:mm`, exactamente 2+2 dígitos, 00–23/00–59; `La hora debe tener el formato HH:mm, entre 00:00 y 23:59.`; TimePicker + campo; persiste Room/card/detalle/PDF/Drive |
| Teléfono si existe | `912345678`, `9 1234 5678`, `+56 9 1234-5678`, `+56912345678`, vacío opcional | +56 9 sin 8, `12345678`, otro país, letras, símbolo extra | `ValidadoresTest.validaYNormalizaTelefonosChilenos`, `PacienteRepositoryTest`, `PacientesViewModelTest` | normaliza `+569XXXXXXXX`; acepta espacios/guiones; no inventa número; `+56 9 seguido de 8 dígitos` |
| Correo si existe | `nombre.apellido+x@empresa.cl`, vacío opcional | mal dominio, espacios internos, >254 | `ValidadoresTest.validaCorreoBasicoYOpcional`, `PacienteRepositoryTest`, `PacientesViewModelTest` | trim; formato válido; no verifica cuenta real |
| Previsión | Fonasa/Isapre/Particular/Sin especificar | vacía | `PacienteRepositoryTest`, `PacientesViewModelTest` | obligatoria no clínica |
| Campos obligatorios examen | paciente, fecha, hora, tipo, sucursal, profesional, ojo, estado | falta cualquiera, rol no permitido, transición inválida | `FormularioExamenViewModelTest`, `ReglasExamenTest`, `ExamenRepositoryTest` | no persiste con errores; repositorio independiente; observaciones/conclusión no inventadas; reglas de doc por estado |
| Agudeza visual OD/OI | vacío (no medido), `1`, `1,0`, `1.00`, `0.01`, `2,00`, `0.75` | no numérico, `0`, `2.01`, negativo, NaN/infinito, `1.2.3`, `1e0` | `ValidacionClinicaTest.validaLimitesDeAgudezaVisual`, `.normalizaDecimalesConComaOPunto`, `ExamenRepositoryTest`, `PdfReportPuroTest` | opcional; si se ingresa 0.01–2.00 decimal sin unidad; coma→punto; unidad `decimal`; referencia PDF ≥1.00 no es diagnóstico |
| Presión intraocular OD/OI | vacío, `5`, `12,5`, `21`, `60.0` | no numérico, `<5`, `>60`, NaN/infinito | `ValidacionClinicaTest.validaLimitesDePresionIntraocular`, `ExamenRepositoryTest.guardarRechazaResultadosClinicosFueraDeRango`, `ExamenRepositoryTest.guardarNormalizaResultadosClinicosConComa`, `PdfReportPuroTest` | opcional; si se ingresa 5.0–60.0; mmHg; referencia clínica 10–21 no rechaza dentro del rango plausible |
| Refracción esférica | vacío, `-30`, `-0,50`, `0`, `+1.25`, `30,00` | `<-30`, `>30`, no numérico | `ValidacionClinicaTest.validaLimitesDeRefraccionEsferica`, `ExamenRepositoryTest.guardarRechazaResultadosClinicosFueraDeRango`, `ExamenRepositoryTest.guardarNormalizaResultadosClinicosConComa`, `PdfReportPuroTest` | opcional; -30.00–+30.00 dioptrías; coma→punto; acepta signo; referencia individual |
| Longitud axial | vacío, `15`, `23,5`, `24.5`, `40,0` | `<15`, `>40`, no numérico | `ValidacionClinicaTest.validaLimitesDeLongitudAxial`, `ExamenRepositoryTest.guardarRechazaResultadosClinicosFueraDeRango`, `ExamenRepositoryTest.guardarNormalizaResultadosClinicosConComa`, `PdfReportPuroTest` | opcional; 15.0–40.0 mm; normalizado; referencia PDF 22.0–24.5 no sustituye diagnóstico |
| Adjunto formato | `.pdf/application/pdf`, `.jpg/.jpeg/image/jpeg`, `.png/image/png`, insensible caso, ≤10 MiB | WEBP, GIF, TXT, extensión/MIME incompatibles, vacío, desconocido, negativo | `ValidacionDocumentosTest.*`, `DocumentoRepositoryTest.*` | solo PDF/JPG/JPEG/PNG; límite **10 MiB = 10.485.760 bytes**; exactly limit OK; byte siguiente no; copia interna; no imagen clínica automática; `contentResolver` MIME conserva; no análisis malware |
| Estados clínicos | rol/transición/doc correctos | rol no permite, vuelta indebida, observado sin motivo, validar sin doc | `ReglasExamenTest`, `ReglasRolTest`, `DetalleExamen*` | Pendiente/Validado/Observado/Entregado con texto+icono+forma |
| Sincronización Drive | Pendiente offline, Sincronizado tras API, Error token/cuota/red | no inferir éxito local | `GoogleDriveServiceTest`, `ExamenRepositoryTest` | WorkManager persistente; unique por examen; backoff; idempotente |

`PacienteRepositoryTest`, `FormularioExamenViewModelTest`, `PacientesViewModelTest`, `PdfReportPuroTest` y `Drive*` no son claims de ejecución individual si no aparecen en el reporte XML/JUnit; la lista final debe revisarse con `testDebugUnitTest`. Los 212+ tests ejecutados actualmente cubren los nombres exactos indicados donde existen. No se afirma cobertura instrumentada no ejecutada.

## Evidencia ejecutada del algoritmo RUT

Algoritmo aplicado a body sin separadores: `d_i * (2 + ((n-1-i) mod 6))`, `resto=sum mod 11`, `dv=11-resto`, `11→0`, `10→K`, comparación case-insensitive para k. Cálculo local reproducible con `RutChileno.calcularDv`; no consulta registro real.

| Caso | Body | DV esperado | Entrada probada | Resultado | Prueba |
|---|---|---|---|---|---|
| Obligatorio módulo11 | `12345678` | `5` | `12.345.678-5` | Válido | `RutChilenoTest.aceptaRutsConDigitoVerificadorCorrecto` |
| DV incorrecto | `12345678` | `5`, se ingresa `9` | `12.345.678-9` | Inválido + mensaje exacto | `RutChilenoTest.rechazaDigitoVerificadorIncorrectoConMensajeExacto` |
| Repetido válido | `11111111` | `1` | `11.111.111-1` | Válido | `RutChilenoTest.aceptaRutsConDigitoVerificadorCorrecto`; `.calculaTodosLosCasosDelModuloOnce` |
| k minúscula | `11111112` | `K` | `11.111.112-k` | Válido + canónico K | `RutChilenoTest.aceptaKMinusculaYLaNormaliza` |
| K calculado | `11111112` | `K` | `11.111.112-K` | `calcularDv=K`, válido | `RutChilenoTest.aceptaKMinusculaYLaNormaliza` |
| Body 7 | `7654321` | `6` | `7.654.321-6` | Válido; canónico body 7 | `RutChilenoTest.aceptaRutsConDigitoVerificadorCorrecto`; `.calculaTodosLosCasosDelModuloOnce` |
| Body 6 | `123456` | `4` calculado pero no consultado | `123.456-4` | Inválido por longitud | `RutChilenoTest.exigeCuerpoNumericoDeSieteUOchoDigitos`; `.calcular...` no admite body6 |
| Body9 | `123456789` | ninguno | `123456789-0` | Inválido por longitud | `RutChilenoTest.exigeCuerpoNumericoDeSieteUOchoDigitos` |
| Letras | `1234567A` | ninguno | `12.345.67A-5` | Inválido | `RutChilenoTest.exigeCuerpoNumericoDeSieteUOchoDigitos` |
| Ceros | `00000000` | ninguno | `00.000.000-0` | Inválido | `RutChilenoTest.exigeCuerpoNumericoDeSieteUOchoDigitos` |

Comando para evidencia total: `./gradlew.bat testDebugUnitTest`. Resultado actual **BUILD SUCCESSFUL; 212 tests**. Los RUT de demo se generan con `Random(seed)`, bodies no reales y DV `RutChileno.calcularDv`, sin verificación externa.

## Rangos clínicos: justificación y no diagnóstico

Son **filtros de entrada para rechazar valores no plausibles**, no rangos diagnósticos, no umbrales automáticos, no recomendaciones. No alterar valores clínicos silenciosamente; coma→punto y trim; valor no registrado permite no medir. La referencia PDF es separada del rango plausible.

| Campo | Unidad | Entrada válida | Referencia PDF (no regla de guardado) | Justificación técnica |
|---|---|---|---|---|
| Agudeza visual OD/OI | decimal Snellen/VAR sin unidad obligatoria | 0.01–2.00 | ≥1.00 | acepta límites conservadores 0.01 y baja visión; 2.00 permite medida mejor que 1 sin diagnosticar; rechaza 0/negativos/no numéricos |
| Presión intraocular OD/OI | mmHg | 5.0–60.0 | 10–21 | excluye valores implausibles/errores de captura; 5/60 límites deliberadamente amplios, no umbral patológico |
| Refracción esférica | dioptrías (D) | -30.00–+30.00 | según evaluación profesional | rango amplio para no rechazar usuarios; no prescribe ni calcula refracción; signo explícito |
| Longitud axial | mm | 15.0–40.0 | 22.0–24.5 | acepta variabilidad anatómica; referencia típica no regla diagnóstica; rechaza fuera de plausible |
| Observaciones/conclusión | texto | ≤500, trim; observado requiere motivo | campo completo | no autocompleta diagnóstico; no emite conclusión automática |

Para cada clínico, `CampoClinico` expone `minimo`, `maximo`, `unidad`; `ValidacionClinica.error` devuelve mensaje español y `ValidacionClinica.normalizarDecimal` produce punto; ViewModel y Repository aplican la misma regla. `ExamenOftalmologico.resultados` genera tabla PDF. `No registrado` no equivale a cero.

## Evidencia de ejecución

- `./gradlew.bat testDebugUnitTest`: 212 tests, BUILD SUCCESSFUL en el último run; ver `app/build/reports/tests/testDebugUnitTest/index.html`, `app/build/test-results/testDebugUnitTest/*.xml`.
- Nueva ejecución final en [ENTREGA.md](ENTREGA.md), sin hardcodear una afirmación de verde.
- Tests unitarios no prueban OAuth real, cuota real, red real ni renderizado Android. Drive usa cliente simulado. PDF instrumentado no ejecutado sin emulador soportado; ver [PDF_PROFESIONAL.md](PDF_PROFESIONAL.md).
