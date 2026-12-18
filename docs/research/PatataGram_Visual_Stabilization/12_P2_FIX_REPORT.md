# 12 — Informe de Corrección P2: `ActionBarLayout` (`inActionMode`)

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`

---

## 1. Descripción del Problema

En `docs/research/PatataGram_Visual_Stabilization/11_FINAL_REGRESSION_AUDIT.md`, el único hallazgo **P2** detectado señalaba que `ActionBarLayout.java` ejecutaba `currentActionBar.setVisibility(VISIBLE)` dentro de `onTransitionAnimationEnd` y `closeLastFragmentInternalRemoveOld` sin comprobar si `inActionMode` estaba activo.

## 2. Análisis de `inActionMode`

- `onActionModeStarted` (`ActionBarLayout.java:3169-3171`): oculta `currentActionBar` (`setVisibility(GONE)`) y marca `inActionMode = true`.
- `onActionModeFinished` (`ActionBarLayout.java:3177-3179`): restaura `currentActionBar.setVisibility(VISIBLE)` y marca `inActionMode = false`.
- Si una transición terminaba mientras `inActionMode == true`, restaurar `VISIBLE` incondicionalmente podía mostrar `currentActionBar` sobre la barra contextual de selección.

## 3. Ubicación de los Cambios y Solución

En `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`:
1. `onTransitionAnimationEnd` (líneas 1356-1361): envuelto `currentActionBar.setVisibility(VISIBLE)` en `if (!inActionMode)`.
2. `closeLastFragmentInternalRemoveOld` (líneas 2470-2475): envuelto `currentActionBar.setVisibility(VISIBLE)` en `if (!inActionMode)`.

Las transiciones normales (`!inActionMode`) siguen restaurando `VISIBLE` y ejecutando `clearStaleTitleAnimation()`, mientras que un `ActionMode` activo conserva su `GONE` hasta `onActionModeFinished`. Los dos hallazgos **P3** de `11_FINAL_REGRESSION_AUDIT.md` permanecen sin modificaciones.

## 4. Verificaciones

- Único archivo de producción modificado: `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`.
- `git diff --check`: código de salida `0` (sin errores de formato ni conflictos).
- No se ejecutó Gradle ni operaciones Git (`commit`, `push`, `merge`, `tag`).

## 5. Limitaciones

- Pendiente compilación manual y verificación física en dispositivo (Galaxy S20 FE / Tab S10 FE).
