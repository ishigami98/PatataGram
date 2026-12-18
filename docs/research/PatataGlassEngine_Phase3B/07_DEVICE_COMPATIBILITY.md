# 07 — Compatibilidad con Dispositivos de Referencia

- **Samsung Galaxy S20 FE (`SM-G780G`, Snapdragon 865, Adreno 650, Android 16, hasta 120 Hz):**
  - En listas dinámicas pesadas (`CHAT_LIST`, `DIALOGS_LIST`, `ADMIN_LOG_LIST`), si `AndroidUtilities.screenRefreshRate >= 90f`, `PatataCapturePolicy` selecciona `k = 2` en `FULL` (reduciendo un 75% teórico los píxeles de captura inicial respecto a `k = 1`), mientras mantiene `k = 1` en superficies pequeñas/estáticas (`MAIN_TABS`, `EMOJI_PICKER`).
- **Samsung Galaxy Tab S10 FE (`SM-X520`, Exynos 1580, Xclipse 540, Android 17, gran superficie):**
  - Al cumplirse `AndroidUtilities.isTablet()`, `PatataCapturePolicy` selecciona `k = 2` en listas dinámicas en `FULL` y `k = 4` en `FROST` (`k = 2` en barras pequeñas).
- *Nota:* Las métricas reales de FPS, temperatura y consumo en ambos dispositivos permanecen `NO VERIFICABLE` hasta la ejecución física tras compilación manual.
