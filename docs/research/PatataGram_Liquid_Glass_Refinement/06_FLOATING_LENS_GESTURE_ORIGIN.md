# 06 — Floating Lens Gesture Origin Fix (`LiquidGlassBar`)

## 1. Causa raíz del defecto
En `LiquidGlassBar.onTouchEvent`:
- `ACTION_DOWN` asignaba `startThumb = thumbSpring.getTarget()` (la pestaña actualmente **seleccionada**, por ejemplo Contactos = `1`) en lugar de la pestaña **pulsada** (`Chats = 0`).
- Al mantener pulsado o arrastrar desde Chats estando en Contactos, la lente se animaba desde Contactos en vez de nacer en Chats.

## 2. Solución implementada
Se separaron explícitamente los estados en `LiquidGlassBar.java`:
- `gestureOriginTab`: índice real bajo el dedo en `ACTION_DOWN` (`-1` en reposo).
- `targetTab`: pestaña objetivo actual durante arrastre o toque.
- `currentIndex`: pestaña seleccionada actualmente.
- `thumbSpring`: posición visual de la lente.
- `gestureStartX/Y` y `gestureCurrentX/Y`: coordenadas iniciales y actuales.

### Secuencia corregida
1. **`ACTION_DOWN`:** calcula `origin` bajo el dedo, fija `gestureOriginTab = origin`, `targetTab = origin`, `lastHapticIdx = origin` y programa `longPressRunnable`. Solo anima `setPress(true)` inmediato si `origin == currentIndex`.
2. **Long press:** si no es el selector de cuentas de Perfil, fija `longPressActivated = true`, hace `thumbSpring.snap(gestureOriginTab)` y expande la lente directamente desde el centro de **`gestureOriginTab`** con `HapticFeedbackConstants.LONG_PRESS`.
3. **`ACTION_MOVE`:** al superar `slop`, inicia `dragging = true`, ajusta `thumbSpring.snap(gestureOriginTab)` si no estaba ya activado, y mueve `thumbSpring.setTarget(clamp(gestureOriginTab + dx / tabWidth(), 0, tabCount - 1))` actualizando `targetTab` con `CLOCK_TICK`.
4. **`ACTION_UP`:** confirma `dragging ? round(thumbSpring) : (longPressActivated ? gestureOriginTab : tappedIdx)`, limpia `gestureOriginTab = -1` y dispara `onTabSelected`.
5. **`ACTION_CANCEL`:** cancela `longPressRunnable`, restaura `thumbSpring.setTarget(currentIndex)` y limpia todos los flags sin dejar estados bloqueados.
