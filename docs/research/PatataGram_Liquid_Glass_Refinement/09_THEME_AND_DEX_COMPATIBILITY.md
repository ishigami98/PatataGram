# 09 — Theme and DeX Compatibility

## 1. Convivencia con temas
- `KEY_HOME_WALLPAPER_ENABLED` y la imagen en `filesDir` son independientes de `Theme.getCurrentTheme()`, por lo que el fondo personalizado persiste al alternar entre Modo Claro, Oscuro, **Twilight**, **Cotton Candy** y **Material You**.
- En modo `Ajustar` (`FIT`), el área restante utiliza `getThemedColor(Theme.key_windowBackgroundWhite)` del tema activo.
- Funciona tanto con Liquid Glass activado como desactivado (y en Android < API 33).

## 2. Compatibilidad con Samsung DeX y Edge-to-Edge
- `PatataHomeWallpaperManager.drawWallpaper(canvas, width, height, ...)` recalcula la `Matrix` dinámicamente según el ancho/alto actual de `ContentView`, adaptándose al redimensionamiento en **Samsung DeX**, tablet y multiventana sin reiniciar la app.
- Respeta barra de estado y barra de navegación en edge-to-edge.
