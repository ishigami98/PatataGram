# 09 — DeX and Tablet Compatibility

## 1. Preservación sin regresiones
- No se modificaron `PatataAdaptiveLayoutHelper`, `AndroidUtilities.isTabletForce()` ni `LaunchActivity.setupActionBarLayout()`.
- `LiquidGlassSurfaceEffect` cachea `lastW` y `lastH` y reconstruye el `RenderEffect` únicamente cuando cambian las dimensiones o radios reales de la superficie, por lo que al redimensionar ventanas en **Samsung DeX**, multiventana o modo tablet, las cabeceras, la barra de escritura y la barra flotante se adaptan dinámicamente al nuevo ancho.
- Se conservaron intactos Twilight, Cotton Candy, Material You, el actualizador de GitHub y la verificación de firma APK.
