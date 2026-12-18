# 10 — Auditoría del Ciclo de Vida y Transición del Wallpaper

## 1. Estados del Fondo Global

El sistema transiciona entre tres estados inequívocos:
- `CUSTOM_WALLPAPER`: `PatataHomeWallpaperManager.isWallpaperActive() == true` (`PatataConfig.isHomeWallpaperEnabled() && file.exists()`).
- `DEFAULT_LIGHT_BACKGROUND`: `!isWallpaperActive() && !Theme.isCurrentThemeDark()`.
- `DEFAULT_DARK_BACKGROUND`: `!isWallpaperActive() && Theme.isCurrentThemeDark()`.

## 2. Causas Raíz Detectadas (Problema C)

1. **Condición de carrera en `PatataHomeWallpaperManager`**:
   - `resetWallpaper()` reciclaba `cachedBitmap` y `blurredBitmap` inmediatamente en el hilo UI antes de que terminaran los frames pendientes o runnables asíncronos (`ensureLoadedAsync` / `ensureBlurGeneratedAsync`) en `Utilities.globalQueue`.
   - Un runnable en vuelo podía finalizar tras `resetWallpaper()` y reescribir `cachedBitmap` o `blurredBitmap`.
   - `drawWallpaper(...)` no comprobaba `isWallpaperActive()` al inicio, pudiendo intentar recargar o dibujar estado obsoleto.
2. **Pools y listeners incompletos**:
   - `PatataSectionGlassHelper.attachToSettingsScreen(...)` no registraba `PatataHomeWallpaperManager.Listener` ni `PatataConfig.DesignStyleListener`, dejando sin invalidación a las pantallas nativas (`ThemeActivity`, `PrivacySettingsActivity`, `DataSettingsActivity`, `SessionsActivity`, etc.).
   - `onHomeWallpaperUpdated()` en `UniversalFragment`, `SettingsActivity`, `ContactsActivity` y `ProfileActivity` no llamaba a `invalidateDesign()`, manteniendo instancias en `drawablePool` con referencias de dibujo anteriores.

## 3. Soluciones Aplicadas

- Añadido contador monotónico `wallpaperGeneration` en `PatataHomeWallpaperManager` para descartar callbacks asíncronos obsoletos.
- `resetWallpaper()` incrementa `wallpaperGeneration`, anula referencias, notifica listeners primero y difiere `.recycle()` mediante `AndroidUtilities.runOnUIThread(...)`.
- `drawWallpaper(...)` retorna tras pintar `fallbackBgColor` si `!isWallpaperActive()`.
- `PatataSectionGlassHelper.attachToSettingsScreen(...)` registra y limpia automáticamente listeners en `OnAttachStateChangeListener`.
- `invalidateDesign()` en `PatataSectionGlassHelper` se invoca también en `onHomeWallpaperUpdated()` de `UniversalFragment`, `SettingsActivity`, `ContactsActivity` y `ProfileActivity`.
