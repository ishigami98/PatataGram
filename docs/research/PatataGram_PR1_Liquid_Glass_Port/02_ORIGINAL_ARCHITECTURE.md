# 02 — Original Architecture (`LiquidGlassBar`)

## 1. Parámetros y constantes preservados
- `BAR_HEIGHT_DP = 64.0f`
- `INNER_PADDING_DP = 4.0f`
- `SIDE_MARGIN_DP = 24.0f`
- `BOTTOM_GAP_DP = 12.0f`
- `PAD_DP = 20.0f`
- `PANEL_LENS_HEIGHT_DP = 32.0f`, `PANEL_LENS_AMOUNT_DP = 26.0f`, `PANEL_DEPTH = 0.25f`, `PANEL_CHROMATIC = 0.55f`
- `THUMB_REST_LENS_HEIGHT_DP = 8.0f`, `THUMB_REST_LENS_AMOUNT_DP = 8.0f`, `THUMB_REST_CHROMATIC = 0.45f`, `THUMB_REST_RIM_ALPHA = 0.35f`
- `THUMB_LENS_HEIGHT_DP = 12.0f`, `THUMB_LENS_AMOUNT_DP = 16.0f`, `PRESSED_SCALE = 1.3928572f`, `THUMB_MAGNIFY = 1.2f`, `THUMB_DEPTH = 0.25f`, `TINT_ALPHA = 0.10f`
- `SHADOW_RADIUS_DP = 12.0f`, `SHADOW_DY_DP = 2.0f`, `SHADOW_ALPHA = 0.16f`
- `ANIM_STIFFNESS = 1000.0f`, `ANIM_DAMPING = 1.0f`, `ANIM_STRETCH = 1.0f`

## 2. Orden de dibujo y captura
1. `onDraw(canvas)` → `drawPanel(canvas)`:
   - Escala por `panelScale(press)` alrededor del centro de la píldora.
   - `panelLayer.draw(...)` graba `recordSource` (fondo `BackgroundProvider` + `viewPager` con `getLocationInWindow` alineado), aplica vibrancy + refracción/dispersión de 32dp/26dp y dibuja `panelRim`.
2. `super.dispatchDraw(canvas)`:
   - Dibuja `row` (`LiquidGlassTabWrapper` visibles) sobre el panel refractado.
3. `dispatchDraw(canvas)` → `drawThumb(canvas)`:
   - Dibuja `thumbLayer` (capturando `viewPager` con zoom `THUMB_MAGNIFY` al presionar), luego `iconLayer` (grabando `row2` invisible para refractar/ampliar los iconos bajo la lente) y finalmente `thumbRim`.
4. `OnPreDrawListener` invalida `LiquidGlassBar` cuando está visible para reflejar desplazamiento en tiempo real del contenido detrás de la barra.
