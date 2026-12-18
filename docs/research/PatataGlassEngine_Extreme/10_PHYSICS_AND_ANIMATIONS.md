# 10 — Physics and Animations

## 1. Motor físico basado en `SpringAnimation`
En lugar de interpoladores temporales rígidos (`ValueAnimator` lineal), la lente de vidrio líquido utiliza físicas de resorte de AndroidX (`SpringAnimation`) para responder a gestos y cambios de pestaña de forma orgánica:

- **`posSpring`:** controla el desplazamiento horizontal continuo de la cápsula entre pestañas, permitiendo retargeting inmediato si el usuario toca otra pestaña antes de finalizar la animación anterior.
- **`pressSpring`:** controla la escala y elevación de la cápsula al presionar (`PRESS`) y al soltar (`SETTLING` / `IDLE`).
- **`rubberSpring`:** gestiona el estiramiento/compresión (*squash & stretch*) proporcional a la velocidad de arrastre medida por `VelocityTracker` y el efecto *rubber-band* en los límites extremos izquierdo y derecho de la barra.

## 2. Sincronización con el shader y la geometría
- Durante cada paso del resorte, la posición, anchura efectiva y factor de deformación se propagan a la geometría de la cápsula antes de invocar `drawExtremeAgslLens` o `drawFrostedLens`.
- `LiquidGlassEffect` evalúa `geometryDirty` con umbral de `0.25f` píxeles para actualizar el `RuntimeShader` únicamente cuando el movimiento visualmente significativo lo requiere.

## 3. Ciclo de vida y limpieza
- Al desmontar la vista (`onDetachedFromWindow`), todos los `SpringAnimation` se cancelan de forma segura y el `VelocityTracker` se recicla (`recycle()` / `null`) para prevenir fugas o callbacks tardíos tras cerrar `MainTabsActivity`.
