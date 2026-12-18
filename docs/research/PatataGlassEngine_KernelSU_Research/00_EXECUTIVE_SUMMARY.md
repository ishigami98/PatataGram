# 00 — Executive Summary: Investigación de sKernelSU Liquid Glass

**Referencia estudiada:** `doubledashdot/sKernelSU` (`manager/app/src/main/java/me/weishu/kernelsu/ui/`)  
**Proyecto destino:** PatataGram (`yulexgram-dev`, Telegram Android 13.0.2, GPL-2.0-only, Android Views + Java + AGSL)  
**Naturaleza:** Investigación técnica y diseño clean-room (sin copia de código ni modificación productiva).

---

## 1. Conclusión Principal

`VERIFICADO` La implementación Liquid Glass del Manager de sKernelSU combina **Jetpack Compose**, la librería **Miuix** (`top.yukonga.miuix.kmp:miuix-*-android:0.9.5-rc06`, Apache 2.0) y primitivas adaptadas de **Kyant0/AndroidLiquidGlass** (Apache 2.0) dentro de un repositorio **GPL-3.0**.

- **Restricción legal estricta:** Ni el código de sKernelSU (**GPL-3.0**) ni las librerías Miuix / AndroidLiquidGlass (**Apache 2.0**) pueden incorporarse a PatataGram (**GPL-2.0-only**). Además, todo el stack de referencia depende de Jetpack Compose (`GraphicsLayer`, `Modifier.Node`), incompatible con la arquitectura Android Views + `RenderNode` de Telegram.
- **Viabilidad técnica clean-room:** **Todas** las técnicas visuales observables pueden reproducirse de forma **100% independiente** en PatataGram sobre la infraestructura ya construida (`blur3` + `GlassEngine` + `PatataGlassConfig` + `LiquidGlassEffect` + `androidx.dynamicanimation.animation.SpringAnimation`), respetando los tres perfiles `FULL`, `FROST` y `TINT`.

---

## 2. Técnicas Más Valiosas para Adaptar (Conceptos)

1. **Lente interactiva sobre doble backdrop (`CombinedBackdrop`):** La píldora indicadora refracta simultáneamente el fondo de la pantalla y una capa con las etiquetas/iconos en color acento, creando un efecto óptico de lupa activa al arrastrar o cambiar de pestaña.
2. **Física de resorte acoplada a velocidad (`DampedDragAnimation`):** Escala al pulsar (`pressProgress`), deformación elástica sutil proporcional a la velocidad horizontal (`squash & stretch`), y micro-desplazamiento elástico (*rubber band*) de la barra completa.
3. **Sombra interna (`InnerShadow`) + Brillo especular en el bisel + Realce de saturación (`Vibrancy`):** Dan profundidad tridimensional a la lente sin depender de fondos oscuros.
4. **Iluminación táctil interactiva (`InteractiveHighlight`):** Destello radial suave que sigue el punto de contacto.

---

## 3. Índice de Informes (`docs/research/PatataGlassEngine_KernelSU_Research/`)

- `01_SOURCE_FILE_INVENTORY.md` — Inventario de los 13 archivos examinados.
- `02_LICENSE_AUDIT.md` — Auditoría de licencias (sKernelSU, Miuix, AndroidLiquidGlass).
- `03_FLOATING_BOTTOM_BAR_ANALYSIS.md` — Análisis de `FloatingBottomBar.kt` y `BottomBarMiuix.kt`.
- `04_LENS_AND_BACKDROP_ANALYSIS.md` — Análisis de `Lens.kt`, `CombinedBackdrop.kt` y `MainActivity.kt`.
- `05_INNER_SHADOW_AND_VIBRANCY.md` — Análisis de `InnerShadow.kt` y `Vibrancy.kt`.
- `06_ANIMATION_AND_GESTURES.md` — Análisis de `DampedDragAnimation.kt`, `InteractiveHighlight.kt`, `DragGestureInspector.kt`.
- `07_MIUIX_DEPENDENCY_ANALYSIS.md` — Módulos Miuix (`miuix-ui`, `miuix-blur`, `miuix-glass`) y separación respecto al Manager.
- `08_COMPARISON_WITH_PATATAGLASSENGINE.md` — Comparación con `blur3` + `GlassEngine` + `PatataGlassConfig`.
- `09_INDEPENDENT_ANDROID_VIEWS_DESIGN.md` — Diseño independiente en Android Views + `RenderNode` + `SpringAnimation`.
- `10_AGSL_IMPLEMENTATION_DESIGN.md` — Diseño clean-room de shaders AGSL (lente, dispersión opcional, highlight, rim).
- `11_PERFORMANCE_ANALYSIS.md` — Análisis de rendimiento en S20 FE y Tab S10 FE.
- `12_PROFILE_INTEGRATION.md` — Integración con `FULL`, `FROST` y `TINT`.
- `13_LICENSE_COMPATIBILITY.md` — Matriz de compatibilidad GPL-2.0-only.
- `14_IMPLEMENTATION_ROADMAP.md` — Hoja de ruta futura por etapas.
