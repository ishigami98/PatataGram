# 02 — Liquid Glass Architecture (`LiquidGlassSurfaceEffect`)

## 1. Reutilización del motor del PR #1
`TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassSurfaceEffect.java` reutiliza sin duplicar código:
- `LiquidGlassShaders.REFRACTION_DISPERSION_SHADER` (compilado una sola vez por instancia y cacheado por dimensiones/radios/preset).
- Filtro de saturación vibrancy (`1.5f`).
- `LiquidGlassRimHighlight` (`BlendMode.PLUS`, 1dp a 45°).

## 2. Presets por tipo de superficie
- `HEADER_BAR`: `lensHeightDp = 16`, `lensAmountDp = 14`, `depth = 0.20`, `chromatic = 0.35`, `blurDp = 0`, `rimAlpha = 0.70`.
- `INPUT_BAR`: `lensHeightDp = 14`, `lensAmountDp = 14`, `depth = 0.22`, `chromatic = 0.40`, `blurDp = 0`, `rimAlpha = 0.85`.
- `PANEL_SHEET`: `lensHeightDp = 20`, `lensAmountDp = 18`, `depth = 0.22`, `chromatic = 0.45`, `blurDp = 6`, `rimAlpha = 0.75`.
- `POPUP_MENU`: `lensHeightDp = 14`, `lensAmountDp = 14`, `depth = 0.22`, `chromatic = 0.45`, `blurDp = 4`, `rimAlpha = 0.85`.

## 3. Exclusividad de motor por superficie
En `BlurredBackgroundDrawableRenderNode.setLiquidGlassEffectAllowed()`, cuando `LiquidGlassBar.isSupported() && LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)` es `true`, se instancia únicamente `globalSurfaceEffect` (`liquidGlassEffect = null`), garantizando que nunca haya dos motores Liquid Glass ejecutándose sobre la misma superficie.
