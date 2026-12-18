# 06 — Análisis de Animaciones y Gestos

`VERIFICADO` Análisis conceptual de `DampedDragAnimation.kt`, `InteractiveHighlight.kt` y `DragGestureInspector.kt`.

---

## 1. `DampedDragAnimation.kt`

Mantiene 5 canales `Animatable` independientes con física de resorte (`spring`):
1. `value` (`stiffness = 1000f, damping = 1f`): posición continua de la lente en `[0, tabsCount - 1]`.
2. `velocity` (`stiffness = 300f, damping = 0.5f`): velocidad normalizada calculada con `VelocityTracker` para deformar `scaleX`/`scaleY` (*squash & stretch*) durante el movimiento.
3. `pressProgress` (`stiffness = 1000f, damping = 1f`): progresión `[0, 1]` al pulsar o cambiar de pestaña; controla la activación gradual de la refracción de lente y la sombra interna.
4. `scaleX` / `scaleY` (`stiffness = 250f, damping = 0.6f / 0.7f`): expansión física de la lente al pulsar (`78 / 56 ≈ 1.39x`).

Al soltar (`release()`), espera un frame y sincroniza el encogimiento para que ocurra cuando la lente se acerca al destino (`abs(value - target) < 2.5%` del rango).

---

## 2. `InteractiveHighlight.kt` y `DragGestureInspector.kt`

- **`InteractiveHighlight`:** Usa un `RuntimeShader` radial (`smoothstep(radius, radius * 0.5, distance)`) dibujado con `BlendMode.Plus` (`alpha = 0.12f * progress`) más un relleno base `0.06f * progress`, siguiendo la posición del dedo o de la lente activa.
- **`DragGestureInspector`:** Escucha en `PointerEventPass.Initial` para observar gestos de arrastre horizontal sin esperar a que los hijos consuman el toque, permitiendo deslizar la lente directamente sobre los botones de pestaña. En Android Views, esto equivale a `onInterceptTouchEvent` / `onTouchEvent` en el `ViewGroup` contenedor (`GlassTabsView`).
