# 16 — Static Validation

## 1. Alcance
Respetando la restricción del proyecto, **no se ejecutó Gradle ni se instalaron APKs**. La verificación realizada fue estática de solo lectura sobre la rama `yulexgram-dev`.

## 2. Comprobaciones ejecutadas (`git status` y `Select-String`)
- **`git status -u --short --ignore-submodules`:** código de salida `0`. Confirmó las modificaciones esperadas y la creación exclusiva de los nuevos archivos en `patatagram/updater/`, `patatagram/ui/`, `PatataInnerShadowHelper.java` y `docs/research/PatataGram_Adaptive_Experience/`.
- **Verificación cruzada de símbolos (`Select-String`):** código de salida `0`. Confirmó:
  - `liquid_glass_shader.agsl` y `LiquidGlassEffect.java`: presencia de `magnification_intensity`, `magnification_radius`, `curvature`, `edge_distortion`.
  - `PatataConfig.java` y `PatataGlassConfig.java`: getters/setters de magnificación, curvatura, grosor óptico y distorsión de bordes.
  - `MainTabsActivity.java` y `DialogsActivity.java`: `setLongClickable(false)`, `canScrollInternal` con protección de bordes y barra inferior, y `canParentTabsSlide` corregido.
  - `PatataUpdateManager.java`, `PatataUpdateInfo.java`, `PatataSettingsActivity.java`: `SCREEN_UPDATES = 8`, `verifyApkFile`, `installDownloadedApk`, listener registrado y eliminado en `onFragmentCreate`/`onFragmentDestroy`.
  - `PatataAdaptiveLayoutHelper.java`, `AndroidUtilities.java`, `LaunchActivity.java`: `isWideWindowForTabletUi` y `shouldUseTwoColumnSplit` enlazados en `onMeasure`, `onLayout`, `checkLayout` y `onMultiWindowModeChanged`.
