# 10 — Changed Files

## 1. Clase nueva
- `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassSurfaceEffect.java`
  - Motor óptico reutilizable basado en `LiquidGlassShaders`, vibrancy (`1.5f`) y `LiquidGlassRimHighlight`, con presets `HEADER_BAR`, `INPUT_BAR`, `PANEL_SHEET`, `POPUP_MENU`.

## 2. Archivos modificados
1. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawableRenderNode.java`
   - Integración de `LiquidGlassSurfaceEffect` (exclusivo en API 33+ con `FLAG_LIQUID_GLASS`), selección de preset por geometría y renderizado de `drawRim(...)`.
2. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/color/impl/BlurredBackgroundProviderImpl.java`
   - Calibración de transparencia Liquid Glass (`resolveGlassAlpha`) para encabezados, barra de escritura, paneles de stickers y menús emergentes.
3. `TMessagesProj/src/main/java/org/telegram/ui/Components/ItemOptions.java`
   - Activado `menuFactory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS))` en `show()`.
4. `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java`
   - `actionBarBackground` actualizado para usar `BlurredBackgroundDrawableViewFactory(iBlur3SourceGlass)` con Liquid Glass cuando está disponible.
5. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassBar.java`
   - Añadidos `OnTabLongClickListener`, `getTabAnchorView(int)` y manejo de pulsación larga sin interferir con tap ni arrastre.
6. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java`
   - Restaurado `openAccountSelector` desde la pestaña Perfil tanto en `liquidGlassBar` como en `tabs[INDEX_PROFILE]` (fallback).
