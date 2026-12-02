# Accesibilidad visual y transversal

Ofta App aplica Material 3 y `MaterialTheme.colorScheme`, sin colores de pantalla hardcodeados. Todos los datos son ficticios.

## Temas

- Claro sobre `#F4FAF8`; oscuro siguiendo sistema; `darkTheme` explícito.
- Paleta base clara `#0B7A63`, secundario `#0F766E`, texto `#14201D`, fondos accesibles.
- **Alto contraste** independiente y persistente; variantes claro/oscuro. No reemplaza TalkBack ni simulación CVD.
- **Texto grande** independiente, factor 1.2; se combina con escala de fuente Android hasta 200% sin recortar ni superponer. Contenido con scroll, `sp`, sin `maxLines` en datos esenciales y anchos adaptables.
- No hay información que dependa solo de color: estado con texto + icono + forma, sincronización con texto + icono, campo con mensaje, botón con etiqueta, seleccionado con check/estado, PDF tabla sin color, búsqueda no filtra por color.
- `#4DB6AC` **no se usa como texto**; original 2.44:1 sobre blanco. Secundario corregido #0F766E 5.47:1. Detalle exacto y pares: [CONTRASTE.md](CONTRASTE.md).
- `ContentDescription` en español para iconos interactivos/informativos; iconos duplicados de etiqueta marcados decorativos. `mergeDescendants`, `Role.Button/RadioButton`, heading, `stateDescription`, `Text` para acción.
- Áreas táctiles mínimas **48 dp**, botones principales ≥48 dp, navegación ≥56 dp, scroll, `imePadding`, foco no oculto.
- `Label`, `placeholder` distinto del valor, `isError`, `supportingText`, `KeyboardType`, `ImeAction`, acción Guardar deshabilitada con errores.
- Estados pendiente/completado/urgente/error/seleccionado/deshabilitado claros. No hay estado “urgente” clínico inventado; Observado + warning + texto cubre revisión, Pendiente + schedule + texto cubre acción.
- Local notifications no agregan datos personales a logs; documentos usan FileProvider y confirmación.
- No hay animaciones obligatorias; no se añaden transiciones que deban reducirse. Cualquier movimiento futuro debe respetar `ANIMATOR_DURATION_SCALE=0`, `Settings.Global` reduce motion y `MaterialTheme.motionScheme`.

## Simulación de daltonismo

Mi perfil permite Normal, Protanopia, Deuteranopia, Protanomalía, Deuteranomalía, Tritanopia, Tritanomalía, Acromatopsia y Acromatomalía. `MatrizDaltonismo` aplica matrices no diagnósticas. Pruebas `MatrizDaltonismoTest` verifican Protanopia, Deuteranopia, Tritanopia, Acromatopsia, neutros, matriz 4×5, persistencia; escenario manual recomendado aplicar simulador Android/CVD externo y recorrer todas las pantallas. Estados no pierden significado sin color.

## TalkBack 200%

Recorrido verificable: login → dashboard → paciente → registrar/editar → hora → resultados → adjunto → Guardar → Drive → historial → PDF → Mi perfil → Alto contraste → Texto grande. Probar `adb shell settings put system font_scale 2.0`, TalkBack y escala 1.0 + Texto grande. No se afirma aquí una ejecución real sin evidencia; ver [ENTREGA.md](ENTREGA.md).
