# 09 — Double Backdrop

## 1. Concepto
El efecto de doble backdrop separa:
1. **Fondo subyacente (`backdropSource`):** contenido que pasa por detrás de la barra de navegación (lista de chats, contactos, ajustes, perfil) capturado mediante `blur3`.
2. **Contenido resaltado (`accentContentNode`):** copia o capa del contenido de las pestañas (iconos y etiquetas) renderizada con recorte/tinte acentuado dentro de la lente de cristal, creando el contraste característico entre el área fuera de la cápsula y el interior refractivo.

## 2. Cableado en `MainTabsActivity` y `MainTabsLayout`
- En `MainTabsActivity.java`, se conecta `tabsView.setGlassBackdropSource(..., contentView)` pasando la fuente de desenfoque `iBlur3SourceTabGlass` y el contenedor de contenido.
- **Prevención de captura recursiva:** `iBlur3SourceTabGlass` captura únicamente los fragmentos `TabFragmentDelegate` situados detrás de `MainTabsActivity`, nunca la propia `tabsView`. De este modo se evita el bucle de auto-captura al dibujar la lente AGSL en `dispatchDrawInternal` / `drawExtremeAgslLens`.

## 3. Implementación en `GlassTabsView`
- `GlassTabsView` mantiene de forma análoga `backdropSource` y `accentContentNode`, aplicando `LiquidGlassEffect` y `PatataInnerShadowHelper` sobre la región de la lente activa cuando el perfil es `FULL`, y degradando limpiamente a `FROST` o `TINT` cuando corresponde.
