# 04 — Dirección Visual Recomendada y Criterio de Diseño

---

## 1. Arquitectura visual futura (reutilizando el motor actual)

No es necesario reescribir `LiquidGlassLayer`, `LiquidGlassShaders` ni `PatataLiquidGlassDrawable`. El motor actual **ya soporta** todo lo necesario (`blurPx`, `lensHeightPx`, `lensAmountPx`, `chromatic`, `chromaticAmount`, `depth`, `vibrancy`, `frostedBlurMode`, `showRimAndInnerShadow`). El único problema es que **`LiquidGlassSurfaceEffect` y `PatataLiquidGlassEngine` hoy fuerzan los mismos valores para todos los presets**.

La evolución recomendada consiste en implementar **4 perfiles de material** dentro de `PatataLiquidGlassEngine` / `LiquidGlassSurfaceEffect.SurfacePreset` y una **adaptación contextual** según fondo claro/oscuro y presencia de wallpaper:

| Nivel | Nombre conceptual | Presets asignados | Blur | Lente (`height/amount`) | Dispersión RGB | Rim / Borde | Tinte |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | **Focal Liquid Glass** | `LiquidGlassBar` (barra flotante + lupa) | `0 dp` | `32 / 26 dp` (thumb `12 / 16 dp`) | `0.55` | `1.0` (thumb `0.35`) | `10%` neutro |
| **2** | **Floating Control Glass** | `FilterTabsView`, `FragmentSearchField`, `ChatActivityEnterView` (composer) | `8–10 dp` | `12 / 10 dp` | `0.20` | `0.30` (claro `0.18`) | `12–16%` |
| **3** | **Frosted Chrome & Menus** | `CONTEXT_MENU`, `POPUP`, `HEADER`, `topPanelLayout`, `TopView` | `18–20 dp` | `0 / 0 dp` | `0.0` | `0.20` (headers `0.0`) | `18–26%` + vibrancy `1.15–1.25x` |
| **4** | **Contextual Content Frost** | `SETTINGS_PANEL`, `PROFILE_PANEL`, `EMOJI_PANEL`, `BOTTOM_SHEET` | `20–24 dp` (con wallpaper) / sólido limpio (sin wallpaper) | `0 / 0 dp` | `0.0` | `0.12` (con wallpaper) / `0.0` (sin wallpaper) | `20–28%` (emoji `45–55%`) |

---

## 2. Respuestas técnicas y visuales a las 12 preguntas clave

1. **¿Estamos aplicando Liquid Glass a demasiadas superficies?**  
   **Sí.** Actualmente `PatataLiquidGlassEngine` aplica exactamente la misma lente de `32dp` y borde blanco al `100%` a cabeceras, búsqueda, composer, tarjetas y paneles. Eso satura la interfaz y elimina la jerarquía.

2. **¿La barra flotante debería ser el elemento visual de referencia para toda la interfaz?**  
   Debe ser la **referencia estética de identidad** (paleta neutra, suavidad de curvas, limpieza sin tintes amarillentos), **pero no una plantilla de parámetros idénticos**. Si todo tiene la misma refracción que `LiquidGlassBar`, la barra deja de ser especial.

3. **¿Los menús deberían compartir el mismo material que la barra o una variante más legible?**  
   Una variante **más legible (Frosted Menu)**, tal como ya se comprobó en `ChatActivity` y en `PatataLiquidGlassDrawable.setFrostedBlurMode(true)`: blur `20dp`, `vibrancy`, tinte translúcido mínimo y cero distorsión de lente para no deformar texto de opciones.

4. **¿Las tarjetas de Ajustes deberían utilizar refracción completa?**  
   **No.** Son contenedores de lectura y configuración con texto pequeño. Deben usar **escarcha suave (`frostedBlurMode`)** cuando hay wallpaper global activo, y superficie limpia adaptada al tema cuando no hay wallpaper.

5. **¿Los headers necesitan un material diferente?**  
   **Sí.** Al ser rectangulares de ancho completo y tocar los bordes físicos de la pantalla, la refracción de `32dp` y los bordes blancos laterales generan líneas artificiales (como ya ocurrió en `ProfileActivity` al bajar a `Posts`). Necesitan **blur esmerilado (`18dp`) sin lente ni rim lateral**.

6. **¿Qué debería suceder con el composer del chat?**  
   Debe ser un **Floating Control Glass** (nivel 2): blur ligero (`8-10dp`) + refracción sutil (`10-12dp`) en los extremos redondeados + tinte `14-18%`. Así conserva personalidad Liquid Glass sobre wallpapers de chat sin parecer un marco vacío sobre fondos lisos.

7. **¿Qué material conviene para el panel de emojis y stickers?**  
   **Heavy Frosted Sheet (`blur 24dp`, tinte `45-55%`, cero refracción, cero rim brillante).** Tiene demasiada densidad cromática encima (cientos de emojis/stickers); si el fondo se transparenta o refracta demasiado, la cuadrícula se vuelve ruidosa.

8. **¿Qué hacemos cuando el fondo es completamente uniforme?**  
   Reducir la dependencia de la refracción (que no tiene gradiente que doblar) y apoyarse en **elevación (sombra suave), blur + tinte tonal diferenciado** del fondo (`8-14%` más claro/oscuro según tema) y un *rim* muy contenido (`0.15-0.25`).

9. **¿Cómo evitar los marcos blancos que parecen cuadros transparentes?**  
   Bajando `RIM_ALPHA` de `1.0f` a `0.15–0.35f` en controles secundarios, **activando blur (`8–20dp`)** en lugar de `0dp`, y diferenciando el *rim* en tema claro (donde un borde blanco al 100% sobre fondo claro solo ensucia o desaparece, conviniendo más una sombra suave o borde `0x18000000`).

10. **¿Qué elementos deberían permanecer sin efectos?**  
    Celdas individuales de chats (`DialogCell`), burbujas de mensajes de texto, divisores entre filas, fondos de lectura de `TopicsFragment` cuando no hay wallpaper, y tarjetas de Ajustes/Perfil cuando el usuario no tiene wallpaper personalizado ni espera transparencias sobre texto plano.

11. **¿Cómo conseguir una identidad visual consistente sin uniformidad artificial?**  
    Compartiendo **la misma física de color neutro** (`getNeutralSurfaceColor` sin tintes cálidos), **geometría concéntrica de radios** y **progresión continua de profundidad** (de sólido -> escarcha suave -> control flotante -> lente focal interactiva).

12. **¿Qué características hacen que una superficie parezca cristal real y no simplemente una vista con transparencia y bordes?**  
    Tres factores combinados: (a) **distorsión/refracción óptica sutil en el bisel** cuando hay movimiento debajo, (b) **absorción cromática (*vibrancy*) + difusión controlada** del fondo, y (c) **iluminación direccional asimétrica** (luz superior suave + sombra interna de espesor, no un trazo blanco uniforme de 1px en los 4 lados).

---

## 3. Opinión personal como Director de Diseño de Interfaces

Si analizamos honestamente el estado actual de PatataGram:

1. **Lo que ya es un acierto rotundo:** `LiquidGlassBar` es genuinamente atractivo y los menús contextuales con `frostedBlurMode` (mostrando los colores reales del fondo con blur suave) se ven modernos, limpios y perfectamente legibles.
2. **Dónde nos estábamos desviando:** Al intentar hacer que *toda* la app (headers, tarjetas de Ajustes, panel de emojis, barra de búsqueda) usara exactamente los mismos parámetros que `LiquidGlassBar` (`BLUR = 0dp`, `LENS = 32dp`, `RIM = 1.0`), caímos en el error clásico de confundir **"más refracción y más borde blanco = más Liquid Glass"**. El resultado sobre temas estándar de Telegram fueron cajas transparentes con marcos blancos que compiten entre sí y no parecen cristal, sino *wireframes* translúcidos.
3. **Decisión firme recomendada:**
   - **Dejar `LiquidGlassBar` como el único elemento con lente óptica completa y lupa interactiva.** Ahí es donde el ojo del usuario espera espectáculo visual.
   - **Retirar la refracción de lente (`32dp`) y el `RIM = 1.0` de todas las tarjetas de contenido (Ajustes, Perfil, Contactos), cabeceras y panel de emojis**, pasándolos a la escala de **Escarcha Contextual** (`frostedBlurMode` calibrado según haya wallpaper o fondo uniforme).
   - **Dar blur ligero (`8-10dp`) a los controles flotantes intermedios** (`FilterTabsView`, búsqueda y composer) para que se sientan de cristal real incluso sin fotografía detrás.

Esta dirección conserva la personalidad única de PatataGram (su barra flotante y su wallpaper global inmersivo) mientras eleva la elegancia, legibilidad y madurez visual del resto de la aplicación.
