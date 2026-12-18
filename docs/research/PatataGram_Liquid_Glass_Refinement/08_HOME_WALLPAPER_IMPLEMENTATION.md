# 08 — Home Wallpaper Implementation

## 1. Preferencias en `PatataConfig.java`
- `KEY_HOME_WALLPAPER_ENABLED` (boolean, por defecto `false`).
- `KEY_HOME_WALLPAPER_SCALE_MODE` (`HOME_WALLPAPER_MODE_FILL = 0`, `HOME_WALLPAPER_MODE_FIT = 1`).
- `KEY_HOME_WALLPAPER_DIM` (int `0..80`, por defecto `25`%).

## 2. Ajustes en `PatataSettingsActivity.java` (`SCREEN_APPEARANCE`)
- `ITEM_HOME_WALLPAPER_CHOOSE`: abre `ACTION_OPEN_DOCUMENT` y procesa el resultado en `onActivityResultFragment(...)`.
- `ITEM_HOME_WALLPAPER_MODE`: alterna entre **Rellenar (recortar)** y **Ajustar (imagen completa)**.
- `ITEM_HOME_WALLPAPER_DIM`: cicla el oscurecimiento (`0%`, `15%`, `25%`, `40%`, `60%`).
- `ITEM_HOME_WALLPAPER_RESET`: elimina la copia privada, limpia el bitmap y restablece el fondo predeterminado.

## 3. Renderizado y backdrop Liquid Glass en `DialogsActivity.java`
- `ContentView.onDraw(Canvas)` dibuja el fondo edge-to-edge detrás de `viewPages`.
- `iBlur3SourceGlassFrosted` y `iBlur3SourceGlass` dibujan el mismo fondo dentro de `renderNodeUpdateDisplayList` antes de `scrollableViewNoiseSuppressor.draw(...)`, de modo que `ActionBar`, `FragmentSearchField`, `filterTabsView`, `LiquidGlassBar` y menús emergentes refractan el fondo personalizado real sin recursión.
