# 11 — Static Validation

## Comprobaciones realizadas (sin Gradle)
1. **Rama activa:** `git branch --show-current` → `yulexgram-dev` (`main` intacta).
2. **Verificación de símbolos (`Select-String`):** código de salida `0` en los 7 archivos nuevos/modificados (`LiquidGlassSurfaceEffect`, `BlurredBackgroundDrawableRenderNode`, `BlurredBackgroundProviderImpl`, `ItemOptions`, `SettingsActivity`, `LiquidGlassBar`, `MainTabsActivity`).
3. **Exclusividad de motor:** confirmado que en `BlurredBackgroundDrawableRenderNode.setLiquidGlassEffectAllowed()` se activa `globalSurfaceEffect` **o** `liquidGlassEffect`, nunca ambos a la vez.
4. **Restauración del selector de cuentas:** confirmado el enlace de `openAccountSelector` en `liquidGlassBar.setOnTabLongClickListener` (solo `INDEX_PROFILE`) y en `tabs[INDEX_PROFILE]`, conservando Chats/Contacts/Calls sin menús de pulsación larga.
5. **`git diff --check`:** código de salida `0`, sin errores de espacios en blanco.
