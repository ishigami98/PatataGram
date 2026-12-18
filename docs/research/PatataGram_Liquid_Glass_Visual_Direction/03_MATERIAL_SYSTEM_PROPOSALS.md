# 03 — Propuestas de Dirección Visual y Comparación de Escenarios

---

## 1. Análisis comparativo de los 5 escenarios visuales

| Escenario | Problema si se usa un único shader (`BLUR=0`, `RIM=1.0`, `LENS=32dp`) | Comportamiento óptimo requerido |
| :--- | :--- | :--- |
| **A. Telegram claro predeterminado** (fondo blanco/gris uniforme) | No hay textura que refractar. Los bordes blancos (`RIM=1.0`) y `TINT_ALPHA=0.025` hacen que las vistas parezcan rectángulos vacíos o se pierdan en el blanco. | **Refracción reducida**, blur medio (`12-18dp`), tinte neutro claro (`8-14%` blanco/gris frío), sombra externa suave (`0.10-0.14`) para separar planos, y *rim* muy sutil (`0.15-0.25`) o sombra interior leve. |
| **B. Telegram oscuro predeterminado** (fondo negro/gris oscuro uniforme) | Si el tinte es opaco gris, se convierte en una mancha gris sucia; si es casi transparente, solo se ven dos líneas blancas en los bordes. | **Profundidad por luz cenital y blur**: blur `14-18dp`, tinte oscuro muy limpio (`18-26%` `#121214`), *rim* únicamente superior/especular suave (`0.22-0.35`, no caja blanca cerrada) y sombra interior sutil para dar sensación de volumen en la oscuridad. |
| **C. Fondo personalizado con fotografía** | En barras pequeñas se ve espectacular; en paneles grandes con texto (Ajustes, Pinned, Emoji), `BLUR=0` y la refracción hacen ilegible el contenido. | **Diferenciación por rol:** en controles flotantes (`LiquidGlassBar`, cápsula de carpetas) mantener `blur` bajo (`0-6dp`) + refracción real para lucir la foto; en paneles con texto y tarjetas usar `blur` medio-alto (`18-24dp`) + tinte equilibrado (`20-32%`). |
| **D. Fondo personalizado con colores saturados** | `vibrancy 1.25x` + aberración cromática (`0.55`) sobre rojo/neón/cian saturan demasiado los bordes y contaminan los textos/iconos de menús y cabeceras. | Limitar `chromaticAmount` (`0.20-0.35` en controles secundarios, `0.0` en menús/tarjetas), aplicar tinte neutro desaturante (`22-30%`) y controlar `vibrancy` (`1.05-1.12x` en menús frente a `1.25x` en barra flotante). |
| **E. Fondo con poco detalle** (degradado suave o tema plano) | La lente de `32dp` no tiene contraste que doblar; el usuario percibe solo un contorno luminoso artificial. | Aumentar el **peso del blur y de la elevación** (sombra externa + tinte + bisel superior suave) y reducir la distorsión de lente (`lensAmount` bajo) para que la superficie siga pareciendo vidrio esmerilado elegante y no un marco vacío. |

---

## 2. Propuestas de dirección visual

### Propuesta 1 — Apple-Inspired (Separación estricta Control vs. Contenido)
- **Filosofía:** Adopta la regla de WWDC 2025: Liquid Glass vive **únicamente** en la capa de navegación flotante (`LiquidGlassBar`, barra de carpetas, búsqueda flotante, botones de acción). Todo el contenido (tarjetas de Ajustes, Perfil, Contactos, listas) pasa a ser **sólido o translúcido plano** sin refracción ni *rim*.
- **Distribución de materiales:**
  - *Liquid Glass:* Barra inferior, carpetas, búsqueda, FAB/botones flotantes.
  - *Frosted plano:* Menús contextuales, cabeceras al hacer scroll, panel de emojis.
  - *Sólido:* Tarjetas de Ajustes, Perfil, Contactos, burbujas.
- **Ventajas:** Cero ruido visual, legibilidad máxima, cero *Glass-on-Glass*, rendimiento óptimo.
- **Desventajas:** Si el usuario pone un wallpaper global personalizado en PatataGram, las tarjetas sólidas de Ajustes y Perfil tapan por completo el fondo, perdiendo uno de los rasgos visuales propios que ya gustan en PatataGram.
- **Comportamiento claro/oscuro/personalizado:** Excelente en claro y oscuro; conservador con fondos personalizados.

---

### Propuesta 2 — Pure Liquid Glass (Cristal protagonista en toda la interfaz)
- **Filosofía:** Extender la estética de `LiquidGlassBar` (refracción, dispersión cromática, *rim* brillante, transparencia alta) a cabeceras, composer, menús, tarjetas de Ajustes, Perfil y paneles.
- **Distribución de materiales:** Casi toda la app usa `PatataLiquidGlassEngine` con `BLUR=0..6dp`, `LENS=24..32dp`, `RIM=0.7..1.0`.
- **Ventajas:** Impacto visual inmediato sobre fondos fotográficos muy coloridos.
- **Desventajas:**
  - **Inviable en fondos uniformes claros/oscuros:** produce rectángulos transparentes con marcos blancos.
  - **Cansancio visual y pérdida de jerarquía:** cuando todo brilla y refracta, nada destaca; la barra flotante deja de ser especial.
  - **Legibilidad comprometida** en listas largas, Ajustes y panel de stickers.
  - **Alto costo GPU** si múltiples capas superpuestas ejecutan shaders AGSL + refracción en cada frame de scroll a 120 Hz.

---

### Propuesta 3 — Hybrid Material System (Sistema jerárquico por función)
- **Filosofía:** Asignar un material distinto de una familia coherente según la función de cada vista: controles flotantes con lente, menús/paneles con blur esmerilado, tarjetas con tinte translúcido limpio y listas de chat sólidas.
- **Distribución de materiales:**
  - *Tier 1 (Focal Liquid Glass):* Barra flotante inferior (`LiquidGlassBar`) y barra de carpetas (`FilterTabsView`) con refracción real.
  - *Tier 2 (Compact Glass):* Búsqueda y composer del chat con blur suave + refracción sutil en bordes.
  - *Tier 3 (Frosted Material):* Menús emergentes, cabeceras colapsadas, mensaje fijado, tarjetas de Ajustes/Perfil (con wallpaper activo), panel de emojis.
  - *Tier 4 (Solid / Content):* Celdas de chats, mensajes, listas sin wallpaper.
- **Ventajas:** Resuelve el problema de legibilidad y mantiene el protagonismo de la barra flotante, pero en pantallas sin wallpaper (temas claro/oscuro por defecto) las tarjetas Tier 3 todavía pueden sentirse algo desconectadas si no adaptan su contraste según el fondo.

---

### Propuesta 4 — **Adaptive Dual-Tier Glass ("Lente Focal + Escarcha Contextual")** *(Propuesta Propia)*
- **Filosofía:** Conservar a **`LiquidGlassBar` como la joya visual de PatataGram** (lente óptica interactiva pura, única con lupa y dispersión cromática protagonista), mientras el resto de superficies translúcidas forman una **atmósfera de apoyo coherente ("Escarcha Contextual")** que **adapta automáticamente su opacidad, blur, tinte y bisel** según:
  1. **Rol de la superficie** (usando los `SurfacePreset` que ya existen en `LiquidGlassSurfaceEffect`, hoy sin diferenciar).
  2. **Contexto del fondo** (si hay wallpaper personalizado activo o tema uniforme claro/oscuro de Telegram).
- **Distribución de materiales:**
  - **Nivel 1 — Lente Focal (`FOCAL_LENS`):** Exclusivo para `LiquidGlassBar` (y lupa flotante). Mantiene `BLUR=0dp`, refracción `32dp`, dispersión cromática `0.55`, física 240 Hz.
  - **Nivel 2 — Cristal Flotante Compacto (`FLOATING_CONTROL`):** `FilterTabsView`, `FragmentSearchField`, `ChatActivityEnterView` (composer). Usa **blur ligero (`6-10dp`) + refracción moderada (`10-14dp`) + dispersión baja (`0.20`) + rim suave (`0.30-0.40`)**. Al tener blur ligero, **funciona tanto sobre fotos como sobre fondos uniformes** sin verse como un rectángulo vacío.
  - **Nivel 3 — Escarcha de Navegación y Menús (`FROSTED_CHROME`):** `ActionBar` colapsados, `topPanelLayout` (mensaje fijado), `ActionBarPopupWindow`, `ItemOptions`, selector de cuentas. Usa **blur medio (`18-20dp`) + cero refracción de lente + vibrancy controlada (`1.15-1.25x`) + tinte adaptativo**. Cero marcos blancos agresivos.
  - **Nivel 4 — Tarjeta Translúcida Contextual (`CONTENT_FROST`):** Tarjetas agrupadas de `SettingsActivity`, `PatataSettingsActivity`, `ProfileActivity`, `ContactsActivity` y `EmojiView`.
    - *Con wallpaper personalizado activo:* Blur suave (`20-24dp`) + tinte equilibrado (`20-28%`) + rim muy tenue (`0.12-0.18`) para dejar respirar el fondo sin robar protagonismo a la barra.
    - *Sin wallpaper (fondo uniforme claro/oscuro):* Tinte limpio del tema (`88-94%` o tarjeta elevada nativa sin rim blanco) para que la pantalla nunca parezca llena de cajas transparentes con bordes blancos.
  - **Nivel 5 — Contenido Sólido (`CONTENT_SOLID`):** Celdas de chat, mensajes, listas internas sin jerarquía flotante.
- **Ventajas:**
  - Resuelve **todos** los defectos detectados en los 5 escenarios (A, B, C, D y E).
  - Reutiliza **el 100% del motor existente** (`LiquidGlassLayer`, `LiquidGlassShaders`, `PatataLiquidGlassDrawable`, `LiquidGlassSurfaceEffect.SurfacePreset`) simplemente activando parámetros diferenciados por preset y estado de wallpaper.
  - Preserva la identidad única de `LiquidGlassBar` y el atractivo de los wallpapers personalizados en Ajustes/Perfil.
- **Desventajas:** Requiere calibrar 4 conjuntos de parámetros en lugar de 1 y probar en temas claro/oscuro con y sin wallpaper.

---

## 3. Elección de la propuesta ganadora

**Ganadora: Propuesta 4 — Adaptive Dual-Tier Glass ("Lente Focal + Escarcha Contextual").**

**Por qué no Apple-Inspired pura (Propuesta 1):** Porque PatataGram ya ofrece un valor diferencial muy apreciado por el usuario: el **fondo global personalizado en Home, Perfil, Contactos y Ajustes**. Volver todas las tarjetas de Ajustes/Perfil completamente opacas destruiría esa experiencia inmersiva.  
**Por qué no Pure Liquid Glass (Propuesta 2):** Porque rompe la legibilidad y en temas uniformes de Telegram se degrada en cajas transparentes con marcos blancos.  
**Por qué la Propuesta 4 supera a la 3:** Porque introduce **conciencia de escenario** (wallpaper activo vs. fondo uniforme claro/oscuro) además de jerarquía por superficie, y se implementa directamente sobre los `SurfacePreset` que ya están cableados en `PatataLiquidGlassEngine` y `LiquidGlassSurfaceEffect`.
