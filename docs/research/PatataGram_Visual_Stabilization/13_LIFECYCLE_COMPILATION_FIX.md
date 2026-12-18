# 13 — Corrección de Compilación: Métodos Duplicados en `ActionBarLayout`

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`

---

## 1. Causa del Error

La compilación Release (`:TMessagesProj:compileReleaseJavaWithJavac`) falló porque `ActionBarLayout.java` ya definía `onAttachedToWindow()` (línea 3414) y `onDetachedFromWindow()` (línea 3420), y se añadieron una segunda declaración de `onAttachedToWindow()` (línea 3627) y otra de `onDetachedFromWindow()` (línea 3633) al final de la clase para registrar/eliminar `patataWallpaperListener`.

## 2. Implementaciones Encontradas e Integración

- **Originales (`ActionBarLayout.java:3413-3423`):**
  - `onAttachedToWindow()`: `super.onAttachedToWindow(); attached = true;`
  - `onDetachedFromWindow()`: `super.onDetachedFromWindow(); attached = false;`
- **Integración realizada:**
  - En `onAttachedToWindow()` (única declaración): conserva `super.onAttachedToWindow()`, `attached = true;` y añade `PatataHomeWallpaperManager.getInstance().addListener(patataWallpaperListener)`.
  - En `onDetachedFromWindow()` (única declaración): ejecuta `PatataHomeWallpaperManager.getInstance().removeListener(patataWallpaperListener)`, `super.onDetachedFromWindow()` y `attached = false;`.
  - Eliminadas las declaraciones duplicadas al final de `ActionBarLayout.java`, conservando `patataWallpaperListener`.

## 3. Protección del Ciclo de Vida

- `patataWallpaperListener` es una instancia `final` única por `ActionBarLayout`.
- `PatataHomeWallpaperManager.addListener` comprueba `!listeners.contains(listener)` evitando registros duplicados; `removeListener` elimina exactamente esa instancia al desanexar la vista.

## 4. Verificaciones y Limitaciones

- Confirmada una única declaración de `onAttachedToWindow()` y una única declaración de `onDetachedFromWindow()` en `ActionBarLayout.java`.
- Único archivo de producción modificado: `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`.
- `git diff --check` ejecutado tras la edición (código `0`).
- No se ejecutó Gradle; la compilación Release queda pendiente de ejecución manual por el usuario.
