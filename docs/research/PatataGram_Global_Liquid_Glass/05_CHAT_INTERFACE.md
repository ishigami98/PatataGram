# 05 — Chat Interface

## 1. Barra de escritura, respuestas y encabezado del chat
- En `ChatActivity` y `ChatActivityEnterView`, `glassBackgroundDrawableFactory` construye los fondos de:
  - Barra superior de conversación (`topPanelChatActivity`).
  - Barra de escritura (`bottomPanelChatActivity`: campo de texto, botón de stickers/emojis, adjuntar, micrófono/vídeo y enviar).
  - Paneles de respuesta, edición y selección múltiple (`topPanelChatActivityTags`).
- `BlurredBackgroundDrawableRenderNode.resolvePreset()` selecciona automáticamente `SurfacePreset.INPUT_BAR` para barras compactas con esquinas redondeadas (`h <= 68dp` y `r >= 18dp`) y `HEADER_BAR` para paneles superiores.
- Con `resolveGlassAlpha(..., 0.38f)`, el fondo de la conversación pasa visualmente con refracción detrás de las barras mientras los campos de texto, botones e iconos conservan su contraste y disposición originales.
