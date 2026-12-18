# 11 — Known Limitations

1. **Compilación y prueba física pendientes en `yulexgram-dev`:**
   - Aunque el PR #1 fue probado por el tester sobre su rama, la compilación conjunta sobre `yulexgram-dev` (`./gradlew assembleAfatDebug` / `./gradlew assembleAfatRelease`) y la prueba en dispositivo deben ejecutarse manualmente por el usuario.
2. **Interruptores de `PatataSettingsActivity`:**
   - Las preferencias previas de `PatataGlassConfig` siguen existiendo para otras superficies `blur3`, mientras que `LiquidGlassBar` utiliza directamente las constantes del PR #1 y `LiteMode.FLAG_LIQUID_GLASS` tal como se solicitó.
3. **`getLocationInWindow` en ventanas libres / DeX:**
   - `LiquidGlassBar.recordSource` alinea `viewPager` con `getLocationInWindow`; deberá validarse visualmente en Samsung DeX si `barLoc` y `srcLoc` mantienen alineación exacta al redimensionar.
