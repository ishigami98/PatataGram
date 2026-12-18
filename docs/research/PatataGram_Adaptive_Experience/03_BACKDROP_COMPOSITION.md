# 03 — Backdrop Composition

## 1. Captura real en `blur3`
En `MainTabsActivity.java`, `iBlur3SourceTabGlass` (`BlurredBackgroundSourceRenderNode`) renderiza en un `RenderNode` dedicado únicamente los fragmentos `TabFragmentDelegate` visibles detrás de la barra (`DialogsActivity`, `ContactsActivity`, `CallLogActivity`, `SettingsActivity`, `ProfileActivity`), transformados según `ViewPositionWatcher.computeRectInParent(fragment.fragmentView, contentView, fragmentPosition)`.

## 2. Composición de doble capa en la lente
En `MainTabsLayout.drawExtremeAgslLens(...)` (y `GlassTabsView`):
1. `ViewPositionWatcher.computeCoordinatesInParent(this, glassBackdropRoot, tmpBackdropOffset)` convierte la posición `(l, t)` de la lente a coordenadas del contenedor raíz `contentView`.
2. `lensFillNode` registra:
   - Primero el backdrop real subyacente: `glassBackdropSource.draw(fc, sL, sT, sL + w, sT + h)`.
   - Encima, la capa de pestañas (`super.dispatchDraw(fc)` traducida `(-l, -t)`).
3. `lensLiquidGlassEffect` transforma ópticamente el conjunto dentro de `lensContainerNode` recortado por `lensOutline.setRoundRect(0, 0, w, h, radius)`.

## 3. Prevención de recursión
`iBlur3SourceTabGlass` solo consulta `fragmentsArr` (los fragmentos del `ViewPager`), nunca `tabsViewWrapper` ni `tabsView`, eliminando cualquier posibilidad de auto-captura recursiva.
