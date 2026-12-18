# 13 — Final Report: Liquid Glass Refinement & Home Customization

## 1. Estado de superficies Liquid Glass
- **Con Liquid Glass real (PR #1):** `LiquidGlassBar`, encabezados (`DialogsActivity`, `CallLogActivity`, `SettingsActivity`, `ProfileActivity`, `ChatActivity`), barra de búsqueda del inicio (`FragmentSearchField`), barra de escritura (`ChatActivityEnterView`), botones/pestañas de `EmojiView`, barra `actionMode` de selección de mensajes, menús `ItemOptions` (incluido selector de cuentas) y `ActionBarMenuItem` con `subMenuFactory`.
- **Con blur/dibujo tradicional conservado:** `ActionBarMenuItem` sin `subMenuFactory` (`popup_fixed_alert4`), fondo base de `EmojiView` (para evitar auto-captura recursiva de stickers/emojis) y listas de `PatataSettingsActivity`.

## 2. Origen de la lente y fondo del inicio
- **Origen de lente corregido:** `LiquidGlassBar` separa `gestureOriginTab`, `targetTab` y `currentIndex`; al pulsar/arrastrar desde Chats estando en Contactos, la lente nace y crece en Chats.
- **Fondo personalizado del inicio:** `PatataHomeWallpaperManager` importa imágenes con `ACTION_OPEN_DOCUMENT`, las optimiza en `filesDir` y las dibuja exclusivamente en `DialogsActivity` principal y en su backdrop `blur3`, independiente de los fondos de chat.

## 3. Compilación manual y pruebas físicas pendientes
- Debug: `./gradlew assembleAfatDebug`
- Release: `./gradlew assembleAfatRelease`
- Probar en dispositivo: origen de lente en `LiquidGlassBar`, barra `actionMode` en Chat, menús de tres puntos, selector de cuentas en Perfil, fondo personalizado del inicio (Rellenar/Ajustar/Oscurecimiento/Restablecer) y redimensionamiento en DeX.
