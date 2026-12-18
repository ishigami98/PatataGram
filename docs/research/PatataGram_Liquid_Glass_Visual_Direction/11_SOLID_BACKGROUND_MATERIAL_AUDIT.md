# 11 — Auditoría de Material Cristalino Sin Wallpaper (Fondo Sólido)

## 1. Causa Raíz Detectada (Problema B)

En `PatataLiquidGlassDrawable.draw(...)`:
1. Cuando `frostedBlurMode == true` (usado por `PatataSectionGlassHelper`, `AlertDialog`, `BottomSheet` y `RecyclerListView`), se ignoraba `SurfacePreset` y se fijaba:
   - `surfaceColor = isDark ? 0x2E1C1C1E : 0x38FFFFFF`
   - `rimHighlight` fijo en `isDark ? 0.30f : 0.16f`
   - `vibrancy = false`, `chromatic = true (1.25f)` y sin `innerShadow`.
2. Sobre un fondo oscuro uniforme (`#000000`–`#1E1E1E`), desenfocar el fondo sólido y aplicar `#1C1C1E` al 18% resultaba indistinguible del fondo, dejando visible únicamente el contorno blanco de `0.30f` (efecto de rectángulo transparente con borde blanco).
3. Sobre un fondo claro uniforme (`#F0F2F5`), `0x38FFFFFF` (22%) lavaba la superficie sin generar separación ni profundidad.

## 2. Calibración Implementada

En `PatataLiquidGlassEngine` (`getNeutralSurfaceColor(..., hasWallpaper)` y `getAdaptiveRimAlpha(..., hasWallpaper)`) y `PatataLiquidGlassDrawable`:
- **`hasWallpaper == true`**: conserva los valores calibrados existentes.
- **`hasWallpaper == false` + Oscuro (`DEFAULT_DARK_BACKGROUND`)**:
  - Elevación fría translúcida diferenciada por perfil (`CONTENT_FROST` `0x542D313A`, `FROSTED_CHROME` `0x6430353E`, `FLOATING_CONTROL` `0x52343942`, `EMOJI_PANEL` `0x7A2A2E36`).
  - Contorno reducido (`<= 0.12f`) y `innerShadow` sutil para profundidad sin línea blanca dura.
  - Dispersión cromática desactivada sobre fondo uniforme.
- **`hasWallpaper == false` + Claro (`DEFAULT_LIGHT_BACKGROUND`)**:
  - Difusión blanca esmerilada diferenciada por perfil (`CONTENT_FROST` `0xA6FFFFFF`, `FROSTED_CHROME` `0x9EFFFFFF`, `FLOATING_CONTROL` `0x8CFFFFFF`, `EMOJI_PANEL` `0xBDFFFFFF`) con sombra interna suave (`0x1E000000`) y borde discreto (`<= 0.18f`).
- `LiquidGlassBar` (`FOCAL_LENS`) no utiliza `PatataLiquidGlassDrawable` y permanece intacto.
