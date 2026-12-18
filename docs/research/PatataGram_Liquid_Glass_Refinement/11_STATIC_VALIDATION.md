# 11 — Static Validation

## Comprobaciones ejecutadas (sin Gradle)
1. **Rama activa:** `git branch --show-current` → `yulexgram-dev`.
2. **Verificación de símbolos (`Select-String`):** código de salida `0`. Confirmados:
   - `gestureOriginTab`, `targetTab`, `longPressActivated`, limpieza en `ACTION_CANCEL` y `ACTION_UP` en `LiquidGlassBar.java`.
   - `scrimBlur3Factory.setLiquidGlassEffectAllowed(...)` y `actionMode.setBackground(...)` en `ChatActivity.java`.
   - `subMenuFactory.setLiquidGlassEffectAllowed(...)` en `ActionBarMenuItem.java`.
   - `PatataHomeWallpaperManager`, `PatataConfig` keys, `ITEM_HOME_WALLPAPER_CHOOSE` / `onActivityResultFragment` en `PatataSettingsActivity.java` y `DialogsActivity.java`.
3. **`git diff --check`:** código de salida `0` en todos los archivos modificados.
4. **Sin compilación ni operaciones Git prohibidas:** no se ejecutó Gradle ni se realizaron commits, push, tags o cambios en `main`.
