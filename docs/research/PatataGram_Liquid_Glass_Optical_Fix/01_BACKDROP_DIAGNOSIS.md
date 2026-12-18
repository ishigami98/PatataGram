# 01 — Backdrop Diagnosis

## Respuestas concretas a las preguntas de diagnóstico
1. **¿El shader recibía una captura real del contenido?**
   Recibía `iBlur3SourceTabGlass`, que en Chats provenía de `DialogsActivity.iBlur3SourceGlass` (`DownscaleScrollableNoiseSuppressor.DRAW_GLASS`, ya escalado `4x` abajo y desenfocado `6dp`), y en otras pestañas podía reducirse al color de fondo `windowBackgroundWhite`.
2. **¿La captura contenía los iconos y textos de las pestañas?**
   Sí, porque `MainTabsLayout.drawExtremeAgslLens` llamaba `super.dispatchDraw(fc)` dentro de `lensFillNode`, lo que distorsionaba los textos e iconos de las pestañas con el shader.
3. **¿Se utilizaba un bitmap vacío o desactualizado?**
   No era nulo, sino un `RenderNode` pre-desenfocado (`DRAW_GLASS`) o sólido según la pestaña, inadecuado para actuar como lupa nítida.
4. **¿El backdrop se capturaba antes o después de dibujar las pestañas?**
   `iBlur3SourceTabGlass` solo capturaba los fragmentos `TabFragmentDelegate` (antes de la barra), pero `drawExtremeAgslLens` volvía a mezclar las pestañas dentro del mismo `lensFillNode`.
5. **¿Textura con dimensiones distintas?**
   `DRAW_GLASS` reduce a `1/4` de resolución (`setScale(4, 4)`), perdiendo detalle fino de texto y avatares.
6. **¿Coordenadas UV locales o globales?**
   `liquid_glass_shader.agsl` opera en coordenadas locales `[0..w, 0..h]` de `lensFillNode`, con `center = (w/2, h/2)`.
7. **¿Se tenía en cuenta `floatingLensOverlay`?**
   Sí (`offsetX`, `offsetY` mediante `ViewPositionWatcher.computeCoordinatesInParent`), pero al dibujar `iBlur3SourceTabGlass` borroso el resultado seguía sin mostrar detalles nítidos.
8. **¿Región equivocada?**
   No por origen, sino por usar una fuente 4x reducida y desenfocada + `refract_length` desbordado en bordes.
9. **¿Escalado con pérdida?**
   Sí: el `setScale(4, 4)` de `DRAW_GLASS` destruía la nitidez necesaria para una lupa.
10. **¿Doble transformación?**
    Sí: el texto de las pestañas se dibujaba dentro de `lensFillNode` (sufriendo shader) y además en `MainTabsLayout`.
