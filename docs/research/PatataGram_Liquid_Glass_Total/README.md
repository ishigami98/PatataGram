# PatataGram — Liquid Glass Total

## 1. Objetivo y Estándar Visual (PR #1)

Unificar las superficies compatibles de PatataGram bajo el estándar óptico del **PR #1** (`feat/liquid-glass-floating-bar`):

- Refracción óptica mediante `RenderEffect.createRuntimeShaderEffect` con `LiquidGlassShaders.REFRACTION_DISPERSION_SHADER` (`blurDp = 0` en barras/cabeceras/inputs y `1.5f–2.0f` dp ligero únicamente en menús/diálogos densos para legibilidad).
- Realce de saturación (`vibrancy = 1.5f`) y borde especular (`LiquidGlassRimHighlight`).
- Integración unificada sobre `blur3` (`BlurredBackgroundDrawableRenderNode`, `BlurredBackgroundDrawableViewFactory`, `BlurredBackgroundProviderImpl`).

## 2. Presets Unificados en `LiquidGlassSurfaceEffect`

Archivo: `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassSurfaceEffect.java`

`LiquidGlassSurfaceEffect.SurfacePreset` define 12 presets principales y 4 alias de compatibilidad:

- `NAVIGATION`, `HEADER`, `TOOLBAR`, `INPUT`, `ACTION_MODE`
- `CONTEXT_MENU`, `POPUP`, `BOTTOM_SHEET`, `DIALOG`
- `EMOJI_PANEL`, `PROFILE_PANEL`, `SETTINGS_PANEL`
- Alias: `HEADER_BAR`, `INPUT_BAR`, `PANEL_SHEET`, `POPUP_MENU`

## 3. Corrección de Menús Popup y Desbordamiento (3 Puntos)

### `ActionBarPopupWindow.ActionBarPopupWindowLayout`
Archivo: `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java`

- Causa raíz detectada: `ActionBarPopupWindowLayout` dibujaba `backgroundDrawable` (`popup_fixed_alert4`) opaco por encima de `View.getBackground()` incluso cuando el fondo asignado era un `BlurredBackgroundDrawable` de `blur3`.
- Corrección: comprobación `usingLiquidDrawable = getBackground() instanceof BlurredBackgroundDrawable` en los dos bloques de dibujo (líneas 375/378 y 470/473) para omitir el 9-patch opaco cuando hay un drawable Liquid Glass activo.

### `ActionBarMenuItem.toggleSubMenu`
Archivo: `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuItem.java`

- Cuando `subMenuFactory == null`, `toggleSubMenu` (alrededor de la línea 887) captura `getRootView()` en un `BlurredBackgroundSourceBitmap`, crea un `BlurredBackgroundDrawableViewFactory` con `setLiquidGlassEffectAllowed(...)` y aplica `scrimMenuBackground` sincronizando `setSourceOffset` mediante listener de layout. De este modo los menús de desbordamiento (3 puntos) heredan Liquid Glass real sin requerir factoría manual en cada pantalla.

## 4. Transparencia de Cristal en `BlurredBackgroundProviderImpl`

Archivo: `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/color/impl/BlurredBackgroundProviderImpl.java`

- `resolveGlassAlpha(...)` ajusta el alpha del tinte cuando `LiquidGlassBar.isSupported() && LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)`:
  - `0.20f–0.22f` para cabeceras, barras de entrada y botones de emoji.
  - `0.32f–0.36f` para `messageMenuBackground` y `scrimMenuBackground`.

## 5. Estado de Verificación

- **Verificado estáticamente:** rama `yulexgram-dev`, `git diff --check` sin errores de formato/espacios, símbolos y puntos de integración verificados con `Select-String`.
- **Pendiente de compilación y prueba en dispositivo:** compilación manual con Gradle (`assembleAfatDebug` / `assembleAfatRelease`) y verificación visual en Samsung Galaxy S20 FE y Galaxy Tab S10 FE.
