# 16 — Changed Files

## 1. Archivo de código fuente nuevo
- `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/PatataInnerShadowHelper.java`
  - Helper clean-room basado en `RenderNode` + `RenderEffect.createBlurEffect(..., TileMode.DECAL)` + `PorterDuff.Mode.CLEAR` para sombra interna en cápsulas redondeadas.

## 2. Archivos de código fuente y recursos modificados en esta fase
1. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/DownscaleScrollableNoiseSuppressor.java`
   - Corrección de `roundDown` / `roundUp` con `Math.floor` / `Math.ceil` para soportar coordenadas negativas (ej. `-dp(48)` en `DialogsActivity`).
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`
   - Nuevas claves: `KEY_GLASS_REFRACTION_INTENSITY`, `KEY_GLASS_FRESNEL_INTENSITY`, `KEY_GLASS_SPECULAR_INTENSITY`, `KEY_GLASS_INNER_SHADOW_INTENSITY`, `KEY_GLASS_DISPERSION_ENABLED`.
3. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataGlassConfig.java`
   - Getters para refracción, Fresnel, exponente Fresnel (`2.4f`), especular, sombra interna y dispersión cromática.
4. `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl`
   - Shader AGSL ampliado (113 líneas) con clamping UV `[0.5, resolution - 0.5]`, dispersión cromática de 5 muestras, sombra interna, borde Fresnel y especular dual direccional.
5. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java`
   - Sobrecarga `update(...)` de 21 argumentos + delegación de 12 argumentos a `PatataGlassConfig` + `geometryDirty` (`0.25f` px) y `opticalDirty` (`0.001f`).
6. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawableRenderNode.java`
   - Conexión con `PatataGlassConfig.getRefractionIntensity()`.
7. `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabsView.java`
   - Lente interactiva con `LensState`, `SpringAnimation`, `VelocityTracker`, doble backdrop, `LiquidGlassEffect`, `PatataInnerShadowHelper` y rutas `FROST` / `TINT`.
8. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java`
   - Integración de lente interactiva Liquid Glass Extreme (`drawExtremeAgslLens`, `drawFrostedLens`, `ClickHelper`, `SpringAnimation`, `VelocityTracker`, limpieza en `onDetachedFromWindow`).
9. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java`
   - Cableado `tabsView.setGlassBackdropSource(..., contentView)`.
10. `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
    - Controles `ITEM_GLASS_DISPERSION` e `ITEM_GLASS_INTENSITY`.
11. `TMessagesProj/src/main/res/values/strings.xml` y `TMessagesProj/src/main/res/values-es/strings.xml`
    - Cadenas localizadas para dispersión cromática y presets de intensidad.

## 3. Documentación generada
- 19 informes técnicos (`00_EXECUTIVE_SUMMARY.md` a `18_FINAL_REPORT.md`) en `docs/research/PatataGlassEngine_Extreme/`.
