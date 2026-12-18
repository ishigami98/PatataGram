# 06 — MainTabsActivity Integration

## 1. Comparación con el PR #1
`MainTabsActivity.java` se integró siguiendo fielmente el diff del PR #1 sobre nuestra rama `yulexgram-dev`:
- **Condición de activación:** `LiquidGlassBar.isSupported() && LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)` (Android 13+ / API 33+ con Liquid Glass habilitado).
- **Ocultación de barra anterior y scrim:** cuando `liquidGlassBar` está activo, `tabsView` queda `INVISIBLE` (`clickable = false`, `enabled = false`) y `fadeView` queda `GONE` (tanto en `createView()` como en `checkUi_fadeView()` y `checkUi_tabsPosition()`).
- **Proveedores:**
  - `SourceProvider`: `() -> viewPager`
  - `BackgroundProvider`: `ColorDrawable` actualizado con `getEstBackgroundColor()`.
- **Sincronización completa:**
  - `getActiveStockTabs()` entrega `[Chats, Contacts, Calls|Settings, Profile]` manteniendo Lottie, badges y avatar sin reparentar los `GlassTabView`.
  - `selectTab(position, animated)` → `liquidGlassBar.syncSelected(position, animated)`.
  - `setGestureSelectedOverride(animatedPosition, allow)` → `liquidGlassBar.setGestureSelectedOverride(animatedPosition, allow)`.
  - `checkUi_callTabVisible` → `liquidGlassBar.setStockTabs(getActiveStockTabs())`.
  - `blur3_updateColors` → `liquidGlassBar.setDark(Theme.isCurrentThemeDark())`.
- **Adaptación propia conservada de `yulexgram-dev`:** se mantuvieron `setOnLongClickListener(null)` / `setLongClickable(false)` en `tabs` y las guardas de borde/barra en `canScrollInternal` para la navegación gestual de `ViewPager`.
