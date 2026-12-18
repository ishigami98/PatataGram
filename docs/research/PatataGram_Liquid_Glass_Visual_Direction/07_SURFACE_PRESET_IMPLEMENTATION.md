# 07 — Fase 1: Implementación de Perfiles Ópticos por SurfacePreset

**Rama:** `yulexgram-dev`  
**Base:** Telegram Android 13.0.2  
**Fecha:** 2026-12-17

---

## 1. Arquitectura anterior y problemas detectados

1. **`LiquidGlassSurfaceEffect` ignoraba `SurfacePreset`:** Aunque existían 16 valores en `SurfacePreset`, `LiquidGlassSurfaceEffect.update(...)` y `drawRim(...)` descartaban el parámetro y delegaban siempre en la misma configuración global de `PatataLiquidGlassEngine.SurfaceRenderer`.
2. **`PatataLiquidGlassEngine` usaba constantes únicas:** Todas las superficies heredaban `BLUR_DP = 0f`, `LENS_HEIGHT_DP = 32dp`, `LENS_AMOUNT_DP = 26dp`, `CHROMATIC_AMOUNT = 0.55f`, `TINT_ALPHA = 0.025f` y `RIM_ALPHA = 1.0f`.
3. **`BlurredBackgroundDrawableRenderNode` sobrescribía el tinte:** Llamaba a `PatataLiquidGlassEngine.getNeutralSurfaceColor(isDark)` sin `activePreset`.
4. **`PatataLiquidGlassDrawable` y `PatataSectionGlassHelper`:** No aceptaban `SurfacePreset`; `PatataSectionGlassHelper` recibía `@Nullable Object unusedPreset` y lo descartaba.

---

## 2. Arquitectura implementada

Se introdujo en `PatataLiquidGlassEngine` la resolución centralizada de **4 perfiles ópticos** (`OpticalProfile`) respaldados por especificaciones inmutables (`ProfileSpec`):

- **`PatataLiquidGlassEngine.OpticalProfile`:** `FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`.
- **`PatataLiquidGlassEngine.ProfileSpec`:** Estructura inmutable con `blurDp`, `lensHeightDp`, `lensAmountDp`, `depth`, `chromaticAmount`, `vibrancy`, `rimAlphaDark`, `rimAlphaLight`, `tintAlphaDark`, `tintAlphaLight` e `innerShadowAlpha`.
- **Resolución sin estado compartido:** `SurfaceRenderer` y `PatataLiquidGlassDrawable` resuelven el `ProfileSpec` de forma independiente por instancia. `SurfaceRenderer` rastrea `lastPreset` para invalidar el `RenderEffect` si cambia el preset en tiempo de ejecución.

### Tabla final de parámetros por perfil

| Perfil | Presets mapeados | Blur | Lente (`H / A`) | Depth | Chromatic | Rim (Oscuro / Claro) | Tint (Oscuro / Claro) | Inner Shadow |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **`FOCAL_LENS`** | `NAVIGATION` | `0 dp` | `32 / 26 dp` | `0.25` | `0.55` | `1.00 / 1.00` | `0.10 / 0.10` | `1.00` |
| **`FLOATING_CONTROL`** | `INPUT`, `INPUT_BAR`, `TOOLBAR` | `9 dp` | `12 / 10 dp` | `0.18` | `0.20` | `0.30 / 0.18` | `0.14 / 0.14` | `0.55` |
| **`FROSTED_CHROME`** (Menús/Popups) | `CONTEXT_MENU`, `POPUP`, `POPUP_MENU`, `DIALOG` | `19 dp` | `0 / 0 dp` | `0.00` | `0.00` | `0.20 / 0.14` | `0.20 / 0.22` | `0.30` |
| **`FROSTED_CHROME`** (Headers) | `HEADER`, `HEADER_BAR`, `ACTION_MODE` | `19 dp` | `0 / 0 dp` | `0.00` | `0.00` | `0.00 / 0.00` | `0.22 / 0.24` | `0.00` |
| **`CONTENT_FROST`** | `SETTINGS_PANEL`, `PROFILE_PANEL`, `PANEL_SHEET`, `BOTTOM_SHEET`, `EMOJI_PANEL` | `22 dp` | `0 / 0 dp` | `0.00` | `0.00` | `0.12 / 0.10` | `0.22 / 0.25` | `0.20` |

> Se conserva íntegro el modo `frostedBlurMode` (`blur 20dp`, `vibrancy 1.25x`, tinte `0x2E1C1C1E` / `0x38FFFFFF`, rim `0.30` oscuro / `0.16` claro) en `PatataLiquidGlassDrawable`.

---

## 3. Mapeo de consumidores actualizados

| Consumidor | Preset asignado | Perfil resultante |
| :--- | :--- | :--- |
| `LiquidGlassBar` | *(Intacto, implementación propia)* | `FOCAL_LENS` |
| `DialogsActivity.filterTabsView` (`tabsGlass`) | `SurfacePreset.TOOLBAR` | `FLOATING_CONTROL` |
| `ContactsActivity.searchField` (`searchGlassBg`) | `SurfacePreset.INPUT_BAR` | `FLOATING_CONTROL` |
| `ProfileActivity.TopView` (`patataTopGlassDrawable`) | `SurfacePreset.HEADER_BAR` | `FROSTED_CHROME` (Header) |
| `ActionBarMenuItem` / `ItemOptions` | `SurfacePreset.POPUP_MENU` (+ `frostedBlurMode`) | `FROSTED_CHROME` |
| `NewContactBottomSheet` | `SurfacePreset.BOTTOM_SHEET` (+ `frostedBlurMode`) | `CONTENT_FROST` |
| `ContactsActivity` / `ProfileActivity` (`sectionGlassHelper`) | `SurfacePreset.PROFILE_PANEL` | `CONTENT_FROST` |
| `SettingsActivity` / `UniversalFragment` / `ThemeActivity` / `PrivacySettingsActivity` | `SurfacePreset.SETTINGS_PANEL` | `CONTENT_FROST` |
| `BlurredBackgroundDrawableRenderNode` | `resolvePreset()` (`PANEL_SHEET`, `INPUT_BAR`, `HEADER_BAR`) | Según preset resuelto |

---

## 4. Cambios realizados por archivo

- [PatataLiquidGlassEngine.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/PatataLiquidGlassEngine.java): `OpticalProfile`, `ProfileSpec`, `resolveProfile(...)`, `getSpec(...)`, `getNeutralSurfaceColor(isDark, preset)`, y `SurfaceRenderer` con soporte de `preset` y `isDark`.
- [LiquidGlassSurfaceEffect.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassSurfaceEffect.java): Reenvío real de `preset` en `update(...)`, `drawRim(...)` y `drawInnerShadow(...)`.
- [BlurredBackgroundDrawableRenderNode.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawableRenderNode.java): Uso de `activePreset` en `getNeutralSurfaceColor(...)` y `drawInnerShadow(...)`.
- [PatataLiquidGlassDrawable.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/PatataLiquidGlassDrawable.java): Soporte de `setSurfacePreset(...)` resolviendo `ProfileSpec` y preservando `frostedBlurMode`.
- [PatataSectionGlassHelper.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java): Almacenamiento y aplicación de `SurfacePreset` en `drawSection(...)`.
- Consumidores: `DialogsActivity.java`, `ContactsActivity.java`, `ProfileActivity.java`, `ThemeActivity.java`, `PrivacySettingsActivity.java`, `ActionBarMenuItem.java`, `ItemOptions.java`, `NewContactBottomSheet.java`.

---

## 5. Protecciones aplicadas a `LiquidGlassBar`

No se modificó ninguno de los siguientes archivos ni sus constantes:
`LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java`, `LiquidGlassTabWrapper.java`.
`LiquidGlassBar` no consume `PatataLiquidGlassEngine` ni `LiquidGlassSurfaceEffect`, por lo que su física a 240 Hz, lupa y óptica permanecen 100% intactas.

---

## 6. Riesgos pendientes y trabajo para Fases 2 y 3

- **Fase 2 (Adaptación contextual):** Detección de wallpaper activo vs. fondo uniforme claro/oscuro para ajustar tinte y bordes en tarjetas sin wallpaper.
- **Fase 3 (Superficies de chat):** Calibración específica de `ChatActivityEnterView` (composer), `topPanelLayout` (mensaje fijado) y nivel *Heavy Frost* para `EmojiView`.
