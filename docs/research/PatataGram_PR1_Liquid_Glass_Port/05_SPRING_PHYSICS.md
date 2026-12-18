# 05 — Spring Physics (`LiquidGlassSpring`)

`org.telegram.ui.Components.liquidglass.LiquidGlassSpring` reproduce exactamente el solucionador del PR #1:
- Integración Euler semi-implícita con sub-pasos fijos máximos de `0.004166667f` s (**240 Hz**) y `dtSec` acotado a `0.05f` s.
- Resortes utilizados en `LiquidGlassBar`:
  - `thumbSpring`: posición continua entre pestañas (`stiffness = 1000`, `damping = 1.0`).
  - `pressSpring`: progreso de pulsación (`stiffness = 1000`, `damping = 1.0`).
  - `scaleXSpring` / `scaleYSpring`: escala elástica de la lente hasta `PRESSED_SCALE = 1.3928572f`.
  - `velSpring`: seguimiento de velocidad de `thumbSpring` para deformación direccional *stretch/squash*.
  - `activeSpring`: resorte auxiliar de estado activo (`stiffness = 450`, `damping = 0.8`).
- Manejo táctil en `LiquidGlassBar.onTouchEvent`:
  - `ACTION_DOWN`: captura `downX`, `startThumb`, activa `setPress(true)` y llama `requestDisallowInterceptTouchEvent(true)`.
  - `ACTION_MOVE`: al superar `slop`, activa `dragging`, mueve `thumbSpring.setTarget(...)` y emite `HapticFeedbackConstants.CLOCK_TICK` al cruzar cada pestaña.
  - `ACTION_UP` / `ACTION_CANCEL`: calcula índice destino, suelta `setPress(false)`, emite `KEYBOARD_TAP` y notifica `onTabSelected.onTabSelected(idx)`.
