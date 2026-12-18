# PatataGram — Sistema Global de Diseño Visual y Selector «Tipo de diseño»

## 1. Auditoría del sistema visual anterior

El proyecto presentaba configuración fragmentada (`ITEM_LIQUID_GLASS`, `ITEM_GLASS_PROFILE_FULL`, `ITEM_GLASS_PROFILE_FROST`, `ITEM_GLASS_PROFILE_TINT`, `ITEM_GLASS_DISPERSION` e `ITEM_GLASS_INTENSITY` en `PatataSettingsActivity.java`), además de separaciones visuales en el encabezado de Chats y recuadros sólidos (o simplemente atenuados al 20% de opacidad) en Contactos y Ajustes.

## 2. Causa de las líneas y separaciones de Chats

En `DialogsActivity.java` coexistían tres capas sobre el fondo global dibujado por `ContentView.onDraw`:
1. `topBubblesFadeView` (`DialogsActivityTopBubblesFadeView`), que pintaba un degradado blanco (`0xE8 -> 0x00`) en la parte superior.
2. `drawBlurRect(canvas, 0, blurBounds, actionBarDefaultPaint, true)` en `ContentView.dispatchDraw`.
3. `drawHeaderShadow` debajo del `ActionBar`, más la ausencia de `actionBar.setBackground(null)` explícito en el flujo principal.

**Solución:** Cuando `!isArchive() && !isCommunity() && PatataHomeWallpaperManager.getInstance().isWallpaperActive()`, `topBubblesFadeView` pasa a `View.GONE` (`alpha = 0f`), `actionBar` mantiene fondo transparente (`Color.TRANSPARENT` / `null`) y `drawBlurRect` + `drawHeaderShadow` se omiten en estado normal (`progressToActionMode == 0 && searchAnimationProgress == 0`), dejando una única superficie continua desde el borde superior de la pantalla.

## 3. Causa de los fondos sólidos en Contactos y Ajustes

`ContactsActivity.java` y `SettingsActivity.java` utilizaban `RecyclerListView.setSections(...)` dibujando rectángulos de color sólido (`Theme.key_windowBackgroundWhite`) con opacidad fija (`0.20f` en la iteración anterior). Tampoco debía reutilizarse `iBlur3SourceGlass` directamente porque `scrollableViewNoiseSuppressor` captura las propias filas de `listView`, lo que habría provocado recursión y distorsión de textos internos.

**Solución:** Se creó `PatataSectionGlassHelper` (`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java`), que mantiene `sectionGlassSource` y `sectionBlurSource` independientes registrando **únicamente** el fondo real detrás de la lista (fondo global o `windowBackgroundGray`) y un pool acotado (`MAX_POOL_SIZE = 16`) de `BlurredBackgroundDrawable` renderizados detrás de los textos, iconos y divisores nítidos.

## 4. Arquitectura del nuevo selector único

- **Configuración centralizada en `PatataConfig.java`:**
  - `DESIGN_LIQUID_GLASS = 0`
  - `DESIGN_BLUR = 1`
  - `DESIGN_SOLID = 2`
  - Preferencia `KEY_DESIGN_STYLE` con migración automática desde `KEY_GLASS_PROFILE` / `KEY_LIQUID_GLASS_ENABLED`.
  - Sistema de observadores `DesignStyleListener` (`addDesignStyleListener` / `removeDesignStyleListener`).
- **Sincronización en `PatataGlassConfig.java`:**
  - `isDesignLiquidGlass()`, `isDesignBlur()`, `isDesignSolid()`, `getSelectedProfile()`, `setSelectedProfile()`.
- **Interfaz unificada en `PatataSettingsActivity.java`:**
  - Eliminados todos los botones antiguos de perfiles, dispersión e intensidad; sustituidos por la única entrada `ITEM_DESIGN_STYLE` («Tipo de diseño»).

## 5. Funcionamiento de Liquid Glass, Blur y Color sólido

- **Liquid Glass (`DESIGN_LIQUID_GLASS`):** `LiquidGlassBar` usa el pipeline completo AGSL (`PANEL_LENS_HEIGHT_DP`, `PANEL_CHROMATIC`, `panelRim`, `thumbRim`), `BlurredBackgroundDrawableRenderNode` usa `LiquidGlassSurfaceEffect` + `LiquidGlassRimHighlight`, `BlurredBackgroundProviderImpl` usa alphas de cristal (`0.20f–0.36f`), y `PatataSectionGlassHelper` aplica refracción real en las secciones de Contactos y Ajustes.
- **Blur (`DESIGN_BLUR`):** `LiquidGlassBar` desactiva lente/refracción/rim y aplica desenfoque GPU real (`dp(20)`), `BlurredBackgroundDrawableRenderNode` omite `LiquidGlassSurfaceEffect` manteniendo el desenfoque de `blur3`, `BlurredBackgroundProviderImpl` usa `0.72f`, y `PatataSectionGlassHelper` usa `sectionBlurSource` (`setBlur(dp(20))`).
- **Color sólido (`DESIGN_SOLID`):** `LiquidGlassBar` usa color sólido del tema sin blur ni lente, `BlurredBackgroundDrawableRenderNode` y `BlurredBackgroundProviderImpl` (`1.0f`) dibujan colores opacos del tema, y `PatataSectionGlassHelper` delega en `RecyclerListView.drawBackgroundRect` con `alpha = 1.0f`.

## 6. Sistema de vista previa y persistencia

`PatataDesignStyleActivity.java` presenta las tres tarjetas (`Liquid Glass`, `Blur`, `Color sólido`) junto a `DesignPreviewView`, una vista previa interactiva en tiempo real que renderiza un encabezado, burbujas/elementos tras el cristal, tarjeta de contenido y barra inferior simulada utilizando `BlurredBackgroundSourceRenderNode` + `LiquidGlassSurfaceEffect` / `RenderEffect.createBlurEffect` / color sólido según la selección temporal.

- Pulsar **Aplicar** invoca `PatataConfig.setDesignStyle(selectedStyle)`, reconstruye las vistas y propaga el cambio sin reiniciar.
- Pulsar **Cancelar** descarta la selección temporal sin alterar la configuración guardada.

## 7. Inventario de componentes migrados

- Barra flotante (`LiquidGlassBar.java`, `MainTabsActivity.java`)
- Encabezado de Chats (`DialogsActivity.java`)
- Contactos (`ContactsActivity.java`, `PatataSectionGlassHelper.java`)
- Ajustes (`SettingsActivity.java`, `PatataSectionGlassHelper.java`)
- Pipeline `blur3` compartido (`BlurredBackgroundDrawableRenderNode.java`, `BlurredBackgroundProviderImpl.java`): cubre menús contextuales, menús de 3 puntos (`ActionBarMenuItem`, `ActionBarPopupWindow`), `ItemOptions`, barra de búsqueda, paneles inferiores, panel de emojis/stickers/GIF (`EmojiView`), barra de escritura y modo de selección en `ChatActivity`, Perfil (`ProfileActivity`) e Historial de llamadas (`CallLogActivity`).

## 8. Compatibilidad y ciclo de vida

- `LiquidGlassSurfaceEffect` requiere Android 13+ (API 33+); `RenderEffect.createBlurEffect` requiere Android 12+ (API 31+). En versiones anteriores, `PatataGlassConfig` degrada de forma segura a Color sólido.
- `PatataSectionGlassHelper.destroy()` limpia el pool de drawables en `onFragmentDestroy()`, y `DesignStyleListener` se desregistra en `onFragmentDestroy()` en `ContactsActivity`, `SettingsActivity` y `MainTabsActivity`.
- Compatible con One UI, Samsung DeX, temas Twilight/Cotton Candy, editor de fondos globales y fondos individuales de conversación.

## 9. Limitaciones y pruebas pendientes

- Compilación Gradle (`assembleAfatDebug` / `assembleAfatRelease`) no ejecutada por restricción de la tarea.
- Verificación visual en dispositivo físico (Samsung Galaxy S20 FE / Galaxy Tab S10 FE): comprobar continuidad exacta del encabezado de Chats, nitidez de textos en Contactos/Ajustes bajo `Liquid Glass` y `Blur`, y transición inmediata de `PatataDesignStyleActivity` al pulsar Aplicar.
