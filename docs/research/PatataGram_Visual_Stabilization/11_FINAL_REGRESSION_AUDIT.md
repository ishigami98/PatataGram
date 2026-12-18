# 11 — Auditoría Final de Estabilidad Visual y Transiciones

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`  
**Tipo:** Auditoría técnica independiente de solo lectura.

---

## 1. Resumen Ejecutivo

Se han auditado estáticamente las correcciones recientes en `ActionBar`, `ActionBarLayout`, `ContactsActivity`, `TextInfoPrivacyCell`, `ShadowSectionCell`, `PrivacyControlActivity`, `AutoDeleteMessagesActivity`, `FiltersSetupActivity`, `SaveToGallerySettingsActivity` y el aislamiento entre `LIQUID_GLASS`, `BLUR` y `SOLID`.

- **P0 (bloqueante):** **0**
- **P1 (crítico):** **0**
- **P2 (importante):** **1** (`currentActionBar.setVisibility(VISIBLE)` en `ActionBarLayout` sin comprobar `!inActionMode`)
- **P3 (menor):** **2** (re-vinculación en vivo de `PrivacyControlActivity`/`SaveToGallerySettingsActivity` al cambiar de Liquid Glass a Solid con la pantalla ya en el backstack; llamada incondicional pero inocua a `clearStaleTitleAnimation()` en `patataWallpaperListener`).

Las correcciones son **técnicamente seguras** para compilar en Debug y probar en dispositivo físico.

---

## 2. Archivos Inspeccionados

- `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java`
- `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`
- `TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextInfoPrivacyCell.java`
- `TMessagesProj/src/main/java/org/telegram/ui/Cells/ShadowSectionCell.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PrivacyControlActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/AutoDeleteMessagesActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/FiltersSetupActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/SaveToGallerySettingsActivity.java`

---

## 3. Auditoría de `ActionBar.clearStaleTitleAnimation()`

- Ubicación: `ActionBar.java:2497-2510`.
- Comprueba `!titleAnimationRunning && !overlayTitleAnimationInProgress` antes de cancelar `titleTextView[1].animate()` y remover `titleTextView[1]`, por lo que **no interrumpe transiciones legítimas** en curso.
- Comprueba `titleTextView[0] != null` y restaura `alpha = 1f`, `translationY = 0f` y `VISIBLE`.
- Llamadores verificados: `ActionBarLayout.java:1358` (`onTransitionAnimationEnd`), `ActionBarLayout.java:2470` (`closeLastFragmentInternalRemoveOld`), `ActionBarLayout.java:3613` (`patataWallpaperListener`) y `ContactsActivity.java:1333` (`onHomeWallpaperUpdated`).

---

## 4. Auditoría de Transiciones de `ActionBarLayout`

- `onTransitionAnimationEnd` (`ActionBarLayout.java:1349-1359`) y `closeLastFragmentInternalRemoveOld` (`ActionBarLayout.java:2461-2471`) garantizan `containerViewBack.setVisibility(View.INVISIBLE)` y `currentActionBar.clearStaleTitleAnimation()`.
- **Hallazgo P2:** ambos métodos ejecutan `currentActionBar.setVisibility(VISIBLE)` sin comprobar `if (!inActionMode)`. Si el usuario estuviera en `ActionMode` (`onActionModeStarted`, línea 3160) al finalizar una transición, podría mostrarse `currentActionBar` sobre la barra de `ActionMode`.

---

## 5. Auditoría del Listener de Wallpaper en `ActionBarLayout`

- `patataWallpaperListener` (`ActionBarLayout.java:3611-3620`) es una instancia `final`.
- Se registra en `onAttachedToWindow()` (`addListener`, que previene duplicados en `PatataHomeWallpaperManager`) y se elimina exactamente esa instancia en `onDetachedFromWindow()` (`removeListener`).
- Al destruirse o desanexarse la vista, no quedan referencias ni callbacks pendientes sobre Activities destruidas.
- Las invalidaciones (`currentActionBar.invalidate()`, `containerView.invalidate()`, `invalidate()`) no ejecutan `requestLayout()` ni generan bucles.

---

## 6. Auditoría de `TextInfoPrivacyCell` y `ShadowSectionCell`

- `TextInfoPrivacyCell.setBackgroundColor(int)` (`TextInfoPrivacyCell.java:230-238`) y `ShadowSectionCell.setBackgroundColor(int)` (`ShadowSectionCell.java:106-114`) solo convierten `color` a `Color.TRANSPARENT` cuando `PatataGlassConfig.isDesignLiquidGlass()` es `true` y `color == Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider)`.
- En modos **Blur** y **Solid**, `isDesignLiquidGlass()` es `false`, por lo que conservan su comportamiento original.
- `PrivacyControlActivity.java:2100-2102` y `SaveToGallerySettingsActivity.java` respetan la misma condición.
- **Observación P3:** si el usuario cambia `LIQUID_GLASS` → `SOLID` con `PrivacyControlActivity` ya abierta en el backstack, las celdas ya vinculadas no recuperan `windowBackgroundGray` hasta el siguiente `onBindViewHolder` o actualización de tema.

---

## 7. Auditoría de los Tres Submenús

- **`AutoDeleteMessagesActivity.java:186-191`**: las 5 opciones (`Off`, `After 1 day`, `After 1 week`, `After 1 month`, `Set Custom Time`) usan `Theme.createSelectorDrawable(..., Theme.RIPPLE_MASK_ALL)` en Liquid Glass y conservan `createSelectorWithBackgroundDrawable(windowBackgroundWhite, ...)` en Blur/Solid, manteniendo ripple y estados.
- **`FiltersSetupActivity.java:906-908`**: `FilterCell` usa `Color.TRANSPARENT` solo cuando `isDesignLiquidGlass()` es `true`, integrándose con `CONTENT_FROST`.
- **`SaveToGallerySettingsActivity.java:370-507`**: `UserCell`, `TextCell`, `HeaderCell`, `TextCheckCell`, `SeekBarView` container y `ShadowSectionCell` usan `Color.TRANSPARENT` (y omiten `greydivider_bottom`) únicamente en `isDesignLiquidGlass()`.

---

## 8. Aislamiento entre Liquid Glass, Blur y Solid

- Búsqueda global de `isDesignSolid` en `TMessagesProj/src/main/java`: **0** fugas restantes hacia código exclusivo de Liquid Glass.
- Los únicos usos restantes de `isDesignSolid()` están en `ContactsActivity.java:340` (`PatataLiquidGlassDrawable`, que internamente diferencia `isLiquid` e `isBlur`) y en las clases `blur3` (`BlurredBackgroundDrawableRenderNode`, `BlurredBackgroundColorProviderThemed`, `BlurredBackgroundProviderImpl`), que separan explícitamente los tres estilos.

---

## 9. Problemas Encontrados y Correcciones Recomendadas

| Severidad | Archivo | Descripción | Solución recomendada |
|---|---|---|---|
| **P2** | `ActionBarLayout.java` (`1356`, `2468`) | `currentActionBar.setVisibility(VISIBLE)` sin comprobar `!inActionMode` | Envolver con `if (!inActionMode)` |
| **P3** | `PrivacyControlActivity.java` / `SaveToGallerySettingsActivity.java` | Celdas ya vinculadas en backstack al cambiar `LIQUID_GLASS` → `SOLID` | Llamar a `notifyDataSetChanged()` en `DesignStyleListener` si se requiere transición en caliente sin reabrir |
| **P3** | `ActionBarLayout.java:3613` | `clearStaleTitleAnimation()` se llama en cada actualización de wallpaper | Inofensivo; no requiere cambio |

---

## 10. Matriz de Pruebas Físicas Pendientes (Galaxy S20 FE y Tab S10 FE)

| Escenario | Verificación estática | Prueba física |
|---|---|---|
| Abrir/cerrar submenús (`Auto-Delete`, `Chat Folders`, `Private Chats`) | Revisado | Pendiente |
| Abrir y cerrar rápidamente sin títulos superpuestos | Revisado | Pendiente |
| Quitar wallpaper y volver a `Contacts` sin título duplicado | Revisado | Pendiente |
| Submenús de Privacidad sin franjas oscuras (`TextInfoPrivacyCell`) | Revisado | Pendiente |
| Cambiar `LIQUID_GLASS` → `BLUR` → `SOLID` | Revisado | Pendiente |
| Cambiar tema claro/oscuro tras quitar wallpaper | Revisado | Pendiente |
| Pruebas en tablet (Tab S10 FE) | Revisado | Pendiente |
