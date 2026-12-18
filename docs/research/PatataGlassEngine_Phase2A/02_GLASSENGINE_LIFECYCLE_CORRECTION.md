# 02 — Corrección `PGE-P1-004`: Ciclo de Vida de `GlassEngine`

**Archivo modificado:** `TMessagesProj/src/main/java/org/telegram/utils/glass/GlassEngine.java`

---

## 1. Diseño Implementado

1. **Identidad por `drawable` (`registerDrawable`):**
   - Si `destroyed == true`, ignora el registro.
   - Si ya existe una entrada con `state.drawable == drawable`:
     - Si `state.view == view`, retorna inmediatamente (**idempotente**, sin duplicados).
     - Si `state.view != view`, reemplaza la entrada previa para evitar registros obsoletos.
   - Se preserva explícitamente el soporte de **múltiples `BlurredBackgroundDrawable` distintos sobre una misma `View`** (caso real verificado en `ActionBar.java:222-240`: `glassDrawable`, `glassDrawableBack`, `glassDrawableMenu` sobre `this`).
2. **`unregisterDrawable(@Nullable BlurredBackgroundDrawable drawable)` y `unregisterDrawablesForView(@Nullable View view)`:**
   - Recorrido inverso seguro sobre `viewPositionStates` con `==` (identidad de referencia).
   - Marca `positionsDirty = true` para que el siguiente `checkDrawablePositionsIfNeeded()` recalcule `allVisibleDrawablesWithDisplayListPositions` y `allVisibleDrawablesWithDisplayListPositionsMerged`.
   - Seguro ante `null`, elementos inexistentes y llamadas repetidas.
3. **`clearViews()` (Reutilizable):**
   - Llama a `setRoot(null)` (desengancha `ViewOnPostDrawListener`).
   - Limpia `viewPositionStates`, `allVisibleDrawablesWithDisplayListPositions`, `allVisibleDrawablesWithDisplayListPositionsMerged` y `output`, y reinicia `lastRootWidth/Height = 0`, `positionsDirty = false`.
   - Conserva `glassInvalidationListener`, `positionsMerger`, `themedSourceColorStates` y `additionalInvalidationCondition` para permitir recreación de vistas en un `BaseFragment`.
4. **`destroy()` (Permanente e Idempotente):**
   - Si `destroyed` ya es `true`, retorna sin hacer nada.
   - Marca `destroyed = true`, ejecuta `clearViews()`, limpia `themedSourceColorStates`, `additionalInvalidationCondition` y `glassInvalidationListener = null`.
   - Protege `setRoot`, `addAdditionalInvalidationCondition`, `invalidate`, `addColorSource` y `onPostDraw` contra uso post-destrucción.
