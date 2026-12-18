# 10 — Changed Files

## 1. Clase nueva
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`

## 2. Archivos modificados
1. `TMessagesProj/src/main/java/org/telegram/ui/Components/liquidglass/LiquidGlassBar.java`
   - Separación explícita de `gestureOriginTab`, `targetTab`, `currentIndex`, `thumbSpring` y coordenadas de gesto; corrección del origen de la lente en pulsación larga y arrastre.
2. `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java`
   - Activado `scrimBlur3Factory.setLiquidGlassEffectAllowed(...)` y fondo Liquid Glass para `actionBar.createActionMode()`.
3. `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuItem.java`
   - Asegurado `subMenuFactory.setLiquidGlassEffectAllowed(...)` en `createPopupLayout()` y `setBlurredBackgroundFactory(...)`.
4. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`
   - Claves y getters/setters para `KEY_HOME_WALLPAPER_ENABLED`, `KEY_HOME_WALLPAPER_SCALE_MODE` y `KEY_HOME_WALLPAPER_DIM`.
5. `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
   - Controles de **Fondo de pantalla del inicio** en `SCREEN_APPEARANCE` y manejo de `onActivityResultFragment`.
6. `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`
   - Renderizado del fondo personalizado en `ContentView.onDraw` y en `iBlur3SourceGlass` / `iBlur3SourceGlassFrosted`, más listener `PatataHomeWallpaperManager.Listener`.
7. `TMessagesProj/src/main/res/values/strings.xml` y `TMessagesProj/src/main/res/values-es/strings.xml`
   - Cadenas localizadas EN/ES para el fondo de pantalla del inicio.
