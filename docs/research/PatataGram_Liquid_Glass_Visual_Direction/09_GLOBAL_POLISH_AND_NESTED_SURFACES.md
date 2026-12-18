# 09 — Global Polish, Shared Insets & Nested Surfaces (Phase 3)

## 1. Resumen Ejecutivo

La Fase 3 resuelve de raíz las inconsistencias visuales y de posicionamiento detectadas tras la Fase 2, mediante correcciones compartidas en la arquitectura de vistas, adaptadores, insets y ventanas flotantes:

1. **Línea horizontal en Bio de `ProfileActivity`**: eliminada mediante la supresión de `bottomShadow` (`R.drawable.gradient_bottom` teñido con `Theme.key_windowBackgroundWhite`) y del fondo sólido de `showMoreTextBackgroundView` en `AboutLinkCell` cuando está activo Liquid Glass o el fondo global.
2. **Insets y posicionamiento bajo `ActionBar` (causa común)**: corregida la pérdida de `paddingTop` provocada por `BaseFragment.onInsetsInternal(...)` al invocar `onInsets(left, top, right, bottom)` en sublcases (`ThemeActivity`, `PrivacySettingsActivity`, `UserInfoActivity` y pantallas conectadas a `PatataSectionGlassHelper.attachToSettingsScreen`), junto con la restauración automática del scroll inicial (`scrollToPositionWithOffset(0, 0)`) cuando `paddingTop` cambia en el primer layout.
3. **Ajustes de PatataGram, `Account` y subsecciones (`UniversalAdapter` + pantallas anidadas)**: `UniversalAdapter` deja de pintar rellenos opacos `windowBackgroundWhite` sobre filas y secciones cuando `listView.hasSections()` y `!dialog`, permitiendo que las tarjetas `CONTENT_FROST` de `PatataSectionGlassHelper` se muestren en `PatataSettingsActivity`, `UserInfoActivity` y todas las pantallas basadas en `UniversalFragment`, además de extender `attachToSettingsScreen` a `PrivacyControlActivity` y `PrivacyUsersActivity`.
4. **Ventanas flotantes globales (`AlertDialog` y `BottomSheet`)**: integración centralizada de `PatataLiquidGlassDrawable` (`SurfacePreset.DIALOG` y `SurfacePreset.BOTTOM_SHEET` en modo `frostedBlurMode = true`) con resolución segura cross-window de `fragmentView` (`PatataSectionGlassHelper.resolveSafeCrossWindowBackdropSource`), sin riesgo de reentrancia en `RenderNode.beginRecording()`.

---

## 2. Línea en Bio (`AboutLinkCell`)

- **Archivo**: `TMessagesProj/src/main/java/org/telegram/ui/Cells/AboutLinkCell.java`
- **Causa raíz**: `AboutLinkCell` dibujaba `bottomShadow` (`12dp` en `Gravity.BOTTOM`) teñido con `Theme.key_windowBackgroundWhite` y un fondo `MULTIPLY` en `showMoreTextBackgroundView`, generando una banda horizontal opaca sobre la tarjeta translúcida de `ProfileActivity`.
- **Solución**: cuando `PatataHomeWallpaperManager.getInstance().isWallpaperActive() || PatataGlassConfig.isDesignLiquidGlass()`, se omite el dibujado de `bottomShadow` y se limpia el fondo opaco de `showMoreTextBackgroundView`.

---

## 3. Causa Común de Insets y Desplazamiento

- **Archivos**:
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/Components/UniversalFragment.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/ThemeActivity.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/PrivacySettingsActivity.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/UserInfoActivity.java`
- **Causa raíz**: `ActionBarLayout` invoca `BaseFragment.onInsetsInternal(...)` en fragmentos edge-to-edge, y las implementaciones nativas de `onInsets(left, top, right, bottom)` ejecutaban `listView.setPadding(0, 0, 0, bottom)`, borrando el `paddingTop` reservado para la `ActionBar` superpuesta. Adicionalmente, `UniversalFragment` aplicaba `paddingTop` después del primer layout sin reajustar la posición 0 del `LinearLayoutManager`.
- **Solución arquitectónica**:
  - `PatataSectionGlassHelper.applyOverlayActionBarPadding(...)` calcula el `topPad` real (`actionBar.getMeasuredHeight()` o `statusBarTop + currentActionBarHeight` + `12dp`), actualiza el padding preservando la barra inferior y, si `computeVerticalScrollOffset() <= 0`, ejecuta `scrollToPositionWithOffset(0, 0)`.
  - `BaseFragment.onInsetsInternal(...)` llama a `PatataSectionGlassHelper.reapplyOverlayActionBarPaddingIfNeeded(...)` tras `onInsets(...)`, protegiendo automáticamente todas las pantallas que usan `attachToSettingsScreen` (`DataSettingsActivity`, `FiltersSetupActivity`, `LanguageSelectActivity`, `LiteModeSettingsActivity`, `NotificationsSettingsActivity`, `SessionsActivity`, `PrivacyControlActivity`, `PrivacyUsersActivity`).
  - `ThemeActivity.onInsets`, `PrivacySettingsActivity.onInsets` y `UserInfoActivity.onInsets` delegan directamente en `applyOverlayActionBarPadding(...)`.

---

## 4. Superficies `UniversalAdapter` y Subsecciones Anidadas

- **Archivos**:
  - `TMessagesProj/src/main/java/org/telegram/ui/Components/UniversalAdapter.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/PrivacyControlActivity.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/PrivacyUsersActivity.java`
- **Causa raíz**: `UniversalAdapter.onCreateViewHolder`, `updateColors` y `drawWhiteSections` pintaban fondos sólidos `Theme.key_windowBackgroundWhite` sobre cada fila y sección, ocultando las tarjetas `CONTENT_FROST` de `PatataSettingsActivity` (`UniversalFragment`), `UserInfoActivity` (`Account`: `Your Name`, `Your Info`, `Personal Channel`, `Chat Automation`, `Add Account`, `Log Out`) y cualquier subpantalla `UniversalFragment`.
- **Solución**: `shouldUsePatataGlassSections()` comprueba `!dialog && listView != null && listView.hasSections()` junto con `isWallpaperActive() || isDesignLiquidGlass()` para usar `Color.TRANSPARENT` en las filas y omitir `drawWhiteSections`. Además, `PrivacyControlActivity` y `PrivacyUsersActivity` se conectan a `PatataSectionGlassHelper.attachToSettingsScreen(...)`.

---

## 5. Ventanas Flotantes Globales (`AlertDialog` y `BottomSheet`)

- **Archivos**:
  - `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassBackdrop.java`
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java`
- **Solución**:
  - `AlertDialog` utiliza `PatataLiquidGlassDrawable` con `SurfacePreset.DIALOG`, `frostedBlurMode = true` y esquinas `16dp` cuando no es spinner, conservando el recorte `notDrawBackgroundOnTopView` y el fallback a `shadowDrawable`.
  - `BottomSheet` aplica `PatataLiquidGlassDrawable` con `SurfacePreset.BOTTOM_SHEET`, `frostedBlurMode = true` y esquinas superiores `16dp` envuelto en `InsetDrawable` para preservar exactamente los paddings originales de `containerView`.
  - `PatataSectionGlassHelper.resolveSafeCrossWindowBackdropSource(hostView)` obtiene el `fragmentView` activo de `LaunchActivity` verificando `isAttachedToWindow()`, dimensiones válidas y `!isDescendantOf(...)` en ambas direcciones, limpiando la referencia en `onDetachedFromWindow()`.

---

## 6. Protecciones y Regresión

- `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java` y `LiquidGlassTabWrapper.java` no fueron modificados.
- Ningún componente introduce `setSourceView(contentView)` autoreferencial.
- El modo Blur global y el modo Sólido conservan sus rutas de fallback intactas.
