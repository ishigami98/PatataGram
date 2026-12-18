# INFORME DE CORRECCIONES — AUDITORÍA LIQUID GLASS 1.2.4

**Fecha:** 2026-12-18  
**Proyecto:** PatataGram (base Telegram Android `13.0.2`)  
**Repositorio local:** `C:\Users\GRLL\Desktop\YulexGram`  
**Rama:** `yulexgram-dev`  
**Informe de referencia:** `docs/audits/AUDITORIA_INDEPENDIENTE_LIQUID_GLASS_1.2.4.md`

---

## 1. Resumen de las correcciones

Se aplicaron correcciones quirúrgicas exclusivamente sobre los **2 hallazgos P1** y los **3 hallazgos P2** priorizados tras la auditoría independiente, sin modificar `LiquidGlassBar` ni sus clases núcleo, sin ejecutar compilaciones y sin operaciones de Git destructivas ni de publicación.

| ID | Severidad | Archivo(s) principal(es) | Estado |
| :--- | :---: | :--- | :---: |
| `AUD-P1-001` | P1 | `ActionBarLayout.java` | **CORREGIDO** (requiere validación manual en dispositivo) |
| `AUD-P1-002` | P1 | `PatataHomeWallpaperManager.java`, `PatataSectionGlassHelper.java` | **CORREGIDO** (requiere validación manual en dispositivo) |
| `AUD-P2-001` | P2 | `RecyclerListView.java` | **CORREGIDO** |
| `AUD-P2-002` | P2 | `PatataSectionGlassHelper.java`, `AlertDialog.java`, `BottomSheet.java`, `PatataUpdateDialog.java`, `ChatAttachAlert.java` | **CORREGIDO** |
| `AUD-P2-003` | P2 | `PatataSectionGlassHelper.java` | **CORREGIDO** (requiere validación manual en DeX/multiventana) |

---

## 2. Estado de cada hallazgo P1

### `AUD-P1-001` — Restauración de `ActionBar` durante la navegación
- **Estado:** **CORREGIDO** *(validación manual pendiente en swipe-back y cierres rápidos)*.
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`
- **Explicación técnica:**
  - En `prepareForMoving()` (inicio del gesto swipe-back): tras re-adjuntar `lastFragment.actionBar` a `containerViewBack`, se restaura `lastFragment.actionBar.setVisibility(VISIBLE)` si `!inActionMode`. Si el usuario cancela el gesto, `onTransitionAnimationEnd()` vuelve a invocar `ensureOnlyTopActionBarVisible()`, ocultando de nuevo la `ActionBar` en segundo plano.
  - En `closeLastFragment()`: al asignar `currentActionBar = previousFragment.actionBar`, se restaura `currentActionBar.setVisibility(VISIBLE)` si `!inActionMode`, cubriendo tanto el cierre animado (`needAnimation == true`) como el cierre inmediato (`finishFragment(false)`).
  - En `bringToFront(int)` (que respalda también `showLastFragment()`): al activar `currentActionBar = previousFragment.actionBar`, se restaura su visibilidad (`!inActionMode`), se limpia `clearStaleTitleAnimation()` y se invoca `ensureOnlyTopActionBarVisible()`.
  - Al comprobar `actionBar != null && !inActionMode` fuera del bloque `shouldAddToContainer()`, la restauración funciona tanto para `ActionBar` añadidos al contenedor como para `ActionBar` embebidos en el `fragmentView`.

### `AUD-P1-002` — Precedencia de color de fallback sin wallpaper personalizado
- **Estado:** **CORREGIDO** *(validación manual pendiente en tema Día sin wallpaper)*.
- **Archivos:**
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
- **Explicación técnica:**
  - `PatataHomeWallpaperManager.createScreenAlignedDrawable(...)` ahora ofrece una sobrecarga con `fallbackColorKey` (`-1` por defecto) y aplica la precedencia correcta:
    1. Si `fallbackColorKey >= 0`, resuelve dinámicamente `Theme.getColor(fallbackColorKey, resourcesProvider)` (respondiendo a cambios Día/Noche).
    2. Si no hay clave pero `fallbackBgColor != 0`, conserva exactamente `fallbackBgColor`.
    3. Solo recurre a `Theme.key_windowBackgroundGray` cuando ambos son 0.
  - En `PatataSectionGlassHelper.propagateGlobalWallpaperIfEligible(...)`:
    - `shouldAlignActionBar` solo se activa cuando `PatataHomeWallpaperManager.getInstance().isWallpaperActive()` es verdadero (conservando intactas las cabeceras azules `actionBarDefault` cuando no existe wallpaper personalizado) y pasa `Theme.key_actionBarDefault` como clave de fallback cuando corresponde.
    - Para `fragmentView`, pasa `Theme.key_windowBackgroundWhite` o `Theme.key_windowBackgroundGray` según el color original del fragmento, evitando convertir pantallas blancas en grises sin wallpaper.

---

## 3. Estado de cada hallazgo P2

### `AUD-P2-001` — Lifecycle de `patataDefaultSectionHelper` en `RecyclerListView`
- **Estado:** **CORREGIDO**
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java`
- **Explicación técnica:**
  - Se extrajo la inicialización idempotente `ensurePatataDefaultSectionHelper()`, invocada tanto desde `setSections(int, float, boolean)` como desde `drawPatataSectionOrBackgroundRect(...)`.
  - Registra un único `OnAttachStateChangeListener` que añade `wpListener` y `styleListener` en `onViewAttachedToWindow` y los elimina junto con `patataDefaultSectionHelper.destroy()` en `onViewDetachedFromWindow`.
  - Si `isAttachedToWindow()` ya es `true` en el primer `drawPatataSectionOrBackgroundRect(...)` (caso de `GradientHeaderActivity` / `StarsIntroActivity`), registra ambos listeners de inmediato sin duplicados.

### `AUD-P2-002` — Limpieza completa de backdrop en `onDetachedFromWindow()` y `fallbackBg` dinámico en `ChatAttachAlert`
- **Estado:** **CORREGIDO**
- **Archivos:** `PatataSectionGlassHelper.java`, `AlertDialog.java`, `BottomSheet.java`, `PatataUpdateDialog.java`, `ChatAttachAlert.java`
- **Explicación técnica:**
  - Añadido `PatataSectionGlassHelper.unbindCrossWindowFrostedBackdrop(drawable)` para limpiar `setSourceView(null)`, `setPrimaryRecorder(null)` y `setHostView(null)`.
  - `AlertDialog`, `BottomSheet` y `PatataUpdateDialog` invocan ahora `unbindCrossWindowFrostedBackdrop(...)` en `onDetachedFromWindow()` / `onViewDetachedFromWindow()`, y revinculan limpiamente al volver a adjuntarse.
  - Añadida la interfaz ligera `PatataSectionGlassHelper.FallbackColorProvider` para `bindCrossWindowFrostedBackdrop(...)`.
  - En `ChatAttachAlert`, `patataAttachFallbackBg` se actualiza antes de cada `draw` (simple asignación `int`, sin asignaciones por frame), el recorder lee `() -> patataAttachFallbackBg` dinámicamente tras cambios de tema o pestaña, y un `OnAttachStateChangeListener` desvincula y revincula limpiamente entre aperturas reutilizadas por `ChatActivity`.

### `AUD-P2-003` — Coordenadas relativas a `rootView` en `bindCrossWindowFrostedBackdrop()`
- **Estado:** **CORREGIDO** *(validación manual pendiente en Samsung DeX / multiventana)*.
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
- **Explicación técnica:**
  - `bindCrossWindowFrostedBackdrop()` calcula ahora `refRoot` desde `sourceView.getRootView()` (con respaldo en `hostView.getRootView()`), obtiene sus dimensiones vivas `refW`/`refH` y resta `rootLoc[0]`/`rootLoc[1]` (`-(absLeft - rootX), -(absTop - rootY)`), eliminando la dependencia de `AndroidUtilities.displaySize` y de coordenadas absolutas cuando la ventana se redimensiona o se mueve en DeX o pantalla dividida.

---

## 4. Archivos modificados en esta fase

1. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`
3. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
4. `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java`
5. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java`
6. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java`
7. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataUpdateDialog.java`
8. `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlert.java`

---

## 5. Posibles riesgos residuales

- **`AUD-P2-004` (`ActionBar.java`) y `AUD-P2-005` (`PatataSectionGlassHelper.java`):** No estaban en el alcance de los 3 P2 priorizados de esta fase; permanecen documentados en la auditoría como mejoras no bloqueantes.
- **`UsersAlertBase.java` y `BottomSheetWithRecyclerListView.java`:** Sus instancias `patataUsersPanelGlass` / `patataSheetGlass` viven ligadas a diálogos de un solo uso (no reutilizados como `ChatAttachAlert`), pero podrían adoptar `unbindCrossWindowFrostedBackdrop` en una limpieza posterior.
- **Validación visual en GPU física:** La alineación exacta en Samsung DeX redimensionable y las transiciones swipe-back rápidas requieren confirmación en dispositivo tras compilar Debug manualmente.

---

## 6. Verificaciones estáticas realizadas

- `git branch --show-current`: `yulexgram-dev`.
- `git diff --check`: **OK (`exit code 0`)**.
- **Componentes protegidos sin cambios:** `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java`.
- **Sin capturas recursivas:** **0 ocurrencias** de `setSourceView(contentView)`.
- **Sin compilaciones, commits, push, tags ni cambios en `main`.**

---

## 7. Casos de prueba manual pendientes (compilación Debug manual)

1. Abrir múltiples pantallas consecutivas (`Settings → Privacy → Auto-Delete`) y probar: volver normal, swipe-back completo, swipe-back cancelado a mitad y cierre rápido consecutivo, verificando que siempre sea visible solo la `ActionBar` correcta.
2. Desactivar el wallpaper global con tema Día (azul) en Liquid Glass y en Blur; comprobar que `ActionBar` conserva su color azul y las pantallas blancas siguen blancas.
3. Activar el wallpaper global y comprobar alineación entre `ActionBar`, `fragmentView`, `StarsIntroActivity` y modales.
4. En un chat, alternar tema Día/Noche y abrir `ChatAttachAlert` varias veces; verificar que el panel inferior esmerilado actualiza su color de respaldo sin dejar blur en el área exterior superior.
5. Probar `AlertDialog` y `BottomSheet` en Samsung DeX / ventana redimensionable verificando la alineación del backdrop.
