# AUDITORÍA TÉCNICA INDEPENDIENTE — PatataGram 1.2.4 (Estabilización Global de Liquid Glass y Fondos Esmerilados)

**Fecha:** 2026-12-18  
**Proyecto:** PatataGram (fork de Telegram Android `13.0.2`)  
**Repositorio local:** `C:\Users\GRLL\Desktop\YulexGram`  
**Rama auditada:** `yulexgram-dev` (cambios posteriores al commit `8e80de48f` / `v1.2.3`)  
**Tipo de auditoría:** Solo lectura / estática independiente (sin modificaciones de código ni compilación).

---

## 1. Resumen ejecutivo

Se realizó una auditoría técnica independiente sobre los **27 archivos modificados** (+618 / -92 líneas) en `yulexgram-dev` y los componentes base asociados del sistema global de Liquid Glass, fondos esmerilados, `ActionBar`, `BottomSheet`, diálogos modales, pantallas internas y actualizador integrado.

- **Integridad de componentes protegidos:** `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java` y `LiquidGlassRimHighlight.java` permanecen **100% intactos**.
- **Seguridad contra recursión:** se verificaron **0 llamadas** a `setSourceView(contentView)` en vistas hijas y **0 dependencias** de APIs privadas de Samsung.
- **Formato y compilación estática:** `git diff --check` finalizó con código `0`; no se detectaron errores de sintaxis ni símbolos inexistentes en los cambios auditados.
- **Hallazgos detectados:** **0 P0**, **2 P1**, **5 P2** y **3 P3**.

Debido a la existencia de **2 hallazgos P1 confirmados** (posible `ActionBar` invisible tras navegación de retorno en `ActionBarLayout.java` y sobrescritura de colores de tema `actionBarDefault`/`windowBackgroundWhite` cuando no hay wallpaper activo en `createScreenAlignedDrawable`), el veredicto de esta auditoría es **NO APROBADO** hasta aplicar sus correcciones quirúrgicas previas a la compilación manual.

---

## 2. Alcance de la auditoría

La revisión cubrió las siete áreas solicitadas:
- **A.** Sistema global de fondos y backdrop (`PatataHomeWallpaperManager`, `PatataSectionGlassHelper`, `PatataLiquidGlassDrawable`, `PatataLiquidGlassEngine`, `LiquidGlassBackdrop`, y verificación de no interferencia con `blur3` / `GlassEngine`).
- **B.** Lifecycle, memoria, listeners, bitmaps y concurrencia.
- **C.** `BottomSheet`, `BottomSheetWithRecyclerListView`, `ChatAttachAlert`, `UsersAlertBase`, `AlertDialog`, `NewContactBottomSheet` y `PatataUpdateDialog`.
- **D.** Separación entre los cuatro perfiles ópticos (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`) y modos Liquid Glass / Blur / Color sólido.
- **E.** `ActionBar`, `BaseFragment`, `ActionBarLayout` y protección de `LiquidGlassBar`.
- **F.** Pantallas internas (`PatataSettingsActivity`, `PatataDesignStyleActivity`, `QrActivity`, `PrivacySettingsActivity`, `SettingsActivity`, `ChatbotsActivity`, `DefaultThemesPreviewCell`, `CacheControlActivity`, `CachedMediaLayout`, `DataUsage2Activity`, `PremiumPreviewFragment`, `GradientHeaderActivity`, `RecyclerListView`, `GraySectionCell`).
- **G.** Actualizador integrado (`PatataUpdateDialog`, `PatataReleaseNotesParser`, `PatataSettingsActivity`).

*Nota metodológica:* Al estar prohibida la compilación y ejecución en dispositivo durante esta auditoría, el comportamiento visual en tiempo de ejecución, tiempos de frame y renderizado GPU por dispositivo se evaluaron estáticamente; los puntos que requieren confirmación física quedan listados en la Sección 12.

---

## 3. Archivos inspeccionados

### Modificados en el diff actual (27 archivos)
1. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
3. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataUpdateDialog.java`
4. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataReleaseNotesParser.java`
5. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java`
6. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`
7. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java`
8. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java`
9. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java`
10. `TMessagesProj/src/main/java/org/telegram/ui/Business/ChatbotsActivity.java`
11. `TMessagesProj/src/main/java/org/telegram/ui/CacheControlActivity.java`
12. `TMessagesProj/src/main/java/org/telegram/ui/CachedMediaLayout.java`
13. `TMessagesProj/src/main/java/org/telegram/ui/Cells/GraySectionCell.java`
14. `TMessagesProj/src/main/java/org/telegram/ui/Components/BottomSheetWithRecyclerListView.java`
15. `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlert.java`
16. `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java`
17. `TMessagesProj/src/main/java/org/telegram/ui/Components/UsersAlertBase.java`
18. `TMessagesProj/src/main/java/org/telegram/ui/DataUsage2Activity.java`
19. `TMessagesProj/src/main/java/org/telegram/ui/DefaultThemesPreviewCell.java`
20. `TMessagesProj/src/main/java/org/telegram/ui/GradientHeaderActivity.java`
21. `TMessagesProj/src/main/java/org/telegram/ui/NewContactBottomSheet.java`
22. `TMessagesProj/src/main/java/org/telegram/ui/PatataDesignStyleActivity.java`
23. `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
24. `TMessagesProj/src/main/java/org/telegram/ui/PremiumPreviewFragment.java`
25. `TMessagesProj/src/main/java/org/telegram/ui/PrivacySettingsActivity.java`
26. `TMessagesProj/src/main/java/org/telegram/ui/QrActivity.java`
27. `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java`

### Referencia y componentes protegidos verificados (sin modificar)
- `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java` (confirmados sin cambios en `git diff`).
- `PatataLiquidGlassDrawable.java`, `PatataLiquidGlassEngine.java`, `LiquidGlassBackdrop.java`, `MemberRequestsBottomSheet.java`.
- Directorio sin seguimiento: `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/` (excluido, sin referencias desde el resto del proyecto).

---

## 4. Arquitectura visual evaluada

La arquitectura actual se articula en tres capas bien separadas:
1. **Fondo global alineado a ventana (`PatataHomeWallpaperManager.createScreenAlignedDrawable`):** proyecta el wallpaper global sobre las dimensiones del `rootView` compensando el desplazamiento vertical `hostLoc[1] - rootLoc[1]`, evitando saltos entre `ActionBar` y `fragmentView`.
2. **Superficies esmeriladas en ventana (`PatataSectionGlassHelper` + `RecyclerListView.drawPatataSectionOrBackgroundRect`):** dibujan tarjetas `CONTENT_FROST` (`SETTINGS_PANEL`, `frostedBlurMode = true`) capturando el wallpaper global alineado a las coordenadas de la ventana raíz.
3. **Superficies esmeriladas entre ventanas (`PatataSectionGlassHelper.bindCrossWindowFrostedBackdrop`):** usadas por `AlertDialog`, `BottomSheet` (estándar), `BottomSheetWithRecyclerListView`, `ChatAttachAlert`, `UsersAlertBase` y `PatataUpdateDialog` para dibujar primero el fondo base/wallpaper y después capturar la vista del fragmento activo si está en otra ventana y no es ancestro ni descendiente.

---

## 5. Hallazgos clasificados por severidad

### Resumen de hallazgos
| Severidad | Cantidad | Identificadores |
| :--- | :---: | :--- |
| **P0 — Crítico** | 0 | — |
| **P1 — Alto** | 2 | `AUD-P1-001`, `AUD-P1-002` |
| **P2 — Medio** | 5 | `AUD-P2-001`, `AUD-P2-002`, `AUD-P2-003`, `AUD-P2-004`, `AUD-P2-005` |
| **P3 — Bajo** | 3 | `AUD-P3-001`, `AUD-P3-002`, `AUD-P3-003` |

---

### Hallazgos P1 (Alto)

#### `AUD-P1-001` — `ActionBar` del fragmento anterior queda invisible durante swipe-back y permanentemente tras `bringToFront()` / cierre sin animación
- **Severidad:** P1 — Alto
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java`
- **Método / componente:** `ensureOnlyTopActionBarVisible()`, `bringToFront(int)` (~líneas 2810–2825), `closeLastFragment(boolean)` (~líneas 2631–2656)
- **Descripción:** `ensureOnlyTopActionBarVisible()` establece `bgFrag.actionBar.setVisibility(INVISIBLE)` para todos los fragmentos de `fragmentsStack` por debajo del superior. Sin embargo, al regresar a un fragmento anterior mediante `bringToFront()` / `showLastFragment()` o `finishFragment(false)`, ningún código vuelve a establecer `previousFragment.actionBar.setVisibility(VISIBLE)`. Asimismo, durante un cierre animado o gesto swipe-back, la `ActionBar` entrante permanece `INVISIBLE` hasta finalizar `onTransitionAnimationEnd()`.
- **Causa técnica:** El ocultamiento se aplica en `onTransitionAnimationEnd()` y `closeLastFragmentInternalRemoveOld()`, pero falta la restauración simétrica al reinsertar `previousFragment.actionBar` en `containerView` / `containerViewBack`.
- **Escenario que lo provoca:** Abrir una subpantalla desde Ajustes (p. ej. `Settings → Privacy`), y luego volver con `finishFragment(false)` o hacer gesto de deslizamiento hacia atrás.
- **Consecuencia:** Desaparición temporal de la `ActionBar` durante el gesto de volver, o desaparición permanente hasta la siguiente transición en cierres sin animación (`showLastFragment()` / `finishFragment(false)`).
- **Solución recomendada:** Restaurar `previousFragment.actionBar.setVisibility(VISIBLE)` (si `!inActionMode`) justo al re-adjuntar `previousFragment.actionBar` en `prepareForMoving()`, `closeLastFragment()` y `bringToFront()`, además de invocar `ensureOnlyTopActionBarVisible()` al final de `bringToFront()`.
- **Riesgo de la solución:** Bajo; al respetar `!inActionMode`, conserva el modo contextual.

#### `AUD-P1-002` — Sobrescritura de colores originales (`actionBarDefault` y `windowBackgroundWhite`) cuando no existe wallpaper personalizado
- **Severidad:** P1 — Alto
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java` y `PatataSectionGlassHelper.java`
- **Método / componente:** `createScreenAlignedDrawable()` (líneas 625–628) y `propagateGlobalWallpaperIfEligible()` (líneas 404–418)
- **Descripción:** `createScreenAlignedDrawable()` calcula `dynamicBg = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider)` y usa `dynamicBg != 0 ? dynamicBg : fallbackBgColor`. Como `Theme.key_windowBackgroundGray` siempre devuelve un color opaco distinto de 0, el parámetro `fallbackBgColor` es ignorado siempre. Cuando el usuario **no tiene wallpaper personalizado** pero está en modo Liquid Glass o Blur (especialmente en tema claro/azul de Telegram), `propagateGlobalWallpaperIfEligible()` reemplaza `ActionBar`s con color `Theme.key_actionBarDefault` y pantallas con `Theme.key_windowBackgroundWhite` por `windowBackgroundGray`.
- **Causa técnica:** `createScreenAlignedDrawable()` asume que el color de respaldo de cualquier vista es `Theme.key_windowBackgroundGray`, en lugar de respetar `fallbackBgColor` cuando `isWallpaperActive()` es `false`.
- **Escenario que lo provoca:** Desactivar el wallpaper global personalizado con el tema claro (Day / Blue) en modo Liquid Glass o Blur y abrir pantallas internas (`ChangeUsernameActivity`, `StickersActivity`, `DataUsage2Activity`, etc.).
- **Consecuencia:** Regresión visual en el tema predeterminado de Telegram: cabeceras azules pierden su color y pantallas blancas cambian a gris.
- **Solución recomendada:** En `createScreenAlignedDrawable()`, usar `fallbackBgColor` cuando `fallbackBgColor != 0` (y solo recurrir a `windowBackgroundGray` si `fallbackBgColor == 0`), o aceptar un `fallbackColorKey` opcional para que responda dinámicamente a cambios de tema respetando el color original de cada vista (`actionBarDefault`, `windowBackgroundWhite` o `windowBackgroundGray`). Además, en `propagateGlobalWallpaperIfEligible()`, no sobrescribir `ab` con un drawable de wallpaper si `!isWallpaperActive()`.
- **Riesgo de la solución:** Bajo; restaura exactamente los colores nativos de Telegram cuando no hay wallpaper activo sin afectar al modo con wallpaper.

---

### Hallazgos P2 (Medio)

#### `AUD-P2-001` — `patataDefaultSectionHelper` sin listeners ni `destroy()` al usarse vía `drawPatataSectionOrBackgroundRect()`
- **Severidad:** P2 — Medio
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java`
- **Método / componente:** `drawPatataSectionOrBackgroundRect()` (líneas 3331–3336)
- **Descripción:** Cuando un consumidor pasa directamente `listView::drawPatataSectionOrBackgroundRect` (como `GradientHeaderActivity` / `StarsIntroActivity`), `patataDefaultSectionHelper` se instancia de forma perezosa sin registrar `OnAttachStateChangeListener` (`wpListener`, `styleListener`, `destroy()`).
- **Causa técnica:** El registro de listeners solo existe dentro de `setSections(int, float, boolean)` y no fue extraído a un método común `ensurePatataDefaultSectionHelper()`.
- **Escenario que lo provoca:** Cambiar el wallpaper o estilo visual mientras `StarsIntroActivity` está en la pila o abrir/cerrar repetidamente pantallas basadas en `GradientHeaderActivity`.
- **Consecuencia:** Caché de `RenderNode`/drawables obsoleta al cambiar de estilo y ausencia de llamada a `destroy()` al desacoplarse de la ventana.
- **Solución recomendada:** Extraer la inicialización + registro de `OnAttachStateChangeListener` a un método privado `ensurePatataDefaultSectionHelper()` llamado tanto desde `setSections(...)` como desde `drawPatataSectionOrBackgroundRect(...)`.
- **Riesgo de la solución:** Muy bajo.

#### `AUD-P2-002` — Limpieza incompleta de `primaryRecorder` al desacoplar y `fallbackBg` estático en `BottomSheet` reutilizables
- **Severidad:** P2 — Medio
- **Archivo:** `AlertDialog.java`, `BottomSheet.java`, `PatataUpdateDialog.java`, `ChatAttachAlert.java`, `UsersAlertBase.java`, `BottomSheetWithRecyclerListView.java`
- **Método / componente:** `onDetachedFromWindow()`, `drawPatataAttachPanelGlass()`, `patataUsersPanelGlass`, `patataSheetGlass`
- **Descripción:** `bindCrossWindowFrostedBackdrop()` registra un `primaryRecorder` en `LiquidGlassBackdrop` (no `sourceView`). En `onDetachedFromWindow()`, `AlertDialog`, `BottomSheet` y `PatataUpdateDialog` solo llaman a `setSourceView(null)`, dejando `primaryRecorder` y `hostViewRef` activos. Adicionalmente, `ChatAttachAlert` (que `ChatActivity` reutiliza entre aperturas y cambios de tema) captura `fallbackBg` una sola vez en la creación perezosa de `patataAttachPanelGlass`.
- **Causa técnica:** Desajuste entre la API de registro (`setPrimaryRecorder`) y la de limpieza (`setSourceView(null)`), más captura inmutable del `int fallbackBg` en la lambda.
- **Escenario que lo provoca:** Cambiar de tema Día/Noche dentro de un chat y volver a abrir el selector de adjuntos (`ChatAttachAlert`), o mantener referencias a diálogos cerrados.
- **Consecuencia:** Color de respaldo desactualizado en `ChatAttachAlert` tras cambio de tema y retención innecesaria de lambdas tras `onDetachedFromWindow()`.
- **Solución recomendada:** Limpiar `setPrimaryRecorder(null)` y `setHostView(null)` en `onDetachedFromWindow()`, y permitir actualizar `fallbackColor` dinámicamente (o leer `getThemedColor(...)` dentro del recorder) en `ChatAttachAlert` / `UsersAlertBase`.
- **Riesgo de la solución:** Bajo.

#### `AUD-P2-003` — Desalineación potencial del wallpaper de respaldo en `bindCrossWindowFrostedBackdrop` en DeX / multi-ventana
- **Severidad:** P2 — Medio
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
- **Método / componente:** `bindCrossWindowFrostedBackdrop()` (líneas 331–342)
- **Descripción:** Para dibujar el wallpaper de respaldo, el método usa `AndroidUtilities.displaySize.x/y` y traduce por `(-absLeft, -absTop)` en coordenadas absolutas de pantalla, mientras que `createScreenAlignedDrawable` usa `root.getWidth()/getHeight()` y desplazamiento relativo a `rootLoc`.
- **Causa técnica:** `displaySize.y` puede excluir la barra de navegación y diferir del tamaño de la ventana en Samsung DeX o pantalla dividida.
- **Escenario que lo provoca:** Abrir un `AlertDialog` o `BottomSheet` en modo Samsung DeX (ventana flotante) o pantalla dividida cuando `sourceView` es `null`.
- **Consecuencia:** Ligero desfase vertical o diferencia de escala del wallpaper esmerilado bajo el modal.
- **Solución recomendada:** Resolver `root = sourceView != null ? sourceView.getRootView() : hostView.getRootView()` para obtener `refW/refH` y restar `rootLoc[0]/rootLoc[1]` igual que en `createScreenAlignedDrawable()`.
- **Riesgo de la solución:** Bajo.

#### `AUD-P2-004` — Rama condicional redundante y asignación repetida de Drawable en `ActionBar.adaptive_updateColor()`
- **Severidad:** P2 — Medio
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java`
- **Método / componente:** `adaptive_updateColor()` (líneas 2467–2474)
- **Descripción:** Ambas ramas `if (shouldAddToContainer())` y `else` ejecutan exactamente el mismo código y crean un nuevo `Drawable` en cada llamada a `adaptive_updateColor()`.
- **Causa técnica:** Refactorización incompleta al unificar ambos casos hacia `createScreenAlignedDrawable()`.
- **Escenario que lo provoca:** Eventos frecuentes de actualización adaptativa durante el scroll o cambios de tema.
- **Consecuencia:** Código duplicado y asignaciones innecesarias de objetos `Drawable` en el hilo UI.
- **Solución recomendada:** Eliminar el `if/else` redundante y cachear o reutilizar el drawable screen-aligned ya asignado en `ActionBar`.
- **Riesgo de la solución:** Muy bajo.

#### `AUD-P2-005` — `ActionBar` sin invalidación automática al cambiar wallpaper si `fragmentView` no entra en `PROPAGATED_VIEWS`
- **Severidad:** P2 — Medio
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`
- **Método / componente:** `propagateGlobalWallpaperIfEligible()` (líneas 404–440)
- **Descripción:** Si un fragmento tiene un `fragmentView` cuyo fondo no es `ColorDrawable` (o ya tiene otro drawable), el método alinea `ab` en las líneas 411–419 pero retorna en la línea 424 sin registrar `wpListener` para invalidar `ab` cuando cambia el wallpaper.
- **Causa técnica:** El registro de `wpListener` está condicionado al bloque de `fragmentView` y no al de `ab`.
- **Escenario que lo provoca:** Cambiar el wallpaper global mientras un fragmento con `fragmentView` personalizado permanece en la pila de navegación.
- **Consecuencia:** La `ActionBar` puede conservar una imagen anterior hasta el siguiente `invalidate()` o reanudación.
- **Solución recomendada:** Invalidar `ab` a través de `ActionBarLayout.patataWallpaperListener` (ya existente para `currentActionBar`) o registrar un listener ligero en `ab` al aplicarle el drawable.
- **Riesgo de la solución:** Bajo.

---

### Hallazgos P3 (Bajo)

#### `AUD-P3-001` — Parámetro `codeBgColor` no utilizado en `PatataReleaseNotesParser.parseHtmlNotes()`
- **Severidad:** P3 — Bajo
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataReleaseNotesParser.java`
- **Método / componente:** `parseHtmlNotes()` (líneas 133–195)
- **Descripción:** En modo HTML, los bloques `<code>` se renderizan en monoespaciado vía `Html.fromHtml`, sin aplicar `BackgroundColorSpan(codeBgColor)` como en el parser Markdown.
- **Causa técnica:** `Html.fromHtml` genera `TypefaceSpan("monospace")` sin span de fondo.
- **Solución recomendada:** Opcionalmente aplicar `BackgroundColorSpan(codeBgColor)` a los `TypefaceSpan("monospace")` resultantes o retirar el parámetro sin uso.
- **Riesgo de la solución:** Nulo.

#### `AUD-P3-002` — Llamada explícita a `Bitmap.recycle()` en `PatataHomeWallpaperManager.resetWallpaper()`
- **Severidad:** P3 — Bajo
- **Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`
- **Método / componente:** `resetWallpaper()` (líneas 355–363)
- **Descripción:** Aunque `resetWallpaper()` postea `old.recycle()` al hilo UI tras `notifyListeners()`, si un `RenderNode` de hardware aún referencia ese bitmap en el frame en curso antes de su flush en RenderThread, una llamada explícita a `recycle()` es menos segura que delegar la liberación al GC (en Android 8+ los bitmaps se gestionan con `NativeAllocationRegistry`).
- **Solución recomendada:** Evitar `recycle()` explícito sobre bitmaps que puedan haber sido dibujados en `RenderNode` de hardware en el mismo frame (o solo reciclar bitmaps intermedios temporales nunca expuestos a vistas).
- **Riesgo de la solución:** Muy bajo.

#### `AUD-P3-003` — Advertencias LF/CRLF y directorio experimental `soundstickers/` sin seguimiento
- **Severidad:** P3 — Bajo
- **Archivo:** 7 archivos con finales de línea LF en entorno Windows y carpeta untracked `soundstickers/`.
- **Descripción:** `git diff` muestra avisos de conversión LF→CRLF en 7 archivos; `soundstickers/` sigue fuera de seguimiento (correcto para 1.2.4 si continúa experimental).
- **Solución recomendada:** Mantener `soundstickers/` excluido en commits de 1.2.4 y normalizar finales de línea si se configura `.gitattributes`.

---

## 6. Análisis de lifecycle y memoria

- **Listeners en `PatataHomeWallpaperManager`:** Utiliza `CopyOnWriteArrayList<Listener>` con prevención de duplicados (`if (!listeners.contains(listener))`) y `wallpaperGeneration` `volatile` para descartar decodificaciones obsoletas.
- **`RecyclerListView`:** En `setSections(int, float, boolean)`, `wpListener` y `styleListener` se añaden en `onViewAttachedToWindow` y se eliminan en `onViewDetachedFromWindow` junto con `patataDefaultSectionHelper.destroy()`. Falta cubrir la ruta directa `drawPatataSectionOrBackgroundRect` (`AUD-P2-001`).
- **`ActionBarLayout`:** `patataWallpaperListener` se registra en `onAttachedToWindow()` y se elimina en `onDetachedFromWindow()` sin duplicados.
- **`PatataSectionGlassHelper.PROPAGATED_VIEWS`:** Usa `WeakHashMap<View, Boolean>`, evitando retener vistas destruidas en memoria; todas las llamadas actuales ocurren en el hilo principal (`BaseFragment.onResume()` / `onBecomeFullyVisible()`).
- **`PatataUpdateDialog` / `PatataSettingsActivity`:** `onStart`/`onStop` registran y eliminan correctamente `PatataUpdateManager.Listener`, `imageLoadCancelFlag` cancela descargas de imagen promocional y `onFragmentDestroy()` cierra `activeUpdateDialog`.
- **Pendiente de limpieza:** Limpiar `setPrimaryRecorder(null)` y `setHostView(null)` en `onDetachedFromWindow()` de modales (`AUD-P2-002`).

---

## 7. Análisis de backdrop y alineación

- **`createScreenAlignedDrawable()`:** Alineación vertical (`hostLoc[1] - rootLoc[1]`) con dimensiones de `rootView` (`refW`, `refH`) y `translateX = 0` para que `ActionBar` y `fragmentView` se desplacen juntos durante transiciones horizontales sin desfases ni saltos.
- **`PatataSectionGlassHelper.drawSection()`:** Ahora calcula `offsetY = (listLoc[1] - rootLoc[1]) + rect.top` y `captureW/captureH` con `rootView`, igualando exactamente la matriz del wallpaper global.
- **`bindCrossWindowFrostedBackdrop()`:** Suma `drawable.getBounds().left/top` al offset de pantalla (`absLeft`, `absTop`), corrigiendo el desfase vertical en `ChatAttachAlert`, `UsersAlertBase`, `BottomSheetWithRecyclerListView` y `AlertDialog`. Mantiene un pequeño riesgo de escala/offset en modo DeX/multi-ventana cuando `sourceView == null` (`AUD-P2-003`).
- **Prevención de recursión:** `resolveSafeCrossWindowBackdropSource()` comprueba `fragView != hostView`, `!isDescendantOf(hostView, fragView)` y `!isDescendantOf(fragView, hostView)`. `LiquidGlassBackdrop` además protege con `recordingInProgress`. No se detectaron capturas recursivas.

---

## 8. Análisis de ventanas modales

| Componente | Área exterior | Panel / contenido | Esquinas / recorte | Estado |
| :--- | :--- | :--- | :--- | :--- |
| `BottomSheet` (estándar `WRAP_CONTENT`) | Transparente / dim nativo | `BOTTOM_SHEET` (`CONTENT_FROST`), `frostedBlurMode = true` | `16dp` superior, `shadowEnabled = false` | Correcto (`containerView.getBackground() == shadowDrawable`) |
| `NewContactBottomSheet` | Transparente / dim nativo | Heredado de `BottomSheet` con `bindCrossWindowFrostedBackdrop` | `16dp` superior | Correcto (bloque muerto retirado) |
| `BottomSheetWithRecyclerListView` | Transparente | `patataSheetGlass` en bounds de `shadowDrawable`; `actionBar` interno transparente | `16dp` superior | Correcto (ver `AUD-P2-002`) |
| `ChatAttachAlert` | Transparente (sin blur estático) | `drawPatataAttachPanelGlass()` solo en `panelTop..panelBottom` | `18dp * rad` | Correcto (ver `AUD-P2-002` en cambio de tema) |
| `UsersAlertBase` (`MemberRequestsBottomSheet`) | Transparente (sin blur estático) | `patataUsersPanelGlass` solo en `panelTop..height` | `16dp * radProgress` | Correcto (sin doble capa negra) |
| `AlertDialog` | Transparente / dim nativo | `patataDialogGlass` (`DIALOG` / `FROSTED_CHROME`), `drawBackground = true` | `20dp` + `clipToOutline = true`, `shadowEnabled = false` | Correcto |
| `PatataUpdateDialog` | Dim propio `rootBackdrop` | `cardGlass` (`DIALOG`), `decorView` limpio, `elevation = 0f` | `22dp` + `clipToOutline = true`, `shadowEnabled = false` | Correcto |

---

## 9. Análisis de perfiles visuales

- **`FOCAL_LENS` (`LiquidGlassBar`):** Intacto; no modificado ni mezclado con superficies de contenido.
- **`FLOATING_CONTROL`:** Preservado en controles flotantes (`INPUT`, `INPUT_BAR`, `TOOLBAR`).
- **`FROSTED_CHROME`:** Usado en `AlertDialog` y `PatataUpdateDialog` (`SurfacePreset.DIALOG`, `frostedBlurMode = true`, sin refracción de lente).
- **`CONTENT_FROST`:** Usado en `RecyclerListView` (`SETTINGS_PANEL`), `BottomSheet` / `BottomSheetWithRecyclerListView` / `ChatAttachAlert` / `UsersAlertBase` / `QrActivity` (`BOTTOM_SHEET`), y `PremiumPreviewFragment.tierListView` (`SETTINGS_PANEL`), todos con `frostedBlurMode = true` (sin distorsión óptica sobre textos ni listas).
- **Separación Liquid Glass vs Blur vs Solid:** En los componentes auditados se respeta `DESIGN_SOLID` (vuelve a fondos sólidos originales) y tanto `DESIGN_LIQUID_GLASS` como `DESIGN_BLUR` reciben blur esmerilado real en API 31+.

---

## 10. Análisis de compatibilidad

- **API 31–32 (Android 12/12L):** `PatataLiquidGlassDrawable` usa `RenderEffect.createBlurEffect` (`isBlur = true`) en lugar de `RuntimeShader` (que requiere API 33), degradando limpiamente a blur esmerilado.
- **API 33+ (Android 13–16):** `LiquidGlassLayer` activa `RenderEffect` completo + `RuntimeShader` solo cuando `lensHeightPx > 0`, manteniendo blur puro en `frostedBlurMode = true`.
- **API < 31:** `PatataLiquidGlassDrawable` cae a color sólido opaco con esquinas redondeadas; `PatataReleaseNotesParser` usa `Html.fromHtml(sanitized)` en API < 24 y `FROM_HTML_MODE_COMPACT` en API 24+.
- **APIs propietarias Samsung:** Ninguna dependencia introducida.
- **DeX / Multi-ventana:** Compatible, con observación menor `AUD-P2-003`.

---

## 11. Riesgos de regresión

1. **Alto (`AUD-P1-001`):** `ActionBar` ausente durante el gesto swipe-back o invisible tras `showLastFragment()` / `finishFragment(false)` en `ActionBarLayout`.
2. **Alto (`AUD-P1-002`):** Pérdida del color original `actionBarDefault` (azul en tema Día) y `windowBackgroundWhite` cuando el usuario desactiva el wallpaper global en modo Liquid Glass o Blur.
3. **Medio (`AUD-P2-002`):** Color de respaldo obsoleto en `ChatAttachAlert` si el usuario alterna tema Día/Noche dentro de un chat sin recrear la actividad.
4. **Medio (`AUD-P2-001`):** Tarjetas de `StarsIntroActivity` (`GradientHeaderActivity`) sin invalidar al cambiar wallpaper o estilo visual en caliente.
5. **Medio (`AUD-P2-003`):** Ligero desfase del wallpaper de respaldo en diálogos/sheets bajo Samsung DeX en ventana flotante.

---

## 12. Pruebas manuales recomendadas (tras corregir los P1)

1. **Navegación y `ActionBar`:** Abrir `Ajustes → Privacidad → Auto-Delete`, hacer gesto swipe-back lento verificando que el `ActionBar` entrante sea visible durante todo el deslizamiento y que no haya títulos superpuestos.
2. **Sin wallpaper + Tema Día (azul):** Desactivar el wallpaper global en modo Liquid Glass y en modo Blur; comprobar que `ActionBar` conserve su color azul nativo y las pantallas blancas no se vuelvan grises.
3. **Con wallpaper global:** Verificar continuidad exacta entre `ActionBar` y contenido en `Username`, `Chat Automation`, `Stickers and Emoji`, `Notifications`, `Data Usage`, `Storage Usage`, `Design Style` y `Telegram Stars`.
4. **Modales y BottomSheets:**
   - `ChatAttachAlert` y `Join Requests`: confirmar chat real nítido y visible en el área exterior superior, y cristal esmerilado solo en el panel inferior.
   - `NewContactBottomSheet`, `Birthday`, `Passkeys`, `Send a Gift` y todos los `AlertDialog`: confirmar blur esmerilado legible y esquinas recortadas sin caja cuadrada.
5. **`QrActivity`:** Confirmar wallpaper global de fondo, panel inferior esmerilado y tarjeta QR completamente blanca y escaneable.
6. **Actualizador in-app:** Verificar diálogo sin esquinas cuadradas, notas HTML renderizadas limpiamente (sin etiquetas crudas) y ausencia de parpadeo en `PatataSettingsActivity` durante la descarga.
7. **Cambio de estilo en vivo:** Alternar `Liquid Glass ↔ Blur ↔ Color sólido` y tema `Día ↔ Noche`, verificando que `ChatAttachAlert`, `StarsIntroActivity` y `LiquidGlassBar` respondan correctamente.

---

## 13. Archivos que requieren corrección

### Obligatorios antes de compilar (P1)
1. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` (`AUD-P1-001`)
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java` (`AUD-P1-002`)
3. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java` (`AUD-P1-002`, más `AUD-P2-003`, `AUD-P2-005`)

### Recomendados en la misma pasada (P2)
4. `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` (`AUD-P2-001`)
5. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java` (`AUD-P2-004`)
6. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java`, `BottomSheet.java`, `ChatAttachAlert.java`, `PatataUpdateDialog.java` (`AUD-P2-002`)

---

## 14. Veredicto final

# **NO APROBADO**

**Justificación:** Aunque la arquitectura general está bien encaminada (0 P0, `LiquidGlassBar` intacto, sin capturas recursivas y corrección sólida del backdrop exterior de `ChatAttachAlert`/`UsersAlertBase`), existen **2 hallazgos P1 confirmados** (`AUD-P1-001` en `ActionBarLayout.java` y `AUD-P1-002` en `PatataHomeWallpaperManager.java` / `PatataSectionGlassHelper.java`) que afectan directamente a la visibilidad del `ActionBar` al navegar hacia atrás y a la fidelidad de colores del tema predeterminado sin wallpaper. Ambos deben corregirse antes de pasar a compilación manual y pruebas en dispositivo.
