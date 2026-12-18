# 08 — Compatibility

## 1. Matriz de compatibilidad
- **Android 13+ (API 33+) con `LiteMode.FLAG_LIQUID_GLASS` activo:**
  - `LiquidGlassBar.isSupported()` devuelve `true`.
  - Se monta `LiquidGlassBar` con `RenderNode`, `RenderEffect`, `RuntimeShader` (`REFRACTION_DISPERSION_SHADER`, `RIM_HIGHLIGHT_SHADER`) y `BlendMode.PLUS`.
- **Android < 13 (API < 33) o `FLAG_LIQUID_GLASS` desactivado:**
  - `liquidGlassBar` es `null`.
  - Se activa automáticamente el fallback nativo de `MainTabsLayout` + `fadeView`.
- **Resto de PatataGram preservado sin cambios:**
  - Actualizador GitHub (`PatataUpdateManager`, `PatataUpdateInfo`), Samsung DeX (`PatataAdaptiveLayoutHelper`, `AndroidUtilities`, `LaunchActivity`), temas Twilight/Cotton Candy/Material You, traducción, mensajes eliminados, transcripción de voz y `PatataSettingsActivity`.
