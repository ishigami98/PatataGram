# 10 — Sistema de Temas y Color en `blur3`

`VERIFICADO` Análisis de `BlurredBackgroundColorProviderThemed.java`, `BlurredBackgroundProviderBuilder.java`, `BlurredBackgroundProviderImpl.java` y `PatataConfig.java`.

---

## 1. Proveedores de Color y Transparencia

1. **`BlurredBackgroundColorProviderThemed.java:15-52`:**
   - Toma un `backgroundColorId` (`Theme.key_*`) y un `alpha` por defecto: **`0.85f` si `FLAG_LIQUID_GLASS` está activo, o `0.76f` si no**.
   - Determina modo oscuro mediante `AndroidUtilities.computePerceivedBrightness(color) < 0.721f`.
   - En oscuro: `strokeColorTop = 0x28FFFFFF`, `strokeColorBottom = 0x14FFFFFF`, `shadowColor = 0`.
   - En claro: `strokeColorTop = 0xFFFFFFFF`, `strokeColorBottom = 0xFFFFFFFF`, `shadowColor = 0x20000000`.
2. **`BlurredBackgroundProviderImpl.java:20-95`:**
   - `mainTabs` y `topPanel` usan `solveSrcColor(colorBg, colorTarget, alpha)` con `Theme.key_windowBackgroundWhite` y `Theme.key_glass_targetMainTabs` / `Theme.key_glass_targetMainTopPanel`, además de strokes sutiles (`0x11000000`/`0x06FFFFFF` arriba, `0x20000000`/`0x11FFFFFF` abajo, ancho `dpf2(0.4f)`).
   - `emojiViewButton`, `counterMini`, `messageMenuBackground` definen paletas específicas.
3. **`BlurredBackgroundDrawableRenderNode.java:137-143`:**
   - Si `Color.alpha(backgroundColor) == 255`, dibuja color sólido y **omite** `renderNodeFill` (ahorrando el shader y el blur cuando el tema es opaco).
   - Si `liquidGlassEffect != null`, el color semitransparente se pasa como `foreground_color_premultiplied` al shader `liquid_glass_shader.agsl`, que lo compone con `srcOver(...)` tras refractar.
   - Si `liquidGlassEffect == null`, `c.drawColor(backgroundColor)` se dibuja sobre `renderNodeFill`.

---

## 2. Integración con Temas de PatataGram (`VERIFICADO`)

PatataGram soporta 4 modos en `PatataConfig.java:40-43`:
- `THEME_MODE_SYSTEM` (0)
- `THEME_MODE_TWILIGHT` (1 — `twilight.attheme`)
- `THEME_MODE_COTTON_CANDY` (2 — `cotton_candy.attheme`)
- `THEME_MODE_MATERIAL_YOU` (3)

Cualquier tema que defina `Theme.key_windowBackgroundWhite` o `Theme.key_glass_targetMainTabs` con colores personalizados alimenta automáticamente `BlurredBackgroundProviderImpl` y `BlurredBackgroundColorProviderThemed` cuando se invoca `updateColors()`. Sin embargo, en `Cotton Candy` / `Twilight` / `Material You`, si `alpha = 0.85f` en modo Liquid Glass es demasiado opaco para resaltar el efecto refractivo, `PatataGlassEngine` deberá ofrecer presets de transparencia ajustados por tema sin comprometer la legibilidad WCAG.
