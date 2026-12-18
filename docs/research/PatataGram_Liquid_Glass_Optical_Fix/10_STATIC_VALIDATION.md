# 10 — Static Validation

## Comprobaciones ejecutadas (sin Gradle)
1. **Verificación de símbolos (`Select-String`):** código de salida `0`. Confirmó:
   - `domeProfile`, `magDelta`, `refract_length` acotado en `liquid_glass_shader.agsl`.
   - `magnifierBackdropView`, `setMagnifierBackdropView`, `isCapturingBackdrop` (en `try/finally`), `drawCrispTabsOverlay`, `GlassDiagnosticMode` y limpieza `magnifierBackdropView = null` en `MainTabsLayout.java`.
   - `tabsView.setMagnifierBackdropView(viewPager, contentView)` en `MainTabsActivity.java`.
2. **`git diff --check`:** código de salida `0` en los tres archivos modificados (`liquid_glass_shader.agsl`, `MainTabsLayout.java`, `MainTabsActivity.java`), sin errores de formato.
3. **Sin regresiones colaterales:** no se modificaron archivos del actualizador (`PatataUpdateManager`, `PatataUpdateInfo`), Samsung DeX (`PatataAdaptiveLayoutHelper`, `AndroidUtilities`, `LaunchActivity`), ni la lógica de gestos de navegación.
