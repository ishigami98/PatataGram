# 01 — Current Architecture Audit

## 1. Cadena de renderizado de la barra inferior
- `MainTabsActivity` crea `contentView` (`FrameLayout`) y añade:
  1. `viewPager` (`ViewPagerActivityPagerLayout`) con los fragmentos `TabFragmentDelegate`.
  2. `fadeView` (degradado inferior).
  3. `tabsViewWrapper` (`FrameLayout`) conteniendo `tabsView` (`MainTabsLayout`).
  4. `updateLayoutWrapper`.
- `iBlur3SourceTabGlass` (`BlurredBackgroundSourceRenderNode`) captura los fragmentos `TabFragmentDelegate` visibles en coordenadas de `contentView`.

## 2. Hallazgos sobre la implementación previa
1. `MainTabsLayout.dispatchDrawInternal` solo dibujaba la lente cuando `drawCustomSelector == true` (únicamente durante long-press), nunca en estado `IDLE` ni `SELECTED`.
2. Las coordenadas `l, t, r, b` se calculaban exactamente igual que la celda fija (`sWidth`, `sHeight`), sin expansión de radio ni desplazamiento vertical por encima de la barra.
3. `tabsView.addTabToIgnoreClick(...)` bloqueaba `ClickHelper` en `CHATS`, `CONTACTS`, `CALLS` y `PROFILE`.
