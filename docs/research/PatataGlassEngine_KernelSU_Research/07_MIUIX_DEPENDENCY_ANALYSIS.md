# 07 — Análisis de Dependencias Miuix

`VERIFICADO` en `manager/gradle/libs.versions.toml` (`miuix = "0.9.5-rc06"`) y `FloatingBottomBar.kt` / `BottomBarMiuix.kt`.

---

## 1. Separación: Qué Viene de Miuix vs. Qué Pertenece al Manager

| Procedencia | Módulos / Símbolos | Rol |
|---|---|---|
| **Miuix (`top.yukonga.miuix.kmp:*`, Apache 2.0)** | `miuix-ui-android`, `miuix-blur-android`, `miuix-glass-android`, `miuix-icons-symbol-android`, `miuix-nav-android`, `miuix-preference-android` | Provee `Backdrop`, `LayerBackdrop`, `rememberLayerBackdrop`, `Modifier.layerBackdrop`, `Modifier.drawBackdrop`, `blur(...)`, `colorControls(...)`, `runtimeShaderEffect(...)`, `EdgeStroke`, `drawEdgeStroke`, `rememberDeviceTilt`, `GlassNavigationBar`, `isRuntimeShaderSupported()`. |
| **Código del Manager (sKernelSU, GPL-3.0)** | `FloatingBottomBar.kt`, `BottomBarMiuix.kt`, `MainActivity.kt` | Orquesta la barra flotante, la doble capa `tabsBackdrop`, la integración con `MainPagerState` y badges. |
| **Adaptado de `Kyant0/AndroidLiquidGlass` (Apache 2.0) dentro del Manager** | `Lens.kt`, `CombinedBackdrop.kt`, `InnerShadow.kt`, `Vibrancy.kt`, `DampedDragAnimation.kt`, `InteractiveHighlight.kt`, `DragGestureInspector.kt` | Implementa los shaders de lente, composición dual, sombra interna, realce y física de arrastre sobre las APIs de `miuix-blur`. |

---

## 2. Conclusión Técnica y Legal

- **Tecnología incompatible:** Toda la pila Miuix está acoplada a Jetpack Compose Multiplatform (`Modifier.Node`, `DrawScope`, `GraphicsLayer`), mientras PatataGram usa Android Views + `Canvas` + `RenderNode`.
- **Licencia incompatible:** Miuix (Apache 2.0) y sKernelSU (GPL-3.0) son incompatibles con `GPL-2.0-only`. **No** deben añadirse al proyecto.
