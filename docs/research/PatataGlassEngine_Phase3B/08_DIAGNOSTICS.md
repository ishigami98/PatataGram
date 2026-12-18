# 08 — Instrumentación de Diagnóstico (`PatataGlassDiagnostics`)

**Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataGlassDiagnostics.java`

- Desactivada por defecto (`enabled = false`); cuando está desactivada, todas las llamadas retornan inmediatamente sin asignación ni escritura de logs.
- Cuando se activa (`PatataGlassDiagnostics.setEnabled(true)`), registra:
  - Perfil (`PatataGlassProfile`), Tier (`PatataGlassQualityTier`), tipo de superficie (`PatataSurfaceType`), escala `k`, dimensiones lógicas (`W x H`), dimensiones físicas de captura (`W/k x H/k`), `allowNoiseSuppress`, `reason`, contador de capturas y contadores `effectUpdated` / `effectSkipped` de `LiquidGlassEffect`.
- Sin datos sensibles ni logs por frame por defecto.
