# 07 — Especificación del Perfil `TINT` (Superficie Translúcida Ligera)

**Objetivo:** Mantener la identidad visual moderna de cápsulas, radios de esquina, bordes sutiles y sombras de PatataGlassEngine con el **mínimo coste de CPU, GPU y batería posible**.

---

## 1. Pipeline Gráfico de `TINT`

```mermaid
flowchart LR
    A["BlurredBackgroundSourceColor\n(Color temático sin captura)"] --> B["BlurredBackgroundDrawable\n(NinePatchDrawable o RenderNode sin blur)"]
    B --> C["Relleno translúcido configurable\n+ Radios de esquina\n+ Borde sutil top/bottom + Sombra"]
```

1. **Sin captura de fondo:** No instancia `DownscaleScrollableNoiseSuppressor`, no registra `IBlur3Capture`, no ejecuta `ViewGroupPartRenderer` ni `contentView::drawList`.
2. **Sin blur GPU:** Cero `RenderEffect.createBlurEffect` ni `RenderNodeEffects`.
3. **Sin `RuntimeShader`:** Cero `LiquidGlassEffect` y cero shaders AGSL.
4. **Renderizado ligero:**
   - Usa `BlurredBackgroundSourceColor` (ya soportado por todos los consumidores como fallback en `DialogsActivity`, `MainTabsActivity`, `ChatActivity` cuando `!chatBlurEnabled()`).
   - `BlurredBackgroundDrawable.drawSourceColor(...)` genera y cachea un `NinePatchDrawable` por hash (`checkNinePatchDrawable`, `BlurredBackgroundDrawable.java:782-875`) con relleno semitransparente/translúcido (`alpha` configurable, p. ej. `0.90f–0.94f` para legibilidad sin blur), radios de esquina y bordes especulares sutiles.

---

## 2. Casos de Uso Ideales

- Dispositivos con API 23–30 (Android 6–11) sin soporte de `RenderEffect`.
- Modo ahorro de batería / dispositivos `PERFORMANCE_CLASS_LOW`.
- Selección explícita del usuario en **Ajustes → PatataGram → Apariencia** para máxima fluidez y autonomía.
