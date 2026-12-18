# 13 — Implementación de Fase 4

## Archivos Modificados

1. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`
   - Control generacional (`wallpaperGeneration`) en cargas y blur asíncronos.
   - Comprobación `isWallpaperActive()` en `drawWallpaper(...)`.
   - Limpieza segura y reciclado diferido en `resetWallpaper()`.
2. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/PatataLiquidGlassEngine.java`
   - Métodos `getNeutralSurfaceColor(isDark, preset, hasWallpaper)` y `getAdaptiveRimAlpha(isDark, preset, hasWallpaper)`.
3. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/PatataLiquidGlassDrawable.java`
   - Respeta `SurfacePreset` en `frostedBlurMode`, adapta parámetros según `hasWallpaper`, y sustituye el contorno blanco fijo de `0.30f` por `innerShadow` + borde adaptativo.
4. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
   - Listeners automáticos en `attachToSettingsScreen(...)`, reinicio completo en `invalidateDesign()`/`destroy()`, y `propagateGlobalWallpaperIfEligible(...)`.
5. `TMessagesProj/src/main/java/org/telegram/ui/Components/UniversalFragment.java`, `SettingsActivity.java`, `ContactsActivity.java`, `ProfileActivity.java`
   - Invalidación del helper de secciones dentro de `onHomeWallpaperUpdated()`.
6. `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java`
   - Integración compartida de `PatataSectionGlassHelper` en `setSections(int, float, boolean)`.
7. `TMessagesProj/src/main/java/org/telegram/ui/Components/SectionsScrollView.java` y `AutoDeleteMessagesActivity.java`
   - Soporte de secciones esmeriladas en `SectionsScrollView` y fondo transparente en `checkBoxContainer` cuando no es modo Sólido.
8. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java` y `BaseFragment.java`
   - `ActionBar.adaptive_updateColor()` transparente cuando corresponde y propagación automática de fondo global en `BaseFragment.onBecomeFullyVisible()`.
