# 01 — Inventario de Archivos Examinados

Todos los archivos fueron descargados exclusivamente en un directorio temporal externo (`scratch/skernelsu_ref`) para análisis de solo lectura. Ningún archivo fue copiado al repositorio de PatataGram.

| Archivo de Referencia (`doubledashdot/sKernelSU@master`) | Tamaño | Propósito Observado |
|---|---:|---|
| `LICENSE` | 35,149 B | Licencia raíz **GNU General Public License v3.0**. |
| `manager/gradle/libs.versions.toml` | 6,016 B | Catálogo de dependencias (`miuix = 0.9.5-rc06`, Compose BOM, etc.). |
| `manager/app/build.gradle.kts` | 8,830 B | Configuración Gradle del Manager (`compose = true`). |
| `ui/MainActivity.kt` | 30,028 B | Integración de `layerBackdrop` sobre `HorizontalPager` y `Scaffold(bottomBar)`. |
| `ui/component/FloatingBottomBar.kt` | 20,909 B | Cápsula flotante, lente móvil, `EdgeStroke`, rubber-band y doble capa. |
| `ui/component/bottombar/BottomBarMiuix.kt` | 7,092 B | Conexión con `BottomBarDestination`, badges y fallback `GlassNavigationBar`. |
| `ui/component/liquid/Lens.kt` | 7,490 B | Efecto AGSL de lente SDF con refracción y aberración cromática opcional. |
| `ui/component/liquid/CombinedBackdrop.kt` | 1,461 B | Composición secuencial de dos `Backdrop`. |
| `ui/component/liquid/InnerShadow.kt` | 5,117 B | Sombra interna mediante `GraphicsLayer` + `BlurEffect` + `BlendMode.Clear`. |
| `ui/component/liquid/Vibrancy.kt` | 439 B | Realce de saturación (`saturation = 1.5f`) vía `colorControls`. |
| `ui/component/miuix/animation/DampedDragAnimation.kt` | 5,805 B | Animaciones spring de valor, velocidad, presión y escala X/Y. |
| `ui/component/miuix/animation/InteractiveHighlight.kt` | 4,362 B | Destello táctil radial AGSL con mezcla `BlendMode.Plus`. |
| `ui/component/miuix/modifier/DragGestureInspector.kt` | 2,729 B | Inspector de gestos de arrastre en `PointerEventPass.Initial`. |
