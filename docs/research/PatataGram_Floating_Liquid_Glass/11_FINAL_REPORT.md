# 11 — Final Report: PatataGram Floating Liquid Glass

## 1. Por qué la lente permanecía dentro de la barra
1. Se dibujaba dentro de `MainTabsLayout.dispatchDraw()`, quedando recortada por `tabsViewWrapper` (sin `clipChildren=false`) y por la capa hardware (`LAYER_TYPE_HARDWARE`) activada cuando `MainTabsLayout` escalaba a `1.019f`.
2. Sus coordenadas `l, t, r, b` no crecían vertical ni horizontalmente con `lensPressProgress`, y en estado `IDLE` no se dibujaba.

## 2. Cómo se consigue ahora que sobresalga
- Se creó una vista superpuesta independiente (`floatingLensOverlay`) en `MainTabsActivity` encima de `tabsViewWrapper`, que invoca `tabsView.drawFloatingLens(canvas)` sin restricciones de recorte ni capa hardware de la barra.
- Al interactuar, la lente crece `+dp(28)` en ancho y sobresale `dp(18)` por encima y `dp(8)` por debajo de la barra, con sombra de elevación y sombra interna.

## 3. Magnificación óptica y composición
- `liquid_glass_shader.agsl` aplica transformación radial convexa en el centro (`magnification_intensity * domeProfile * curvature`) y refracción de Snell en bordes, modulada dinámicamente por `lensPressProgress` y `lensVelocityNorm`.
- `lensFillNode` compone el backdrop real (`iBlur3SourceTabGlass`) incluyendo la zona sobre la barra junto con las pestañas (`isRenderingTabsForLens = true`), evitando recursión.

## 4. Pulsación prolongada y arrastre
- Se retiró `addTabToIgnoreClick` de las pestañas en `MainTabsActivity`, habilitando `ClickHelper` en Chats, Contactos, Ajustes, Llamadas y Perfil.
- `MainTabsLayout.dispatchTouchEvent` cancela el clic de la vista hija (`ACTION_CANCEL`) al entrar en `isInLongPress`, acompaña el arrastre con `VelocityTracker` y háptica (`LONG_PRESS` / `CLOCK_TICK`), y confirma el destino al soltar.

## 5. Compilación y pruebas manuales pendientes
- Compilar manualmente con `./gradlew assembleAfatDebug` o `./gradlew assembleAfatRelease` y validar en dispositivo:
  1. Protrusión y magnificación óptica de la lente al mantener pulsado y arrastrar.
  2. Navegación por pulsación corta vs pulsación prolongada + arrastre en las 5 pestañas.
  3. Preservación de long-click en mensajes/chats, actualizador GitHub y modo DeX.
