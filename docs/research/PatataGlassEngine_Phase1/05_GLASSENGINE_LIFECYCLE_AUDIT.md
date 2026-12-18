# 05 — Validación Forense: `GlassEngine` (Referencias y Ciclo de Vida)

**ID:** `PGE-P1-004`  
**Archivos:** `GlassEngine.java`, `BlurredBackgroundDrawableViewFactory.java`, `ViewOnPostDrawListener.java`, `BaseFragment.java`, `ChannelAdminLogActivity.java`, `EmojiView.java`  
**Clasificación:** **P1 — Alto (FUGA POTENCIAL / ACUMULACIÓN CONDICIONAL CONFIRMADA)** | **Certeza:** `VERIFICADO`

---

## 1. Cadena Real de Referencias (`VERIFICADO`)

1. **`BaseFragment.java:259`:** `protected final GlassEngine glassEngine = new GlassEngine();`
   - En `BaseFragment.onViewCreated(View)` (`línea 285`): `glassEngine.setRoot(view);`
   - En `BaseFragment.onFragmentDestroy()`: **no** se llama a `glassEngine.setRoot(null)` ni a ningún método de limpieza (`Select-String` confirmó solo 3 apariciones de `glassEngine` en todo `BaseFragment.java`).
2. **`GlassEngine.setRoot(View root)` (`GlassEngine.java:74-84`):**
   - Llama a `ViewOnPostDrawListener.addListener(root, onPostDrawListener)`.
   - `ViewOnPostDrawListener` adjunta un `OnAttachStateChangeListener` a `root` y un `ViewOnPostDraw` al `rootView` del árbol de ventana (`DecorView`/`FrameLayout`).
   - Cuando `root` se desadjunta de la ventana (`onViewDetachedFromWindow`), `ViewOnPostDrawListener.detachAllListeners` (`líneas 117-128`) elimina `onPostDrawListener` de `rootState.viewOnPostDraw`! Sin embargo, `root` sigue guardando `state` en su `Tag` (`R.id.tag_view_on_post_draw_state`), y `state.listeners` sigue reteniendo `onPostDrawListener` → referencia implícita a `GlassEngine` → referencia a `rootView` y `viewPositionStates`!
3. **`BlurredBackgroundDrawableViewFactory.create(...)` (`líneas 113-115`):**
   ```java
   if (engine != null && view != null) {
       engine.registerDrawable(view, drawable);
   }
   ```
   `GlassEngine.registerDrawable` (`líneas 56-58`) añade `new ViewPositionState(view, drawable)` a `private final ArrayList<ViewPositionState> viewPositionStates`.
   - **No existe `unregisterDrawable(...)` ni `clear()` en `GlassEngine`.**
   - **No hay comprobación de duplicados** (si se llama dos veces para la misma `view` o `drawable`, añade dos `ViewPositionState`).

---

## 2. Evaluación por Escenarios de Ciclo de Vida (`VERIFICADO`)

| Escenario | ¿Existe fuga real? | Análisis |
|---|---|---|
| Destrucción normal de `ChannelAdminLogActivity` (`BaseFragment`) | **No permanente** | Al destruirse el fragmento, `fragmentView` se desadjunta; `ViewOnPostDrawListener` desengancha el callback de `ViewOnPostDraw` (evitando fuga desde `DecorView`). El `GlassEngine` muere con el `BaseFragment` salvo que el fragmento quede retenido en backstack/animaciones. |
| `EmojiView` (`EmojiView.java:2853, 2870-2873, 2899-2927`) | **Acumulación si se reconfigura** | `EmojiView` instancia su propio `GlassEngine` y registra 4 botones (`backspaceButton`, `searchButton`, `typeTabs`, `stickerSettingsButton`) en `setBlurredBackgroundDrawableFactory`. Si `setBlurredBackgroundDrawableFactory` se vuelve a invocar (p. ej. cambio de tema/modo), añade 4 entradas nuevas sin eliminar las 4 anteriores ni los drawables reemplazados. |
| Celdas recicladas (`RecyclerView`) o popups dinámicos | **FUGA REAL SI SE MIGRAN** | Si se conectara `GlassEngine` a `DialogsActivity` / `ChatActivity` y alguna celda o vista temporal llamara a `factory.create(view, ...)`, cada creación añadiría una entrada permanente a `viewPositionStates` durante toda la vida del fragmento, reteniendo `View` + `BlurredBackgroundDrawable` + `RenderNode`s! |
| Vista desadjuntada temporalmente (`Visibility.GONE` / removida del padre) | **Comportamiento actual** | `checkDrawablePositionsIfNeeded()` (`línea 246`) verifica `view.isAttachedToWindow()`, por lo que no la incluye en `allVisibleDrawablesWithDisplayListPositions`, pero sigue iterándola en cada `onPostDraw()` mientras viva el `GlassEngine`. |

---

## 3. Evaluación de Alternativas de Solución

1. **Solo `WeakReference<View>` sin limpieza:** Insuficiente; `ViewPositionState` seguiría reteniendo `BlurredBackgroundDrawable` (que a su vez tiene `RenderNode` y `LiquidGlassEffect`) y acumulando objetos muertos en el `ArrayList`.
2. **`WeakReference<View>` + `WeakReference<BlurredBackgroundDrawable>`:** Peligroso para el drawable si nadie más lo retiene, aunque normalmente la `View` lo retiene como `background`.
3. **Desregistro explícito + `OnAttachStateChangeListener` + registro idempotente + `destroy()` (RECOMENDADO):**
   - Mantener `ViewPositionState` con referencia fuerte mientras la vista esté adjunta o registrada, **pero**:
     - Hacer `registerDrawable(View, BlurredBackgroundDrawable)` **idempotente**: si ya existe una entrada para `view` (o `view + drawable`), actualizar su `drawable` en lugar de duplicar.
     - Adjuntar `OnAttachStateChangeListener` (o limpiar en `unregisterDrawable(View)`) para vistas efímeras / recicladas, o bien usar `WeakReference<View>` con purga automática en `checkDrawablePositionsIfNeeded()` cuando `ref.get() == null`.
     - Añadir `GlassEngine.destroy()` que llame a `setRoot(null)`, limpie `viewPositionStates`, `themedSourceColorStates`, `additionalInvalidationCondition` y `glassInvalidationListener`, e invocarlo desde `BaseFragment.onFragmentDestroy()`.

### Pseudocódigo de Arquitectura Segura Recomendada
```java
public void registerDrawable(@NonNull View view, @NonNull BlurredBackgroundDrawable drawable) {
    for (int i = 0; i < viewPositionStates.size(); i++) {
        ViewPositionState existing = viewPositionStates.get(i);
        if (existing.getView() == view) {
            if (existing.drawable == drawable) return; // idempotente
            viewPositionStates.remove(i);
            break;
        }
    }
    viewPositionStates.add(new ViewPositionState(view, drawable));
}

public void unregisterDrawable(@NonNull View view) { ... }

public void destroy() {
    setRoot(null);
    viewPositionStates.clear();
    themedSourceColorStates.clear();
    additionalInvalidationCondition.clear();
    glassInvalidationListener = null;
}
```
