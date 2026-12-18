# 05 — Backdrop Composition

## 1. Composición de dos capas en `lensFillNode`
En `MainTabsLayout.drawExtremeAgslLens`:
1. **Capa 1 (Backdrop real subyacente):**
   - Las coordenadas `(l, t, l + w, t + h)` ya están en el espacio de `contentView` (`glassBackdropRoot`).
   - Se dibuja `glassBackdropSource.draw(fc, l, t, l + w, t + h)` traducido por `(-l, -t)`. Como la lente sobresale `dp(18)` por encima de la barra, `lensFillNode` captura también el contenido de chats/contactos/ajustes situado justo encima de la barra para magnificarlo ópticamente.
2. **Capa 2 (Fondo de la barra y pestañas):**
   - Se traduce `(barOffsetX - l, barOffsetY - t)`, se dibuja `getBackground()` (si existe) y se invoca `super.dispatchDraw(fc)` con `isRenderingTabsForLens = true` (lo que evita invocar recursivamente la lente o invalidar `floatingLensOverlay` durante la grabación).

## 2. Prevención de recursión y compatibilidad de perfiles
- `iBlur3SourceTabGlass` solo renderiza `TabFragmentDelegate` (nunca `tabsViewWrapper` ni `floatingLensOverlay`).
- En `FROST`, `drawFrostedLens` recorta `lensClipPath`, compone `glassBackdropSource` y aplica `PatataInnerShadowHelper` + borde especular sin AGSL.
- En `TINT`, `drawFloatingLens` dibuja `selectorPaint` durante la interacción sin captura ni shader.
