# 01 — Investigación de Apple Liquid Glass

**Fuentes consultadas:**
- Apple Human Interface Guidelines: *Materials* (`developer.apple.com/design/human-interface-guidelines/materials`)
- WWDC 2025 Session 219: *Meet Liquid Glass* (`developer.apple.com/videos/play/wwdc2025/219/`)
- Apple Developer Documentation: *Adopting Liquid Glass* (`developer.apple.com/documentation/TechnologyOverviews/adopting-liquid-glass`)

---

## A. Filosofía del material

### 1. Por qué Apple creó Liquid Glass y qué problema resuelve
Apple concibió **Liquid Glass** (introducido en iOS 26, iPadOS 26 y macOS Tahoe) para unificar visualmente sus plataformas bajo un material dinámico que **separa sin ambigüedad la capa de navegación/controles de la capa de contenido**, devolviendo protagonismo al contenido del usuario (fotos, mensajes, vídeo, texto) mientras los controles flotan por encima con presencia física real.

En lugar de barras opacas que recortan la pantalla o blurs planos que desconectan los botones del fondo, Liquid Glass actúa como una **lente óptica viva** que:
- **Refracta** el contenido que pasa por debajo, creando sensación de elevación y profundidad física.
- **Absorbe y adapta** el color y la luminosidad del fondo subyacente.
- **Responde dinámicamente** al movimiento, la interacción táctil y el scroll.

### 2. Diferencia estricta entre capa funcional y capa de contenido
Apple establece una regla de oro arquitectónica:
- **Capa funcional (controles y navegación):** Tab bars, toolbars, barras de navegación flotantes, botones de acción flotantes, sidebars, popovers y controles interactivos. **Aquí vive Liquid Glass.**
- **Capa de contenido:** Listas, tarjetas de ajustes, celdas de chat, artículos, feeds y bloques de texto. **Aquí NO debe usarse Liquid Glass.**

### 3. Por qué no todas las superficies deben usar Liquid Glass
1. **Competencia visual y ruido:** Si las tarjetas de contenido también refractan y tienen bordes especulares, el usuario pierde la jerarquía entre "lo que leo/consumo" y "los controles para navegar".
2. **Prohibición de *Glass-on-Glass*:** Apple prohíbe explícitamente apilar superficies de Liquid Glass unas sobre otras (por ejemplo, una tarjeta de cristal con botones de cristal encima y una barra flotante de cristal delante), porque la doble refracción enturbia la física óptica y destruye la legibilidad.
3. **Economía visual en fondos uniformes:** Un cristal sin contenido rico detrás (como una lista sobre un fondo sólido) no tiene qué refractar; solo muestra bordes brillantes y pérdida de contraste.

---

## B. Materiales y variantes en Apple

| Material / Variante | Uso principal en iOS 26 / macOS Tahoe | Comportamiento óptico y cromático |
| :--- | :--- | :--- |
| **Liquid Glass Regular** (`.regular`) | Predeterminado para tab bars, toolbars, sidebars, alertas y popovers estándar. | Combina refracción moderada, **blur adaptativo** y ajuste automático de luminosidad/vibrancy para garantizar legibilidad sobre cualquier fondo (claro u oscuro) sin configuración manual extra. |
| **Liquid Glass Clear** (`.clear`) | Controles flotantes sobre **contenido multimedia rico** (reproductores de vídeo, visores de fotos, mapas, Apple Music Now Playing). | Mayor transparencia y refracción más visible, con difusión mínima. Si el contenido detrás es muy luminoso, Apple exige añadir una capa de oscurecimiento (*dimming*) aproximada del **35%** para proteger el contraste de iconos y texto. |
| **Materiales translúcidos convencionales (Blur / Frosted)** | Fondos de hojas modales, paneles auxiliares, cabeceras integradas cuando se desplaza el contenido. | Desenfoque gaussiano + tinte semitransparente + *vibrancy* sin distorsión óptica de lente ni aberración cromática agresiva. Prioriza lectura rápida de listas o menús con múltiples filas de texto. |
| **Materiales de contenido y superficies sólidas** | Celdas de listas, tarjetas agrupadas de Ajustes, burbujas de mensajes, fondos de lectura. | Opacos o con tinte limpio de alto contraste. Cero refracción, cero reflejos especulares en bordes. |

> **Regla de Apple:** No mezclar `.regular` y `.clear` de forma arbitraria dentro de un mismo grupo de controles.

---

## C. Adaptación contextual

Apple no utiliza parámetros ópticos fijos para todos los escenarios; el material se adapta continuamente según lo que tiene detrás:

1. **Fondo claro uniforme:**
   - Aumenta sutilmente el tinte claro/neutro y reduce el brillo del *rim highlight* blanco (que sobre blanco puro sería invisible o ruido).
   - La profundidad se apoya en **sombras externas suaves** y un ligero contraste tonal, no en reflejos blancos intensos.
2. **Fondo oscuro uniforme:**
   - Evita convertirse en una "mancha gris" usando **luminosidad adaptativa**, un tinte oscuro muy contenido y un *rim highlight* sutil en el borde superior (simulando luz cenital).
   - Sin contenido detrás, prioriza **blur suave + tinte + sombra de elevación** frente a refracción extrema.
3. **Fotografías y vídeos:**
   - Aquí brilla la variante `.clear` o `.regular` con menor blur: la refracción en los bordes curvos de la cápsula deforma suavemente los colores y texturas al hacer scroll.
   - Si la foto es muy brillante, entra en juego el *dimming* adaptativo (~35% en `.clear`) para mantener contraste WCAG en iconos y etiquetas.
4. **Colores saturados o poco contraste:**
   - *Vibrancy* controlada: los colores del fondo se filtran y equilibran en luminancia para evitar que un rojo o azul neón contamine el texto del menú.
   - Se evitan tintes hexadecimales rígidos de marca sobre el cristal para no chocar con el color absorbido del fondo.

---

## D. Jerarquía visual y lecciones clave para PatataGram

1. **Geometría concéntrica:** Los radios de curvatura de controles internos, cápsulas y hojas deben ser concéntricos respecto al contenedor padre y a las esquinas de la pantalla.
2. **Accesibilidad y fallbacks:** Apple respeta automáticamente *Reduce Transparency*, *Increase Contrast* y *Reduce Motion*, degradando hacia superficies más opacas y desactivando físicas de inclinación/resorte.
3. **Diferencia crítica entre diseño e implementación:**
   - Apple ejecuta esto a nivel de compositor del sistema (CoreAnimation / Metal con análisis de luminancia del backdrop en tiempo real).
   - En Android (Views + `RenderNode` + `RuntimeShader` AGSL), nuestro motor debe **emular esa jerarquía mediante presets diferenciados por rol de superficie y adaptación al escenario**, en lugar de aplicar el mismo shader de barra flotante a toda la app.
