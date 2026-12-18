# 11 — Análisis de Rendimiento y Riesgos

**Nota:** Todas las métricas de FPS, tiempo de GPU, temperatura y batería son `NO VERIFICABLE` sin pruebas físicas en dispositivo.

---

## 1. Coste de Capas y Reutilización de Captura

- **Reutilización de una sola captura:** La arquitectura de PatataGram (`iBlur3SourceTabGlass` en `MainTabsActivity`) ya captura el contenido de las pestañas una sola vez. La capa interna de pestañas en color acento para la lente **no** necesita re-capturar el fondo de página: es un `RenderNode` estático que solo se re-graba si cambia un badge o el tema.
- **Lente en reposo vs. en movimiento:**
  - En reposo (`pressProgress == 0`), la lente puede dibujarse como una píldora simple sin ejecutar `RuntimeShader` de refracción ni `InnerShadow` (`0` coste AGSL extra en reposo).
  - Solo durante arrastre o animación de cambio de pestaña (`pressProgress > 0`) se activa el shader de refracción y la sombra interna.
- **Dispersión RGB:** Evitar 7 muestras `img.eval(...)`; limitar a 3 muestras (`R/G/B`) y desactivarla por defecto en `120 Hz` o `PERFORMANCE_CLASS_AVERAGE` hasta validar con `dumpsys gfxinfo`.

---

## 2. Riesgos Específicos en Dispositivos de Referencia

- **Galaxy S20 FE (Snapdragon 865 / Adreno 650 / 120 Hz):** Presupuesto de `8.33 ms/frame`; animar `lens` + `InnerShadow` + `RenderEffect` simultáneamente en `FULL` requiere mantener `geometryDirty` con umbral `0.25f` px (Fase 3B) y evitar dispersión de 7 muestras.
- **Galaxy Tab S10 FE (Exynos 1580 / Xclipse 540 / gran formato):** Superficie de barra más ancha y posible modo dos columnas; validar en dispositivo el coste de `RenderEffect` sobre Xclipse 540 antes de habilitar dispersión RGB por defecto.
