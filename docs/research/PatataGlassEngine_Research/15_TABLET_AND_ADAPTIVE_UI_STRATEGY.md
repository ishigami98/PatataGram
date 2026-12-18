# 15 — Estrategia para Tablets, Split-Screen y UI Adaptativa

`VERIFICADO` Análisis basado en `DialogsActivity.java` (`rightSlidingDialogContainer`, `AndroidUtilities.isTablet()`), `MainTabsActivity.java` y `ViewPositionWatcher.java`.

---

## 1. Situación Actual en Tablets y Multi-Ventana

1. **Panel Derecho en `DialogsActivity` (`DialogsActivity.java:2737-2752, 2785-2800`):**
   - Cuando `rightSlidingDialogContainer` aloja un `TopicsFragment` en modo de dos columnas (`FLAG_CHAT_FORUM_TWOCOLUMN`), `DialogsActivity` consulta `topicsFragment.getGlassSource()` / `getFrostedGlassSource()`, traslada el `Canvas` por `translationX/Y` del fragmento derecho y compone su fuente en el propio `RenderNode` de `DialogsActivity`.
   - En `renderNodeCalculateHash`, si `topicsFragment` está activo y `!searching`, llama a **`hash.unsupported()`** (`DialogsActivity.java:2724, 2772`), forzando re-grabación continua del `RenderNode` mientras el panel derecho está abierto.
2. **Soporte Multi-Ventana en `ViewPositionWatcher` (`ViewPositionWatcher.java:86-88`):**
   - `BlurredBackgroundDrawableViewFactory.create(view, provider, multiwindow)` pasa `multiwindow = true` (como en `ChatActivity.java:31812` para `popupLayout`) para escuchar `ViewOnPreDraw` de la vista en ventanas separadas.
3. **Resolución de tamaño en `GlassEngine` (`GlassEngine.java:202-208`):**
   - Detecta cambios en `rootView.getWidth()` y `rootView.getHeight()` (`lastRootWidth`, `lastRootHeight`), lo que cubre cambios de orientación y redimensionado de ventanas split-screen en Android.

---

## 2. Recomendaciones para `PatataGlassEngine` en Tablets

1. **Propiedad de hashing en `rightSlidingDialogContainer`:** Exponer un hash de estado desde `TopicsFragment` / paneles laterales en lugar de `hash.unsupported()` cuando el panel derecho está estático, evitando re-grabar cada frame.
2. **Presupuesto GPU en pantallas grandes:** En tablets (> 600dp / resoluciones > 2560x1600), limitar la captura inicial en modo Liquid Glass a `k = 2` (o `k = 4` en modo ahorro) si hay más de 2 `SourcePart` activos simultáneamente, ya que los píxeles totales a capturar en 1:1 crecen cuadráticamente con la resolución.
3. **Coordenadas relativas al root (`ViewPositionWatcher`):** Mantener el modelo de coordenadas relativas al contenedor padre para que las píldoras flotantes (`ActionBar`, `MainTabsActivity`, `ChatActivityEnterView`) funcionen idénticamente en modo teléfono, tablet y ventana libre (DeX / multi-window).
