# 13 — Adaptive Layout Strategy

## 1. Umbrales en dp y justificación
`PatataAdaptiveLayoutHelper` define tres clases de ancho de ventana:

| Clase | Ancho disponible | Comportamiento de interfaz | Justificación |
|---|---|---|---|
| **NARROW** | `< 600dp` | Interfaz telefónica de una sola columna (`isTablet = false`). | Estándar Android `WindowSizeClass` Compact; evita comprimir listas y chats lado a lado en ventanas estrechas. |
| **COMPACT** | `600dp – 719dp` | Modo tablet compacto de columna única (`isTablet = true`, `tabletFullSize = true`). | Aprovecha paneles flotantes y proporciones de tablet sin dividir en dos columnas demasiado estrechas. |
| **TWO-COLUMN / EXPANDED** | `>= 720dp` (`EXPANDED >= 840dp`) | Diseño de dos columnas (`tabletFullSize = false`): lista de chats a la izquierda (`max(320dp, 35%)`) y conversación/contenido a la derecha (`>= 400dp`). | `320dp` lista + `400dp` chat = `720dp` mínimo para lectura cómoda sin truncado excesivo. |

## 2. Comportamiento al redimensionar
Si una ventana de tablet o DeX se estrecha por debajo de `720dp`, `shouldUseTwoColumnSplit` devuelve `false` y conmuta a columna única (`tabletFullSize = true`); si baja de `600dp`, pasa a UI telefónica. Al ensancharse nuevamente, recupera las dos columnas sin reiniciar la aplicación.
