# 09 — Diseño Independiente en Android Views (`PatataGlassEngine`)

Implementación **100% clean-room** en Java + Android Views + `RenderNode` + `SpringAnimation` (sin Jetpack Compose ni `ComposeView`).

---

## 1. Arquitectura Propuesta para `GlassTabsView` y Superficies Flotantes

```mermaid
flowchart TB
    A["Fondo Capturado\n(iBlur3SourceTabGlass\nBlurredBackgroundSourceRenderNode)"] --> B["Cápsula Base\n(BlurredBackgroundDrawableRenderNode\n+ AGSL Specular Rim + Highlight táctil)"]
    B --> C["Capa de Tabs Inactivos\n(color neutro)"]
    A --> D["Capa Offscreen de Tabs Activos\n(RenderNode en accentColor,\nsin re-capturar fondo de página)"]
    D --> E["Lente Indicadora Móvil\n(RenderNode compuesto: Fondo + Tabs Acento\n+ Lens AGSL + InnerShadow + SpringAnimation)"]
```

---

## 2. Componentes Independientes a Diseñar

1. **`Floating Glass Surface`:** Evolución de `BlurredBackgroundDrawableRenderNode` con borde óptico direccional en AGSL y sombra interna opcional en `FULL`.
2. **`Interactive Glass Lens` en `GlassTabsView`:**
   - Aprovecha los campos ya existentes (`lensBounds`, `lensVisibility`, `lensPaint`) en `GlassTabsView.java`.
   - Mantiene un `RenderNode` ligero para los iconos/etiquetas en color acento (solo se re-graba cuando cambian texto/badges/tema, **una sola captura del fondo de página**).
   - Al moverse la lente, compone en su `RenderNode` el recorte del fondo (`iBlur3SourceTabGlass`) + el `RenderNode` de pestañas en acento, y aplica el `LiquidGlassEffect` dinámico de lente (solo activo cuando `pressProgress > 0` o en transición, evitando coste extra en reposo).
3. **Animaciones y Gestos (`androidx.dynamicanimation.animation.SpringAnimation`):**
   - `SpringAnimation` para `lensPosition`, `pressProgress` y `velocity` (`VelocityTracker`), aplicando `scaleX`/`scaleY` (*squash & stretch*) y micro-traslación *rubber-band* en `GlassTabsView.onInterceptTouchEvent` / `onTouchEvent` sin asignaciones por frame.
4. **`InnerShadow` en `RenderNode`:** `RenderNode` offscreen con `RenderEffect.createBlurEffect` + `PorterDuff.Mode.CLEAR` cacheado por tamaño/radio (solo recalculado si cambian bounds o radio).
