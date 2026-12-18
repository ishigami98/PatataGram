# 02 — Clipping and Layering

## 1. Causas exactas del recorte previo
1. **`tabsViewWrapper`:** al ser un `FrameLayout` con `height = WRAP_CONTENT` y sin `setClipChildren(false)`, recortaba cualquier dibujo que sobresaliera de `tabsView` (`MAIN_TABS_HEIGHT_WITH_MARGINS`).
2. **`MainTabsLayout.checkLayerType()`:** cuando `animatorIsScaled` cambiaba `scaleX`/`scaleY` a `1.019f` durante `longTouchStart()`, `checkLayerType()` activaba `View.LAYER_TYPE_HARDWARE` sobre `MainTabsLayout`, recortando estrictamente cualquier dibujo fuera de `[0, 0, width, height]`.
3. **Orden Z:** dibujar la lente dentro de `MainTabsLayout.dispatchDraw` la mantenía subordinada al rectángulo de `MainTabsLayout`.

## 2. Solución de capas sin recorte
- En `MainTabsActivity.java`:
  - Se activó `tabsViewWrapper.setClipChildren(false)`, `tabsViewWrapper.setClipToPadding(false)` y `tabsView.setClipToPadding(false)`.
  - Se creó `floatingLensOverlay` (`View` de `MATCH_PARENT x MATCH_PARENT` sobre `contentView`, añadido después de `tabsViewWrapper`) para dibujar la lente en una capa superior independiente.
  - Se enlazó `tabsView.setFloatingLensOverlay(floatingLensOverlay)` y se delegó el renderizado en `MainTabsLayout.drawFloatingLens(Canvas)`.
