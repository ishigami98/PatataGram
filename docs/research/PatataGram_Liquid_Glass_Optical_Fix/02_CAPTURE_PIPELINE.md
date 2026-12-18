# 02 — Capture Pipeline

## 1. Nueva fuente nítida para la lupa (`magnifierBackdropView`)
- En `MainTabsActivity.createView()`, se mantiene `iBlur3SourceTabGlass` para `tabsViewBackground` (el fondo pill de la barra) y el perfil `FROST`, y se añade:
  `tabsView.setMagnifierBackdropView(viewPager, contentView);`
- `viewPager` contiene en tiempo real y a resolución 1:1 nativa los fragmentos visibles (`DialogsActivity`, `ContactsActivity`, `CallLogActivity`, `SettingsActivity`, `ProfileActivity`).

## 2. Captura acotada y sin recursión en `MainTabsLayout`
Dentro de `drawExtremeAgslLens`:
1. `lensFillNode.setPosition(0, 0, w, h)` recibe el color base `Theme.key_windowBackgroundWhite`.
2. Se calcula la posición `(vpX, vpY)` de `magnifierBackdropView` respecto a `glassBackdropRoot` (`contentView`).
3. Bajo guarda `isCapturingBackdrop = true` (y `try/finally`):
   - `fc.translate(vpX - l, vpY - t)`
   - `fc.clipRect(l - vpX, t - vpY, l - vpX + w, t - vpY + h)`
   - `magnifierBackdropView.draw(fc)`
4. `viewPager` es hermano inferior de `tabsViewWrapper` y `floatingLensOverlay`, por lo que la lente **nunca** se captura a sí misma.
