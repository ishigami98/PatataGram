# 10 — Changed Files

## 1. Archivos nuevos (portados sin modificaciones del PR #1, commit `8c81a7a9a6670d6e2623951ba5425ef0b7759845`)
1. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassBar.java`
2. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassLayer.java`
3. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassRimHighlight.java`
4. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassShaders.java`
5. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassSpring.java`
6. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassTabWrapper.java`

## 2. Archivos modificados
1. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java`
   - Integración de `LiquidGlassBar` siguiendo el diff del PR #1, conservando las guardas de navegación gestual y la desactivación de menús long-click de `yulexgram-dev`.
2. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java`
   - Retirada de la lente flotante experimental conflictiva (`floatingLensOverlay`, `drawFloatingLens`, `drawExtremeAgslLens`, `lensFillNode`, `magnifierBackdropView`, `LensState`, `GlassDiagnosticMode`), quedando como fallback limpio.
