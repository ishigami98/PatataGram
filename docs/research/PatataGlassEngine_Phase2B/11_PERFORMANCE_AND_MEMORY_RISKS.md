# 11 — Riesgos de Rendimiento y Memoria en Dispositivos de Referencia

**Nota:** Todas las métricas de FPS, temperatura y consumo energético son `NO VERIFICABLE` sin pruebas físicas en cada dispositivo.

---

## 1. Samsung Galaxy S20 FE (`SM-G780G` — Snapdragon 865, Adreno 650, hasta 120 Hz, Android 16)

- **Presupuesto de frame a 120 Hz:** `8.33 ms` por frame.
- **Riesgos principales en `FULL`:**
  - Captura `k = 1` en `ChatActivity` durante scroll rápido con multimedia/stickers + recreación de `RenderEffect` en animaciones.
  - Dispersión RGB (3x `img.eval`) en bordes curvos si se activa por defecto a 120 Hz.
  - Calentamiento y throttling térmico en sesiones prolongadas de scroll.
- **Mitigación diseñada:** Usar `k = 2` en listas dinámicas cuando `screenRefreshRate >= 90f`, desactivar dispersión RGB por defecto a 120 Hz (opcional para el usuario), y ofrecer `FROST` (`k = 4`) y `TINT` como alternativas ligeras.

---

## 2. Samsung Galaxy Tab S10 FE (`SM-X520` — Exynos 1580, Xclipse 540, Gran Superficie, Android 17)

- **Riesgos principales en `FULL`:**
  - Mayor área total en píxeles de `ActionBar`, barra inferior y panel derecho (`rightSlidingDialogContainer`).
  - En modo tablet dos columnas, `DialogsActivity` (`líneas 2724, 2772`) marca `hash.unsupported()` cuando `TopicsFragment` está visible, forzando re-grabación continua.
  - Redimensionado frecuente en multi-window / split-screen.
- **Mitigación diseñada:** Aplicar `k = 2` en `FULL` cuando `AndroidUtilities.isTablet()` es `true`, implementar hash real para `TopicsFragment` en el panel derecho, y validar en Xclipse 540 el coste de `RuntimeShader` + Fresnel/Specular.
