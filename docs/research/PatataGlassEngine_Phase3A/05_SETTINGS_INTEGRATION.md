# 05 — Integración en Patata Settings

**Archivos:** `PatataSettingsActivity.java`, `values/strings.xml`, `values-es/strings.xml`.

- En `PatataSettingsActivity` (sección **Apariencia**, `SCREEN_APPEARANCE`), el antiguo checkbox `ITEM_LIQUID_GLASS` se reemplaza por un selector de radio (`UItem.asRadio2`) con los tres perfiles:
  1. `ITEM_GLASS_PROFILE_FULL`: `FULL — Liquid Glass` / *"Cristal líquido con refracción y profundidad."*
  2. `ITEM_GLASS_PROFILE_FROST`: `FROST — Cristal esmerilado` / *"Cristal esmerilado con desenfoque."*
  3. `ITEM_GLASS_PROFILE_TINT`: `TINT — Tinte translúcido` / *"Superficie translúcida ligera."*
- En dispositivos API < 31 (`!PatataConfig.isLiquidGlassSupported()`), solo `TINT` aparece como activo; `FULL` y `FROST` requieren API 31+.
- Al seleccionar `FULL` se muestra el aviso de rendimiento existente antes de aplicar; `FROST` y `TINT` se aplican de inmediato mediante `applyGlassProfileSelection(...)`:
  1. Guarda `PatataGlassConfig.setSelectedProfile(profile)`.
  2. Actualiza la lista (`listView.adapter.update(true)`).
  3. Reconstruye vistas activas con `parentLayout.rebuildAllFragmentViews(false, false)` sin destruir `GlassEngine` globalmente.
  4. Muestra `BulletinFactory` con `PatataLiquidGlassRestartNotice`.
