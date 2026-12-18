# 05 — Hoja de Ruta Técnica (Technical Roadmap)

**Principio rector:** Reutilizar el motor existente (`LiquidGlassLayer`, `LiquidGlassShaders`, `PatataLiquidGlassEngine`, `PatataLiquidGlassDrawable`, `LiquidGlassSurfaceEffect`, `PatataSectionGlassHelper`) sin reescribir shaders ni romper `LiquidGlassBar`.

---

## Fase 1 — Activación real de perfiles por `SurfacePreset` en `PatataLiquidGlassEngine`
- **Objetivo:** Hacer que `LiquidGlassSurfaceEffect.update(...)` y `PatataLiquidGlassEngine.SurfaceRenderer` lean realmente el `SurfacePreset` en lugar de aplicar los valores globales de `LiquidGlassBar` a toda la app.
- **Cambios conceptuales:**
  - Definir 4 configuraciones ópticas (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`) mapeadas desde `SurfacePreset`.
  - Ajustar `blurDp`, `lensHeightDp`, `lensAmountDp`, `chromaticAmount`, `rimAlpha` y `tintAlpha` según cada categoría y el estado `isDark`.
- **Riesgos:** Bajo. `LiquidGlassBar` no depende de `SurfaceRenderer`, por lo que permanece intacta.
- **Criterio de aceptación:** Cada superficie usa su perfil óptico diferenciado; ninguna cabecera ni tarjeta de ajustes muestra lente de `32dp` ni `rim = 1.0`.

## Fase 2 — Adaptación contextual (Wallpaper activo vs. Fondo uniforme)
- **Objetivo:** Evitar rectángulos vacíos con bordes blancos cuando el usuario usa el tema claro u oscuro predeterminado sin fotografía.
- **Cambios conceptuales:**
  - Consultar `PatataHomeWallpaperManager.getInstance().isWallpaperActive()` (y si el fondo del chat tiene wallpaper personalizado) al resolver el tinte y el *rim* en tarjetas (`PatataSectionGlassHelper`), búsqueda y cabeceras.
  - En tema claro uniforme, reemplazar el *rim* blanco intenso por sombra suave y borde sutil oscuro (`0x16000000`).
- **Riesgos:** Medio-bajo (coordinar `invalidateDesign()` al cambiar de tema o wallpaper).
- **Criterio de aceptación:** En tema claro y oscuro sin wallpaper, no aparecen marcos blancos artificiales ni cajas transparentes vacías.

## Fase 3 — Calibración de superficies de chat (`ChatActivity` y `EmojiView`)
- **Objetivo:** Aplicar `FLOATING_CONTROL` al composer (`ChatActivityEnterView`) y `FROSTED_CHROME` / `HEAVY_FROST` a `topPanelLayout` (mensaje fijado) y `EmojiView`.
- **Cambios conceptuales:**
  - Mantener intacto el renderizado de menús contextuales de mensajes.
  - Aumentar el blur y tinte de `EmojiView` (`24dp`, `45-55%`) para proteger la nitidez de stickers y GIFs.
- **Riesgos:** Bajo. `BlurredBackgroundDrawableRenderNode` ya pasa `SurfacePreset`.
- **Criterio de aceptación:** Texto del mensaje fijado legible sobre cualquier chat; composer con cristal limpio; panel de emojis sin ruido cromático.

## Fase 4 — Pulido de rendimiento, accesibilidad y modo Blur (futuro)
- **Objetivo:** Verificar 120 Hz estables en dispositivos Snapdragon 865 / Adreno 650 (S20 FE) y Exynos/Snapdragon recientes, respetar preferencias de reducción de transparencia/movimiento y abordar en una fase posterior el modo Blur independiente.
- **Criterio de aceptación:** Sin regresiones de FPS en scroll, cero capturas reentrantes de `RenderNode`, contraste WCAG AA en textos sobre todas las superficies.
