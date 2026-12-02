# Informe PDF profesional

Ofta App genera `Examen_AAAA-MM-DD_HHmm.pdf` con `android.graphics.pdf.PdfDocument`; no añade dependencias de licencia restrictiva. Formato **A4 (595 × 842 pt), margen 40 pt**.

## Contenido

1. Encabezado: centro oftalmológico configurable, Ofta App, MG Ingeniería como cliente, `Informe de examen oftalmológico`, número corto y fecha emisión.
2. **Identificación del paciente**: nombre, RUT, nacimiento, edad calculada.
3. **Datos del examen**: fecha, hora, tipo, profesional responsable ficticio, sucursal, ojo, estado.
4. **Resultados**: parámetro, valor, unidad, referencia; líneas finas, sin color, `No registrado` si no se mide.
5. **Observaciones y conclusión**.
6. **Firma**: línea vacía `Firma y timbre del profesional`.

Cada hoja incluye `Página X de Y`, `Datos ficticios, solo para demostración.`, `Documento generado por Ofta App.`. No emite diagnóstico. Los adjuntos no se insertan automáticamente en el informe.

## Pruebas y ejemplo

Lógica pura `ContenidoInformePdf`/`PdfLayout` produce líneas y paginación, verificando campos/pie sin extraer texto de PDF. Prueba instrumentada genera PDF Android real y verifica `PdfRenderer.pageCount`. `PdfDocument` no expone extracción de texto; para revisar contenido visualmente abrir PDF o usar herramienta externa en QA.

Ruta instrumentada:

```text
OftaAppKotlin/app/build/outputs/ofta-pdf-example/Informe_ejemplo_ofta.pdf
```

Generar en dispositivo/emulador conectado con la tarea `connectedDebugAndroidTest`; las pruebas JVM no afirman haber extraído texto binario. Evidencia final: [ENTREGA.md](ENTREGA.md).
