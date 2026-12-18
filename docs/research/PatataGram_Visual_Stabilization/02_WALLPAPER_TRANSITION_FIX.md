# 02 — Corrección de Transición Dinámica del Wallpaper

## 1. Cambios Implementados

1. **`PatataHomeWallpaperManager.createDrawable(..., Theme.ResourcesProvider)`**:
   - Resuelve dinámicamente `Theme.key_windowBackgroundGray` en `draw()` para reflejar inmediatamente cambios de tema y eliminación del wallpaper sin reconstruir vistas.
2. **`PatataSectionGlassHelper`**:
   - `drawSection(...)` comprueba `!PatataGlassConfig.isDesignLiquidGlass()` para aislar estrictamente Liquid Glass del modo Blur y del modo Sólido.
   - `attachToSettingsScreen(...)` y `propagateGlobalWallpaperIfEligible(...)` ejecutan `invalidateItemDecorations()` e `invalidate()` sobre los `RecyclerListView` hijos al cambiar el wallpaper o el estilo.
3. **`UniversalAdapter` y `UniversalFragment`**:
   - `shouldUsePatataGlassSections()` depende de `PatataGlassConfig.isDesignLiquidGlass()` (no de `isWallpaperActive()`), evitando que las filas alternen entre transparente y opaco al quitar o poner el wallpaper en Liquid Glass.
   - `UniversalFragment.onHomeWallpaperUpdated()` y `onDesignStyleChanged()` llaman a `listView.invalidateItemDecorations()`.
4. **`RecyclerListView`, `SectionsScrollView` y `AutoDeleteMessagesActivity`**:
   - Sustituido `!isDesignSolid()` por `isDesignLiquidGlass()` para preservar la separación entre Liquid Glass, Blur y Sólido.
