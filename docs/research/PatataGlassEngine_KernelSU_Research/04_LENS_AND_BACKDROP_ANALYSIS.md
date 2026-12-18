# 04 — Análisis de `Lens.kt`, `CombinedBackdrop.kt` y `MainActivity.kt`

`VERIFICADO` Análisis conceptual de las primitivas de backdrop y composición.

---

## 1. `Lens.kt` (Refracción SDF en Lente)

- Requiere `RuntimeShader` (API 33+).
- Calcula la distancia firmada `sdRoundedRect` con 4 radios independientes (`cornerRadii`) y su gradiente analítico `gradSdRoundedRect` (más un término radial opcional `depthEffect * normalize(centeredCoord)`).
- En la banda del bisel (`-sd < refractionHeight`), calcula una curva circular `1.0 - sqrt(1.0 - x * x)` para desplazar las coordenadas `coord + d * grad`.
- Cuando `chromaticAberration > 0`, evalúa **7 muestras** (`red`, `orange`, `yellow`, `green`, `cyan`, `blue`, `violet` — **7x `content.eval(...)`**) ponderadas a lo largo del vector de refracción, moduladas por `(centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y)` en las esquinas.
  - *Nota crítica de rendimiento:* 7 evaluaciones de textura por píxel en el bisel tienen un coste GPU significativamente mayor que una evaluación única o una dispersión RGB de 3 canales.

---

## 2. `CombinedBackdrop.kt` y `MainActivity.kt` (Evitación de Recursión)

- `CombinedBackdrop` dibuja primero el backdrop de página (`first`) y encima el backdrop de contenido interno (`second`), permitiendo que un único efecto de lente posterior refracte ambas capas compuestas.
- **Evitación de recursión en `MainActivity.kt:461-471`:** El modificador `.layerBackdrop(backdrop)` se aplica exclusivamente al `HorizontalPager` (contenido de páginas), que es hermano de `bottomBar` dentro del `Scaffold`. La barra inferior nunca está dentro del subárbol capturado por `backdrop`, eliminando la posibilidad de auto-captura recursiva.
