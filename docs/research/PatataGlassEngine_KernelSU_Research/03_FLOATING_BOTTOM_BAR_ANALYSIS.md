# 03 — Análisis de `FloatingBottomBar.kt` y `BottomBarMiuix.kt`

`VERIFICADO` Análisis conceptual de `FloatingBottomBar.kt` (491 líneas) y `BottomBarMiuix.kt` (174 líneas).

---

## 1. Arquitectura Visual de la Barra Flotante

```mermaid
flowchart TB
    A["1. Backdrop de Página (contenido desplazable)"] --> B["2. Cápsula Base\n(vibrancy + blur 4dp + lens 24dp + EdgeStroke + dropShadow)"]
    B --> C["3. Fila Visible de Tabs\n(color neutro onSurface)"]
    A --> D["4. Capa Oculta de Tabs (alpha=0, layerBackdrop=tabsBackdrop)\n(iconos y texto en accentColor + escala al pulsar)"]
    A --> E["5. CombinedBackdrop(pageBackdrop, tabsBackdrop)"]
    D --> E
    E --> F["6. Lente Indicadora Móvil\n(lens dinámico por pressProgress + innerShadow + EdgeStroke + squash/stretch)"]
```

---

## 2. Comportamientos Clave Observados

1. **Cápsula base translúcida:** `CircleShape` (altura `64.dp`), sombra externa (`dropShadow` `10.dp`), borde especular rotado según inclinación del dispositivo (`EdgeStroke` + `rememberDeviceTilt`), brillo táctil radial (`InteractiveHighlight`) y expansión sutil al presionar.
2. **Doble capa para el contenido activo:** En lugar de cambiar simplemente el color de texto por pestaña, renderiza una copia oculta (`alpha(0f)`) de las pestañas en `accentColor` dentro de `tabsBackdrop`. Así, cuando la lente indicadora pasa por encima de dos pestañas a mitad de camino, refracta y muestra la mitad correspondiente de cada icono en color acento.
3. **Deformación física de la lente:**
   - En reposo (`pressProgress = 0`): la lente tiene tinte sutil (`alpha 0.1f`) sin refracción de lente (`refractionAmount * 0 = 0`), evitando gasto innecesario en reposo.
   - Al arrastrar o cambiar de pestaña (`pressProgress -> 1`): activa refracción + aberración cromática (`0.5f`), `innerShadow` (`radius = 8.dp * progress`), `EdgeStroke`, escala aumentada (`78/56`) y deformación `scaleX`/`scaleY` proporcional a la velocidad horizontal (`velocity`).
   - **Rubber-band:** El desplazamiento del dedo aplica una traslación amortiguada (`panelOffset`, máx `4.dp` con curva `EaseOut`) a toda la cápsula.
4. **Integración en `BottomBarMiuix.kt`:** Alterna entre `GlassNavigationBar` (Miuix) y `FloatingBottomBar` según `enableFloatingBottomBar`, desactivando blur/lente si `!isRuntimeShaderSupported()` (API < 33).
