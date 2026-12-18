# PatataGram — Unificación Absoluta del Motor Liquid Glass

## 1. Auditoría del motor original (`LiquidGlassBar`)

La barra flotante (`LiquidGlassBar` + `LiquidGlassLayer` + `LiquidGlassShaders` + `LiquidGlassRimHighlight`) define el estándar óptico único de PatataGram:
- **Vibrancy:** `ColorMatrixColorFilter` con saturación `1.5f` (`LiquidGlassLayer.getVibrancyFilter()`).
- **Blur base:** `0.0f` dp (`PANEL_BLUR_DP = 0.0f`).
- **Refracción y lente:** `REFRACTION_DISPERSION_SHADER` con `refractionHeight = dp(32.0f)`, `refractionAmount = -dp(26.0f)`, `depthEffect = 0.25f`, `chromaticAberration = 0.55f`.
- **Tinte de superficie neutro:** `dark ? Color.argb(25, 18, 18, 18) : Color.argb(25, 250, 250, 250)` (`TINT_ALPHA = 0.10f`).
- **Reflejo especular:** `LiquidGlassRimHighlight` (`1.0dp`, `Color.WHITE`, `ANGLE_RAD = 45°`, `falloff = 1.0f`, `BlendMode.PLUS`).

## 2. Diferencias entre el motor de la barra y las implementaciones anteriores

- `LiquidGlassSurfaceEffect` utilizaba 12 presets divergentes (`lensHeightDp` 18–28dp, `lensAmountDp` 18–24dp, `blurDp` 1.5–2.0dp en menús/diálogos, `intensity` variable y `rimAlpha` reducido).
- `BlurredBackgroundDrawableRenderNode` podía caer en el antiguo `LiquidGlassEffect` (`liquid_glass_shader.agsl`) o componer `backgroundColor` del tema encima de la refracción.

## 3. Origen del tono amarillento

El análisis de `LiquidGlassShaders.REFRACTION_DISPERSION_SHADER` confirmó que los pesos espectrales suman exactamente `(R=1.0, G=1.0, B=1.0)`. El tono amarillento/cálido provenía de `BlurredBackgroundProviderImpl`, que aplicaba `Theme.key_windowBackgroundWhite`, `Theme.key_chat_messagePanelBackground` y `Theme.key_chat_topPanelBackground` (colores crema/cálidos en temas claros) con alpha `0.20f–0.36f` (y hasta `0.85f` en `topPanelChatActivityTags`) sobre el resultado saturado por `Vibrancy 1.5f`.

**Solución:** En `DESIGN_LIQUID_GLASS`, `BlurredBackgroundProviderImpl` y `BlurredBackgroundDrawableRenderNode` utilizan exclusivamente `PatataLiquidGlassEngine.getNeutralSurfaceColor(isDark)` (`0.10f` neutro idéntico a `LiquidGlassBar`), preservando los colores reales del contenido subyacente.

## 4. Arquitectura unificada (`PatataLiquidGlassEngine`)

- `LiquidGlassLayer` fue refactorizado manteniendo 100% intacta a `LiquidGlassBar` para exponer `getVibrancyFilter()` y `buildEffect(w, h, rTL, rTR, rBR, rBL, params)`.
- `PatataLiquidGlassEngine` (`TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/PatataLiquidGlassEngine.java`) centraliza `SurfaceRenderer` (respaldado directamente por `LiquidGlassLayer` + `LiquidGlassShaders` + `LiquidGlassRimHighlight`) y `getNeutralSurfaceColor(isDark)`.
- `LiquidGlassSurfaceEffect` delega íntegramente en `PatataLiquidGlassEngine.SurfaceRenderer`.
- `BlurredBackgroundDrawableRenderNode` desactiva la ruta alternativa `LiquidGlassEffect` y enruta todo Liquid Glass a través de `PatataLiquidGlassEngine`.

## 5. Componentes migrados

- Barra flotante (`LiquidGlassBar`, `MainTabsActivity`)
- Encabezados, barras de herramientas y búsqueda (`DialogsActivity`, `ContactsActivity`, `CallLogActivity`, `SettingsActivity`, `ProfileActivity`, `FragmentSearchField`)
- Recuadros y secciones de Contactos y Ajustes (`PatataSectionGlassHelper` → `BlurredBackgroundDrawableViewFactory` → `PatataLiquidGlassEngine`)
- Chats (`ChatActivity`: barra de escritura, paneles superiores, modo de selección)
- Menús y ventanas emergentes (`ActionBarPopupWindow`, `ActionBarMenuItem`, `ItemOptions`, `BottomSheet`, `EmojiView`)
- Selector de diseño y vista previa (`PatataDesignStyleActivity`)

## 6. Captura del backdrop

- `LiquidGlassBar` continúa capturando su backdrop en vivo mediante `recordSource` sobre `viewPager`.
- Las superficies `blur3` usan `BlurredBackgroundSourceRenderNode` (`iBlur3SourceGlass`, `iBlur3SourceGlassFrosted`) y `BlurredBackgroundSourceBitmap` (`ActionBarMenuItem`), invalidándose ante scroll, cambios de tamaño y cambios de tema/fondo.
- `PatataSectionGlassHelper` graba únicamente el fondo real detrás de la lista (`sectionGlassSource` / `sectionBlurSource`), evitando capturar las propias celdas y textos internos.

## 7. Prueba de equivalencia

Se implementó `PatataGlassEquivalenceActivity` (`TMessagesProj/src/main/java/org/telegram/ui/PatataGlassEquivalenceActivity.java`), pantalla de diagnóstico interno **no accesible para usuarios finales**, que coloca un mismo backdrop de alto contraste y colores puros detrás de:
1. `LiquidGlassBar`
2. Tarjeta Liquid Glass
3. Panel Liquid Glass
4. Menú Liquid Glass (`ActionBarPopupWindowLayout`)

## 8. Compatibilidad y ciclo de vida

- `Liquid Glass` requiere Android 13+ (API 33+); `Blur` requiere Android 12+ (API 31+); `Color sólido` funciona en todas las versiones.
- Se conservan los tres estilos globales (`DESIGN_LIQUID_GLASS`, `DESIGN_BLUR`, `DESIGN_SOLID`), el selector de cuentas en Perfil, Samsung DeX, el editor de fondos globales, el actualizador y los temas Twilight y Cotton Candy.

## 9. Limitaciones y pruebas pendientes

- Compilación Gradle (`assembleAfatDebug` / `assembleAfatRelease`) pendiente de ejecución manual.
- Verificación visual en dispositivo físico (Galaxy S20 FE / Tab S10 FE): validar la equivalencia colorimétrica (ausencia de tono amarillento) sobre fotos y burbujas de chat, y probar los 3 estilos desde «Tipo de diseño».
