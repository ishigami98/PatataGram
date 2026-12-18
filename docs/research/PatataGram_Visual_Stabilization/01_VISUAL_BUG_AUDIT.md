# 01 — Auditoría de Bugs Visuales al Eliminar Wallpaper

## 1. Causas Raíz Confirmadas

1. **Condición general `!PatataGlassConfig.isDesignSolid()`:**
   - `PatataSectionGlassHelper.drawSection(...)`, `RecyclerListView.setSections(int, float, boolean)`, `SectionsScrollView.drawSectionBackground(...)` y `AutoDeleteMessagesActivity` usaban `!isDesignSolid()` en lugar de `isDesignLiquidGlass()`.
   - Esto provocaba que el modo **Blur** entrara accidentalmente en la ruta de `PatataLiquidGlassDrawable` mientras `UniversalAdapter` dependía de `isWallpaperActive() || isDesignLiquidGlass()`.
2. **Desincronización de `UniversalAdapter.shouldUsePatataGlassSections()`:**
   - Dependía de `isWallpaperActive() || isDesignLiquidGlass()`. Al eliminar el wallpaper en modo Blur o al transicionar filas recicladas durante `adapter.update(true)`, convivían filas con `Color.TRANSPARENT` y filas con `windowBackgroundWhite`.
3. **Color de respaldo estático en `PatataHomeWallpaperManager.createDrawable(...)`:**
   - Capturaba `fallbackBgColor` una única vez al crear el drawable, quedando desactualizado tras cambios de tema (claro/oscuro).
4. **Decoraciones de secciones sin invalidar en transiciones:**
   - `UniversalFragment.onHomeWallpaperUpdated()` / `onDesignStyleChanged()` y `PatataSectionGlassHelper` llamaban a `invalidate()`, pero no a `listView.invalidateItemDecorations()`, manteniendo geometría de secciones anterior durante animaciones de actualización.
