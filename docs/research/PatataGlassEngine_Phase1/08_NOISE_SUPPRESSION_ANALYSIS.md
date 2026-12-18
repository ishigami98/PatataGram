# 08 — Análisis Forense: `allowNoiseSuppress` y Supresión de Ruido

**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/DownscaleScrollableNoiseSuppressor.java`  
**Clasificación:** **P2 — Medio** | **Certeza:** `VERIFICADO`

---

## 1. Qué Hace Exactamente `allowNoiseSuppress` (`VERIFICADO`)

1. **En el constructor (`líneas 38-48`):**
   - `k = isLiquidGlassEnabled || allowNoiseSuppress ? 1 : 8;`
   - Si `!isLiquidGlassEnabled && simpleMode`: `renderNodesForBlur.setScale(allowNoiseSuppress ? 16 : 8, ...)` (`línea 419`).
2. **En `DownscaledRenderNode.onScrolled(dx, dy)` (`líneas 240-253`):**
   ```java
   scrollX = scaleX >= 2 ? ((scrollX + dx) % scaleX) : 0;
   scrollY = scaleY >= 2 ? ((scrollY + dy) % scaleY) : 0;

   if (allowNoiseSuppress) {
       renderNodeOriginalWithOffset.setTranslationX(scrollX);
       renderNodeOriginalWithOffset.setTranslationY(scrollY);

       for (RenderNode renderNode : renderNodeRestored) {
           renderNode.setTranslationX(-scrollX);
           renderNode.setTranslationY(-scrollY);
       }
   }
   ```
   **Mecanismo de compensación subpíxel:** Cuando una lista se desplaza 1 px en pantalla y el downsampler reduce `scaleX/Y = 4` (o `8` / `16`), sin compensación la rejilla de muestreo cambia respecto al contenido y los textos finos/líneas de 1px "parpadean" (temporal aliasing / shimmer). Al trasladar `renderNodeOriginalWithOffset` por `+scrollY` antes de reducir y `renderNodeRestored` por `-scrollY` después, los píxeles del contenido permanecen alineados con la misma celda de downsampling módulo `scaleY`.

---

## 2. Por Qué Está Desactivado por Defecto y Su Coste (`VERIFICADO`)

- **Uso actual:** De los 18 sitios que instancian `DownscaleScrollableNoiseSuppressor`, **17 usan `new DownscaleScrollableNoiseSuppressor()` (`allowNoiseSuppress = false`)**, y **solo 1** (`PremiumPreviewFragment.java:497`) usa `(true, true)`.
- **Motivo:**
  1. Fuerza `k = 1` incluso cuando Liquid Glass está desactivado (pasando de `1/64` de área de captura con `k = 8` a `100%` de área con `k = 1`).
  2. Requiere que el consumidor llame fielmente a `onScrolled(dx, dy)` en **todo** desplazamiento (incluyendo animaciones de teclado, `scrollYOffset`, edge effects o `ViewPager`); si un desplazamiento no se reporta en `onScrolled`, `scrollX/Y` queda desincronizado.
  3. En modo Liquid Glass (`k = 1` ya forzado, `scale = 4` para glass), el coste extra de `allowNoiseSuppress = true` es únicamente actualizar `setTranslationX/Y` en los `RenderNode` durante `onScrolled` (coste mínimo porque `k` ya es 1).

---

## 3. Política Selectiva Propuesta para `PatataGlassEngine`

- **NO activar globalmente** cuando `k > 1` en perfiles de ahorro (`FROST` / `TINT`), para no perder el ahorro de captura `k = 8` o `k = 2`.
- **Activar selectivamente** (`allowNoiseSuppress = true`) en:
  - Listas con texto pequeño y líneas finas bajo **Glass suave (`6dp`)** cuando `k == 1` (`DialogsActivity`, `ChatActivity` en perfil `FULL`), siempre que todas las fuentes de desplazamiento llamen a `onScrolled(dx, dy)`.
  - Pantallas de tarjetas/gradientes de alta visibilidad como `PremiumPreviewFragment` (donde ya está activo).
- En desplazamiento rápido (fling de alta velocidad) o perfiles equilibrados (`k = 2`), mantener `allowNoiseSuppress = false` para priorizar estabilidad de frame.
