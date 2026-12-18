# 06 — Captura de Fondo, Hashing y Ciclo de Vida

`VERIFICADO` El rendimiento de `blur3` se apoya en **capturar únicamente las regiones cubiertas por vistas glass** y en **evitar re-grabar `RenderNode` cuando el contenido no ha cambiado**.

---

## 1. Interfaces de Captura y Hashing

1. **`IBlur3Capture` (`IBlur3Capture.java:6-12`):**
   - `void capture(Canvas canvas, RectF position)`
   - `default void captureCalculateHash(IBlur3Hash builder, RectF position) { builder.unsupported(); }`
2. **`IBlur3Hash` / `Blur3HashImpl`:**
   - Permite que el proveedor de contenido añada IDs de vista (`View.getUniqueDrawingId()` en API 29+), floats, booleans o matrices de color.
   - Si cualquier hijo llama a `builder.unsupported()`, `Blur3HashImpl.isUnsupported()` retorna `true` y `DownscaleScrollableNoiseSuppressor` fuerza la re-grabación del `SourcePart`.
3. **`ViewGroupPartRenderer` (`ViewGroupPartRenderer.java:16-97`):**
   - Si el `listView` implementa `IBlur3Capture` (y `!ignoreBlurCap`), delega `capture` y `captureCalculateHash` en coordenadas locales del `listView`.
   - En caso contrario, itera `listView.getChildCount()`, calcula `ViewPositionWatcher.computeRectInParent(...)`, descarta hijos que no intersectan `position`, y llama a `listViewDrawChildMethod.drawChild(...)`. En ese modo fallback, `captureCalculateHash` marca `builder.unsupported()`.

---

## 2. Flujos de Invalidación en Producción

### A. Flujo en `DialogsActivity` (`DialogsActivity.java:14203-14251`)
- Calcula manualmente dos rectángulos fijos: `iBlur3PositionActionBar` (incluyendo search, stories, filterTabs, topPanel y `scrollYOffset`) y `iBlur3PositionMainTabs` (con `inset` de `0` si `FLAG_LIQUID_GLASS` o `-dp(48)` si no).
- Llama a `scrollableViewNoiseSuppressor.setupRenderNodes(iBlur3Positions, hasBottomBlur ? 2 : 1)` y `invalidateResultRenderNodes(iBlur3Capture, width, height)`.
- Luego actualiza `iBlur3SourceGlassFrosted.updateDisplayListIfNeeded()` e `iBlur3SourceGlass.updateDisplayListIfNeeded()`.
- Durante scroll (`DialogsActivity.java:4609, 13040`), llama a `scrollableViewNoiseSuppressor.onScrolled(dx, dy)`.

### B. Flujo en `ChatActivity` (`ChatActivity.java:48010-48070`)
- Recolecta dinámicamente los bounds de todos los `BlurredBackgroundDrawableRenderNode` visibles desde sus fuentes (`getVisibleBlurredPositions`), los fusiona con `RectFMergeBounding.mergeOverlapping(...)` y los recorta al área de `chatListView`.
- Desacopla la invalidación con `invalidateBlurredSourcesView.invalidate(flags)` (agrupa flags `BLUR_INVALIDATE_FLAG_SCROLL`, `POSITIONS`, `CLIP` dentro del frame).
- Cuando `scrollableViewNoiseSuppressor.invalidateResultRenderNodes(contentView::drawList, ...)` retorna `true`, invalida las display lists de los drawables y todas las vistas adjuntas (`invalidateAllGlassAttachedViews()`).

### C. Flujo en `MainTabsActivity` (`MainTabsActivity.java:126-190, 1196-1206`)
- No captura la lista directamente: `iBlur3SourceTabGlass` es un `BlurredBackgroundSourceRenderNode` con `RenderNodeWithHash` que **compone** los `getGlassSource()` de las pestañas visibles (`TabFragmentDelegate`, como `DialogsActivity`, `ContactsActivity`, `SettingsActivity`, `CallLogActivity`).

### D. Flujo `GlassEngine` (`ChannelAdminLogActivity`, `EmojiView`)
- Usa `ViewOnPostDrawListener` en `rootView` (`GlassEngine.java:74-84, 132-183`).
- Ventaja: no requiere que cada vista llame manualmente a invalidar posiciones; detecta cambios de layout/posición, visibilidad, scroll y color de tema automáticamente post-draw.
