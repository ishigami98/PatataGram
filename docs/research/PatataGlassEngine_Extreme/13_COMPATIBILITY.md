# 13 — Compatibility

## 1. Matriz de compatibilidad por nivel de API Android
| Nivel de API | Capacidad gráfica | Comportamiento de `PatataGlassEngine` |
|---|---|---|
| **API 33+ (Android 13–17)** | `RuntimeShader` + `RenderEffect.createRuntimeShaderEffect` | Perfil `FULL` completo: refracción AGSL, dispersión cromática de 5 muestras, Fresnel, especular dual, sombra interna y lentes interactivas en `MainTabsLayout` / `GlassTabsView`. |
| **API 31–32 (Android 12 / 12L)** | `RenderNode` + `RenderEffect.createBlurEffect` (sin `RuntimeShader`) | Perfil `FROST`: desenfoque nativo `RenderEffect`, `PatataInnerShadowHelper` con `TileMode.DECAL`, bordes especulares en Canvas y físicas de resorte completas. |
| **API < 31** | Canvas / PorterDuff estándar | Perfil `TINT`: cápsula translúcida sin `RenderEffect`, conservando la navegación y las animaciones `SpringAnimation` sin caídas ni excepciones. |

## 2. Consideraciones para dispositivos de referencia
- **Samsung Galaxy S20 FE (SM-G780G, Snapdragon 865, Adreno 650, Android 16 / API 36):** soporta `FULL` con AGSL completo. El control de `PatataLiquidGlassDispersionDesc` permite al usuario desactivar la dispersión si desea reducir el ancho de banda de muestreo.
- **Samsung Galaxy Tab S10 FE (SM-X520, Exynos 1580, Xclipse 540, Android 17):** soporta `FULL` con AGSL completo. Las coordenadas negativas en scroll (como `-dp(48)` en `DialogsActivity`) quedaron protegidas tras corregir `roundDown`/`roundUp` (`Math.floor`/`Math.ceil`) en `DownscaleScrollableNoiseSuppressor.java`.

## 3. Estado de verificación
- La verificación realizada hasta este punto es **estática** sobre el código fuente.
- La compilación y las pruebas físicas en ambos dispositivos quedan pendientes de ejecución manual por el usuario.
