# Matriz de contraste WCAG real

Ofta App calcula `L = 0.2126R + 0.7152G + 0.0722B` sobre canales linealizados sRGB y `ratio = (Lmax + 0.05) / (Lmin + 0.05)`. Valores opacos del `ColorScheme`, dos decimales. Texto normal mínimo **4.5:1**; texto grande, iconos y bordes de componente mínimo **3:1**. Las pruebas `TemaContrasteTest` calculan todos los pares, incluidos contenedores.

- **Original secundario #4DB6AC sobre #FFFFFF: 2.44:1 → NO cumple.** Por eso no se usa como texto; se reemplaza por #0F766E.
- **#0F766E sobre #FFFFFF: 5.47:1 → cumple.**
- En simulación CVD nunca se usa solo color: texto, icono y forma conservan el estado; PDF no usa color.


## Claro

| Combinación | Fondo | Contenido | Ratio | Resultado |
|---|---|---|---:|---|
| onPrimary sobre primary | #0B7A63 | #FFFFFF | 5.28:1 | Cumple texto normal |
| onPrimaryContainer sobre primaryContainer | #E0F7EF | #063F34 | 10.59:1 | Cumple texto normal |
| onSecondary sobre secondary | #0F766E | #FFFFFF | 5.47:1 | Cumple texto normal |
| onSecondaryContainer sobre secondaryContainer | #DFF5F1 | #073F3B | 10.36:1 | Cumple texto normal |
| onTertiary sobre tertiary | #9A3412 | #FFFFFF | 7.31:1 | Cumple texto normal |
| onTertiaryContainer sobre tertiaryContainer | #FFFFFF | #7C2D12 | 9.37:1 | Cumple texto normal |
| onError sobre error | #B91C1C | #FFFFFF | 6.47:1 | Cumple texto normal |
| onErrorContainer sobre errorContainer | #FFFFFF | #991B1B | 8.31:1 | Cumple texto normal |
| onBackground sobre background | #F4FAF8 | #14201D | 15.85:1 | Cumple texto normal |
| onSurface sobre surface | #FFFFFF | #14201D | 16.75:1 | Cumple texto normal |
| onSurfaceVariant sobre surfaceVariant | #EAF3EE | #43524C | 7.28:1 | Cumple texto normal |
| inverseOnSurface sobre inverseSurface | #26332E | #EAF3EE | 11.63:1 | Cumple texto normal |
| outline sobre background | #F4FAF8 | #64766E | 4.56:1 | Cumple componente |
| outlineVariant sobre background | #F4FAF8 | #71827A | 3.84:1 | Cumple componente |
| outline sobre surface | #FFFFFF | #64766E | 4.82:1 | Cumple componente |
| outlineVariant sobre surface | #FFFFFF | #71827A | 4.06:1 | Cumple componente |
| outline sobre surfaceVariant | #EAF3EE | #64766E | 4.26:1 | Cumple componente |
| outlineVariant sobre surfaceVariant | #EAF3EE | #71827A | 3.58:1 | Cumple componente |
| outline sobre surfaceContainer | #F5FAF7 | #64766E | 4.57:1 | Cumple componente |
| outlineVariant sobre surfaceContainer | #F5FAF7 | #71827A | 3.84:1 | Cumple componente |
| outline sobre surfaceContainerHighest | #EAF3EE | #64766E | 4.26:1 | Cumple componente |
| outlineVariant sobre surfaceContainerHighest | #EAF3EE | #71827A | 3.58:1 | Cumple componente |

## Oscuro

| Combinación | Fondo | Contenido | Ratio | Resultado |
|---|---|---|---:|---|
| onPrimary sobre primary | #76D7BE | #00382D | 7.63:1 | Cumple texto normal |
| onPrimaryContainer sobre primaryContainer | #075443 | #B8F1DF | 7.08:1 | Cumple texto normal |
| onSecondary sobre secondary | #80D0C8 | #003733 | 7.39:1 | Cumple texto normal |
| onSecondaryContainer sobre secondaryContainer | #0D504A | #B9EAE3 | 7.04:1 | Cumple texto normal |
| onTertiary sobre tertiary | #F2B85C | #452A00 | 7.44:1 | Cumple texto normal |
| onTertiaryContainer sobre tertiaryContainer | #684100 | #FFE0A6 | 7.02:1 | Cumple texto normal |
| onError sobre error | #FFB4AB | #690005 | 7.72:1 | Cumple texto normal |
| onErrorContainer sobre errorContainer | #93000A | #FFDAD6 | 7.24:1 | Cumple texto normal |
| onBackground sobre background | #0E1613 | #DDE7E2 | 14.53:1 | Cumple texto normal |
| onSurface sobre surface | #111A17 | #DDE7E2 | 14.02:1 | Cumple texto normal |
| onSurfaceVariant sobre surfaceVariant | #3D4944 | #C0CCC5 | 5.68:1 | Cumple texto normal |
| inverseOnSurface sobre inverseSurface | #DDE7E2 | #2B332F | 10.27:1 | Cumple texto normal |
| outline sobre background | #0E1613 | #A0AFA6 | 8.03:1 | Cumple componente |
| outlineVariant sobre background | #0E1613 | #899A90 | 6.20:1 | Cumple componente |
| outline sobre surface | #111A17 | #A0AFA6 | 7.75:1 | Cumple componente |
| outlineVariant sobre surface | #111A17 | #899A90 | 5.99:1 | Cumple componente |
| outline sobre surfaceVariant | #3D4944 | #A0AFA6 | 4.11:1 | Cumple componente |
| outlineVariant sobre surfaceVariant | #3D4944 | #899A90 | 3.17:1 | Cumple componente |
| outline sobre surfaceContainer | #141D19 | #A0AFA6 | 7.53:1 | Cumple componente |
| outlineVariant sobre surfaceContainer | #141D19 | #899A90 | 5.81:1 | Cumple componente |
| outline sobre surfaceContainerHighest | #29332E | #A0AFA6 | 5.71:1 | Cumple componente |
| outlineVariant sobre surfaceContainerHighest | #29332E | #899A90 | 4.41:1 | Cumple componente |

## Alto contraste claro

| Combinación | Fondo | Contenido | Ratio | Resultado |
|---|---|---|---:|---|
| onPrimary sobre primary | #005443 | #FFFFFF | 8.94:1 | Cumple texto normal |
| onPrimaryContainer sobre primaryContainer | #D8FFF1 | #00291F | 14.58:1 | Cumple texto normal |
| onSecondary sobre secondary | #005C56 | #FFFFFF | 7.88:1 | Cumple texto normal |
| onSecondaryContainer sobre secondaryContainer | #D7FFF8 | #002F2B | 13.56:1 | Cumple texto normal |
| onTertiary sobre tertiary | #603000 | #FFFFFF | 10.94:1 | Cumple texto normal |
| onTertiaryContainer sobre tertiaryContainer | #FFE3B5 | #321800 | 13.35:1 | Cumple texto normal |
| onError sobre error | #8C0009 | #FFFFFF | 9.91:1 | Cumple texto normal |
| onErrorContainer sobre errorContainer | #FFDAD6 | #410003 | 13.25:1 | Cumple texto normal |
| onBackground sobre background | #FFFFFF | #000000 | 21.00:1 | Cumple texto normal |
| onSurface sobre surface | #FFFFFF | #000000 | 21.00:1 | Cumple texto normal |
| onSurfaceVariant sobre surfaceVariant | #EDF1EE | #101512 | 16.18:1 | Cumple texto normal |
| inverseOnSurface sobre inverseSurface | #000000 | #FFFFFF | 21.00:1 | Cumple texto normal |
| outline sobre background | #FFFFFF | #34443C | 10.30:1 | Cumple componente |
| outlineVariant sobre background | #FFFFFF | #526158 | 6.54:1 | Cumple componente |
| outline sobre surface | #FFFFFF | #34443C | 10.30:1 | Cumple componente |
| outlineVariant sobre surface | #FFFFFF | #526158 | 6.54:1 | Cumple componente |
| outline sobre surfaceVariant | #EDF1EE | #34443C | 9.04:1 | Cumple componente |
| outlineVariant sobre surfaceVariant | #EDF1EE | #526158 | 5.74:1 | Cumple componente |
| outline sobre surfaceContainer | #F5F7F6 | #34443C | 9.58:1 | Cumple componente |
| outlineVariant sobre surfaceContainer | #F5F7F6 | #526158 | 6.08:1 | Cumple componente |
| outline sobre surfaceContainerHighest | #E7ECE9 | #34443C | 8.62:1 | Cumple componente |
| outlineVariant sobre surfaceContainerHighest | #E7ECE9 | #526158 | 5.48:1 | Cumple componente |

## Alto contraste oscuro

| Combinación | Fondo | Contenido | Ratio | Resultado |
|---|---|---|---:|---|
| onPrimary sobre primary | #A8F4D9 | #00281E | 12.56:1 | Cumple texto normal |
| onPrimaryContainer sobre primaryContainer | #003F30 | #D4FFEE | 11.03:1 | Cumple texto normal |
| onSecondary sobre secondary | #A9F2E7 | #002E2A | 11.61:1 | Cumple texto normal |
| onSecondaryContainer sobre secondaryContainer | #00413B | #E0FFF8 | 10.90:1 | Cumple texto normal |
| onTertiary sobre tertiary | #FFD28A | #382000 | 10.79:1 | Cumple texto normal |
| onTertiaryContainer sobre tertiaryContainer | #573500 | #FFF0D5 | 9.76:1 | Cumple texto normal |
| onError sobre error | #FFD2CD | #4D0003 | 11.66:1 | Cumple texto normal |
| onErrorContainer sobre errorContainer | #7E0010 | #FFF0EF | 10.01:1 | Cumple texto normal |
| onBackground sobre background | #000000 | #FFFFFF | 21.00:1 | Cumple texto normal |
| onSurface sobre surface | #000000 | #FFFFFF | 21.00:1 | Cumple texto normal |
| onSurfaceVariant sobre surfaceVariant | #171C19 | #FFFFFF | 17.26:1 | Cumple texto normal |
| inverseOnSurface sobre inverseSurface | #FFFFFF | #000000 | 21.00:1 | Cumple texto normal |
| outline sobre background | #000000 | #FFFFFF | 21.00:1 | Cumple componente |
| outlineVariant sobre background | #000000 | #D8E2DC | 15.83:1 | Cumple componente |
| outline sobre surface | #000000 | #FFFFFF | 21.00:1 | Cumple componente |
| outlineVariant sobre surface | #000000 | #D8E2DC | 15.83:1 | Cumple componente |
| outline sobre surfaceVariant | #171C19 | #FFFFFF | 17.26:1 | Cumple componente |
| outlineVariant sobre surfaceVariant | #171C19 | #D8E2DC | 13.01:1 | Cumple componente |
| outline sobre surfaceContainer | #0A0D0B | #FFFFFF | 19.53:1 | Cumple componente |
| outlineVariant sobre surfaceContainer | #0A0D0B | #D8E2DC | 14.72:1 | Cumple componente |
