# 00 — Executive Summary: PatataGram Floating Liquid Glass

## 1. Problemas raíz identificados en la auditoría
1. **Lente confinada dentro de la barra:**
   - La lente se dibujaba dentro de `MainTabsLayout.dispatchDraw()`, sujeta a sus propios límites (`0..width`, `0..height`), al `LAYER_TYPE_HARDWARE` activado por `animatorIsScaled` (`setScaleX/Y(1.019f)`), y al recorte de `tabsViewWrapper` (que no tenía `setClipChildren(false)`).
   - Además, los rectángulos `l, t, r, b` de la lente no crecían ni sobresalían verticalmente durante `lensPressProgress > 0`, y en reposo (`IDLE`) no se dibujaba ninguna lente AGSL.
2. **Pulsación prolongada + arrastre bloqueados en pestañas:**
   - `MainTabsActivity` mantenía `tabsView.addTabToIgnoreClick(...)` sobre `INDEX_CHATS`, `INDEX_CONTACTS`, `INDEX_PROFILE` y `INDEX_CALLS`, provocando que `ClickHelper.Delegate.needClickAt()` devolviera `false` en todas las pestañas excepto Ajustes.
   - Además, `MainTabsLayout.dispatchTouchEvent()` no cancelaba el toque de la vista hija (`ACTION_CANCEL`) al entrar en modo `isInLongPress`.

## 2. Solución implementada
- **Capa flotante independiente (`floatingLensOverlay`):** añadida a `contentView` en `MainTabsActivity` por encima de `tabsViewWrapper` (`setClickable(false)`, `setFocusable(false)`), invocando `tabsView.drawFloatingLens(canvas)` sin ningún recorte de barra ni capa hardware.
- **Expansión y elevación 3D:** al interactuar, la lente crece `+dp(28)` en ancho y sobresale `dp(18)` por encima y `dp(8)` por debajo de la barra, con sombra ambiental de elevación, `PatataInnerShadowHelper`, *squash & stretch*, *rubber-band* y magnificación óptica del backdrop + iconos subyacentes.
- **Navegación por pulsación prolongada y arrastre:** habilitada en las 5 pestañas (`Chats`, `Contactos`, `Ajustes`, `Llamadas`, `Perfil`) con retroalimentación háptica (`LONG_PRESS` y `CLOCK_TICK`), cancelación limpia de la pulsación corta al activar arrastre y confirmación al soltar.
