# 13 — Requisitos para `PatataGlassEngine`

Basados en la auditoría del código actual y los objetivos de PatataGram:

---

## 1. Requisitos Funcionales

1. **Unificación sobre `blur3` + `GlassEngine`:** No crear un segundo motor paralelo. `PatataGlassEngine` debe evolucionar `org.telegram.utils.glass` + `org.telegram.ui.Components.blur3`.
2. **Niveles de calidad (Quality Tiers) claros:**
   - **Tier 0 (Fallback / API < 31 o `chatBlurEnabled == false` o software canvas):** `BlurredBackgroundSourceColor` / `BlurredBackgroundSourceBitmap` con `NinePatchDrawable`, cero shaders y cero overhead de `RenderNode` de blur.
   - **Tier 1 (Frosted / API 31–32 o modo ahorro):** Blur GPU por `DownscaleScrollableNoiseSuppressor` (`RenderEffect.createBlurEffect` + `SaturationX3`), sin AGSL `RuntimeShader`.
   - **Tier 2 (Liquid Glass / API 33+):** Pipeline completo con `RuntimeShader` AGSL (refracción física, Fresnel/especular configurable y aberración cromática opcional).
3. **Presupuestos y perfiles de rendimiento:** Permitir elegir perfil (ej. *Equilibrado*, *Alto/Liquid*, *Ahorro*) o adaptar automáticamente `k` (1 vs 2 vs 4), radio de blur e intensidad de refracción según `SharedConfig.getDevicePerformanceClass()` y modo de batería.
4. **Control inmediato sin reiniciar:** Aunque `PatataSettingsActivity` actualmente muestra `PatataLiquidGlassRestartNotice`, `PatataGlassEngine` debe aspirar a propagar cambios de configuración vía `NotificationCenter` / `rebuildAllFragmentViews` limpiamente.

---

## 2. Requisitos Técnicos y de Estabilidad

1. **Cero fugas de memoria:** `GlassEngine` debe usar `WeakReference<View>` o desregistrar automáticamente en `View.OnAttachStateChangeListener` (`onViewDetachedFromWindow`).
2. **Corrección de bugs base:** Corregir los bugs verificados en `BlurredBackgroundSourceBitmap` y `BlurredBackgroundDrawableRenderNode` antes de añadir nuevas capas.
3. **Compatibilidad total con temas PatataGram:** Twilight, Cotton Candy, Material You y Follow System deben mantener contraste legible de texto/iconos sobre cristal.
4. **Soporte multi-ventana y tablets:** Integración limpia con `rightSlidingDialogContainer`, `DialogsActivity` + `TopicsFragment` y cambios de tamaño/orientación (`Configuration` / multi-window).
5. **Preservación de funcionalidad Telegram:** No romper `LiteMode.FLAG_LIQUID_GLASS` ni `SharedConfig.chatBlurEnabled()`.
