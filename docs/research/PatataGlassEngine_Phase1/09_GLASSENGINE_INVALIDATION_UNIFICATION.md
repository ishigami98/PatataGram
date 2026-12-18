# 09 — Estrategia de Unificación de Invalidación con `GlassEngine`

**Archivos analizados:** `GlassEngine.java`, `BaseFragment.java`, `ChannelAdminLogActivity.java`, `EmojiView.java`, `DialogsActivity.java`, `ChatActivity.java`, `MainTabsActivity.java`.  
**Clasificación:** **P2 — Medio** | **Certeza:** `VERIFICADO`

---

## 1. Comparación: Invalidación Manual vs. `GlassEngine` (`VERIFICADO`)

| Aspecto | Invalidación Manual (`DialogsActivity` / `ChatActivity` / `MainTabsActivity`) | `GlassEngine` (`ChannelAdminLogActivity` / `EmojiView`) |
|---|---|---|
| **Disparador** | Llamadas explícitas en `onLayout`, `onScroll`, `dispatchDraw`, `invalidateBlurredSourcesView` | Automático por frame vía `ViewOnPostDrawListener` (`onPostDraw`) |
| **Cálculo de posiciones** | Rectángulos fijos (`DialogsActivity`) o `getVisibleBlurredPositions` + `RectFMergeBounding` (`ChatActivity`) | `checkDrawablePositionsIfNeeded()` sobre `viewPositionStates` + `GlassPositionsMerger` |
| **Detección de scroll** | `onScrolled` manual | `addScrolledView(RecyclerListView / ViewPager)` |
| **Actualización de color** | `blur3_updateColors()` manual | `addColorSource(...)` evaluado en `onPostDraw` |
| **Invalidación de `Drawable`** | `ChatActivity` llama explícitamente a `invalidateDisplayListForDrawables()` + `invalidateAllGlassAttachedViews()` | `GlassEngine` llama `state.drawable.updateDisplayList()` solo cuando `state.invalidated == true` (posición/bounds/visibilidad), **pero** si solo cambió el contenido de la lista (`FLAG_INVALIDATED_SCROLL`), `ChannelAdminLogActivity` no invalida los drawables! |

---

## 2. Dependencias que Impiden una Migración Inmediata (`VERIFICADO`)

1. **Bug de ciclo de vida en `GlassEngine` (`PGE-P1-004`):** Sin limpieza al destruir/desadjuntar vistas, migrar `ChatActivity` o `DialogsActivity` puede acumular entradas en `viewPositionStates`.
2. **Invalidación por scroll en `ChannelAdminLogActivity`:** Cuando solo ocurre `FLAG_INVALIDATED_SCROLL`, `GlassEngine` actualiza `resultRenderNodes` vía el listener, pero si `BlurredBackgroundDrawableRenderNode` ya tiene `hasDisplayList() == true` y `renderNodeInvalidated == false`, depende de que `resultRenderNodes` sea dibujado inline o de que se llame a `invalidateDisplayListForDrawables()`.
3. **`DialogsActivity` + `TopicsFragment` (`MainTabsActivity`):** `MainTabsActivity` compone `getGlassSource()` de sus pestañas hijas (`TabFragmentDelegate`); requiere propagación entre `GlassEngine` padre e hijos.

---

## 3. Estrategia Incremental de Unificación

1. **Paso 1 (Prerequisito):** Corregir `GlassEngine` (ciclo de vida, `unregisterDrawable`, `destroy()`, `invalidateDisplayList()` en `FLAG_INVALIDATED_SCROLL`).
2. **Paso 2:** Migrar `MainTabsActivity` (solo 1 `BlurredBackgroundDrawable` principal + `fadeView`).
3. **Paso 3:** Migrar `SettingsActivity` / `ContactsActivity` / `CallLogActivity` (pantallas simples de lista + ActionBar + MainTabs).
4. **Paso 4:** Migrar `DialogsActivity` (manejando `animatorSearchVisible` y `rightSlidingDialogContainer`).
5. **Paso 5:** Migrar `ChatActivity` al final (mayor complejidad: `wallpaper`, `ChatActivityEnterView`, múltiples botones flotantes y `scrimBlur3Factory`).
