# 02 — Auditoría Visual de PatataGram

**Rama auditada:** `yulexgram-dev` (base Telegram Android 13.0.2)  
**Motor:** `PatataLiquidGlassEngine` / `LiquidGlassLayer` / `LiquidGlassShaders` / `BlurredBackgroundDrawableRenderNode`

---

## 1. Hallazgo arquitectónico central del código actual

Al inspeccionar directamente las clases del motor en `org.telegram.ui.Components.liquidglass.*`:

1. **`LiquidGlassBar` (la referencia que sí funciona bien)** posee parámetros físicos y visuales exclusivos que **no** se replicaron igual en el resto del sistema:
   - Barra contenedor (`panelLayer`): `PANEL_BLUR_DP = 0f`, `LENS_HEIGHT_DP = 32dp`, `LENS_AMOUNT_DP = 26dp`, `DEPTH = 0.25f`, `CHROMATIC_AMOUNT = 0.55f`, `TINT_ALPHA = 0.10f` (10%), `SHADOW_RADIUS_DP = 12dp`, `SHADOW_ALPHA = 0.16f`.
   - Cápsula indicadora activa (`thumbLayer`) + lupa interactiva (`THUMB_MAGNIFY = 1.2f`, `PRESSED_SCALE = 1.39x`) + física de resorte a 240 Hz (`LiquidGlassSpring`) + `LiquidGlassRimHighlight` con `THUMB_REST_RIM_ALPHA = 0.35f`.
2. **`PatataLiquidGlassEngine` (usado por `PatataLiquidGlassDrawable` y `BlurredBackgroundDrawableRenderNode`)**:
   - Define constantes únicas globales: `BLUR_DP = 0.0f`, `LENS_HEIGHT_DP = 32.0f`, `LENS_AMOUNT_DP = 26.0f`, `DEPTH = 0.25f`, `CHROMATIC_AMOUNT = 0.55f`, `TINT_ALPHA = 0.025f` (**2.5% de opacidad**), `RIM_ALPHA = 1.0f` (**100% de intensidad de borde blanco**).
   - **Hallazgo crítico en `LiquidGlassSurfaceEffect.java`:** Aunque el enum `SurfacePreset` declara 16 presets distintos (`NAVIGATION`, `HEADER`, `TOOLBAR`, `INPUT`, `CONTEXT_MENU`, `POPUP`, `BOTTOM_SHEET`, `DIALOG`, `EMOJI_PANEL`, `ACTION_MODE`, `PROFILE_PANEL`, `SETTINGS_PANEL`, etc.), el método `LiquidGlassSurfaceEffect.update(...)` **ignora por completo `preset`, `thicknessPx` e `intensity`**, delegando todos exactamente al mismo `PatataLiquidGlassEngine.SurfaceRenderer.update(...)`.
3. **Consecuencia directa:** Todas las superficies grandes y planas (cabeceras, composer, paneles, tarjetas) reciben `BLUR_DP = 0f` + `TINT_ALPHA = 2.5%` + `RIM_ALPHA = 100%` + lente de `32dp`. Sobre fondos uniformes de Telegram (sin foto detrás), esto produce literalmente **rectángulos transparentes con marcos blancos brillantes**, sin difusión ni sensación de volumen real.

---

## 2. Inventario y auditoría de superficies actuales

| Superficie | Ubicación en código | Contenido detrás | Estado actual | Problemas visuales detectados | Material recomendado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Barra flotante inferior** | `MainTabsActivity` / `LiquidGlassBar` | Lista de chats/contactos/ajustes + wallpaper global | Cápsula flotante con `LiquidGlassLayer` + `thumbLayer` + `LiquidGlassSpring` | **Referencia exitosa.** Funciona bien porque es pequeña, redondeada, tiene lupa activa y contenido en movimiento debajo. Solo ajustar *dimming* si el fondo es blanco puro. | **Functional Liquid Glass** (Lente completa + física) |
| **Barra de carpetas (`FilterTabsView`)** | `DialogsActivity` (`PatataLiquidGlassDrawable`) | Lista de chats (`viewPages[0].listView`) + wallpaper | `PatataLiquidGlassDrawable` en modo completo (`BLUR = 0`, `RIM = 1.0`) con `PrimaryRecorder` | Sobre fondo sin wallpaper, la refracción de texto de chats cercanos a los bordes puede competir con los nombres de las carpetas; el rim al 100% en modo claro genera ruido. | **Functional Liquid Glass (Suave)** (blur ligero `6-10dp` + tinte adaptativo + rim moderado `0.35-0.45`) |
| **Cabecera superior (`ActionBar` en Chats/Contactos/Perfil)** | `DialogsActivity`, `ContactsActivity`, `ProfileActivity` (`TopView`) | Wallpaper global o parte superior de lista | En Chats/Contactos es transparente sobre wallpaper; en `ProfileActivity` (`Posts`) usa `PatataLiquidGlassDrawable` sin rim | Al ser de ancho completo y sin bordes redondeados en las esquinas superiores, aplicar lente de `32dp` produce distorsión extraña en los bordes y, sin blur, el título se mezcla con el scroll si hay poco contraste. | **Adaptive Frosted Header** (blur `16-20dp` + tinte adaptativo `18-28%`, sin refracción de lente ni bordes laterales blancos) |
| **Barra de búsqueda (`FragmentSearchField`)** | `DialogsActivity` (`iBlur3FactoryLiquidGlass`) | Lista de chats + historias + wallpaper | Usa `BlurredBackgroundDrawableRenderNode` -> `PatataLiquidGlassEngine` (`BLUR = 0`, `RIM = 1.0`) | Sobre temas claros/oscuros predeterminados sin foto, parece una píldora vacía con borde blanco fuerte. | **Regular Liquid Glass / Frosted** (blur `12-16dp` + tinte `12-18%` + rim suave `0.35`) |
| **Tarjetas de Ajustes y Perfil** | `SettingsActivity`, `ProfileActivity`, `ContactsActivity`, `PatataSettingsActivity` (`PatataSectionGlassHelper`) | Wallpaper global (estático o con parallax) o color sólido | En `PatataSettingsActivity` ya usa `frostedBlurMode = true`; en `SettingsActivity`/`ProfileActivity`/`ContactsActivity` usa `PatataLiquidGlassDrawable` completo | **Glass-on-Glass y exceso de bordes.** En `SettingsActivity`/`ProfileActivity` aplicar refracción de `32dp` y `RIM = 1.0` a tarjetas enormes de contenido genera marcos blancos artificiales, especialmente sin foto detrás. | **Frosted Content Card** (blur esmerilado suave, tinte translúcido limpio, `RIM = 0.20-0.25`, cero refracción de lente) |
| **Menús emergentes y selector de cuentas** | `ActionBarMenuItem`, `ItemOptions`, `ActionBarPopupWindow` | Toda la pantalla subyacente (captura `getLocationOnScreen`) | `PatataLiquidGlassDrawable` con `frostedBlurMode = true` (`blur 20dp`, `vibrancy 1.25x`, tinte `0x2E1C1C1E`/`0x38FFFFFF`, `rim 0.30`) | **Muy buen equilibrio actual.** Deja pasar los colores reales del fondo sin distorsionar ni dificultar la lectura de opciones de texto. | **Frosted Menu Material** (mantener este enfoque, ajustar tinte en tema claro para contraste WCAG) |
| **Menú contextual de mensajes (`ChatActivity`)** | `ChatActivity` (`BlurredBackgroundDrawableRenderNode` / `blur3`) | Mensajes y fondo del chat | Blur esmerilado con colores del fondo + `PatataLiquidGlassEngine` | El propio usuario confirmó que este acabado es exactamente el deseado para menús. | **Frosted Menu Material** (referencia para popups) |
| **Composer del chat (`ChatActivityEnterView`)** | `ChatActivity` (`iBlur3FactoryLiquidGlass`) | Mensajes del chat y wallpaper del chat | `BlurredBackgroundDrawableRenderNode` con `PatataLiquidGlassEngine` (`BLUR = 0`, `RIM = 1.0`) | Funciona atractivo sobre wallpapers ricos de chat, pero sobre fondos oscuros/claros lisos puede verse como una caja con borde blanco duro alrededor del campo de texto. | **Compact Floating Glass** (blur `10-14dp` + tinte `14-20%` + rim `0.40`, refracción ligera en bordes) |
| **Mensaje fijado / barra superior en chat** | `ChatActivity` (`topPanelLayout`) | Mensajes del chat debajo | `BlurredBackgroundDrawableRenderNode` con `PatataLiquidGlassEngine` | En chats con fondos lisos, la falta de blur hace que el texto del chat se lea a través del panel fijado y choque con el título del mensaje fijado. | **Frosted Header / Bar** (blur `18dp` + tinte `22-30%` + sin lente agresiva) |
| **Panel de emojis, stickers y GIF** | `EmojiView` | Fondo del chat y barra inferior | `BlurredBackgroundDrawableRenderNode` con `PatataLiquidGlassEngine` | Superficie muy grande con cientos de miniaturas coloridas encima; la refracción de bordes y la transparencia excesiva ensucian los bordes de los stickers y el teclado. | **Heavy Frosted Sheet** (blur `24dp` + tinte `45-60%`, cero refracción, cero rim brillante) |
| **Lista de temas (`TopicsFragment`)** | `DialogsActivity.rightSlidingDialogContainer` + `TopicsFragment` | Wallpaper global detrás de `DialogsActivity` | Fondo transparente sobre wallpaper global o tinte translúcido (`alpha 200`) | Si no hay wallpaper activo, queda como un bloque semitransparente oscuro sin profundidad respecto al panel izquierdo. | **Content Surface / Subtle Frosted Sheet** (sin refracción ni bordes blancos) |

---

## 3. Diagnóstico resumido de problemas actuales

1. **Uniformidad artificial del shader:** Se está aplicando la receta óptica de una **cápsula pequeña flotante (`LiquidGlassBar`)** a rectángulos gigantes, cabeceras de ancho completo, paneles de emojis y tarjetas de listas.
2. **Ausencia de blur en el modo Liquid Glass (`BLUR_DP = 0f`):** Al no haber difusión detrás del cristal, en fondos uniformes (claros u oscuros de Telegram) no hay gradiente ni textura que refractar, dejando visible únicamente el contorno blanco (`RIM_ALPHA = 1.0f`).
3. **Competencia de jerarquía (*Glass-on-Glass*):** En Perfil y Ajustes, tarjetas gigantes con borde luminoso compiten directamente con la barra flotante inferior, restándole protagonismo al elemento estrella de PatataGram.
