# 11 — Matriz Consolidada de Hallazgos y Riesgos Validados

| ID | Archivo / Método | Líneas | Tipo | Severidad | Certeza | Resumen |
|---|---|---|---|---|---|---|
| **PGE-P1-001** | `BlurredBackgroundSourceBitmap.beginRecording` | 83-95 | **BUG CONFIRMADO** | **P1** | `VERIFICADO` | `bitmapHeight` usa `width` en vez de `height`; compara `getWidth() != bitmapHeight`; `canvas.scale` invierte escala si `scale != 1`. |
| **PGE-P1-004** | `GlassEngine.registerDrawable` / `BaseFragment` | 56-58 / 259-286 | **BUG / FUGA CONDICIONAL** | **P1** | `VERIFICADO` | Sin `unregisterDrawable`, sin idempotencia y sin `destroy()` en `BaseFragment.onFragmentDestroy()`. Acumula referencias fuertes si se reconfigura `EmojiView` o si se migran celdas recicladas. |
| **PGE-P1-005** | `DownscaleScrollableNoiseSuppressor.<init>` | 38-48, 410-416 | **RIESGO DE RENDIMIENTO** | **P2** | `VERIFICADO` | `k = 1` en modo Liquid Glass captura a resolución 1:1 antes de reducir 4x4/8x8; impacto alto en pantallas grandes/tablets. |
| **PGE-P1-006** | `LiquidGlassEffect.update` + `.agsl` | 39-100 / 29-45 | **RIESGO / MEJORA** | **P2** | `VERIFICADO` | Recrea `RenderEffect` en cada frame animado de `center`/`size`; shader sin `clamp` explícito de `uv`. |
| **PGE-P1-007** | `DownscaleScrollableNoiseSuppressor.onScrolled` | 240-253 | **DEUDA / COMPROMISO** | **P2** | `VERIFICADO` | `allowNoiseSuppress = false` en 17 de 18 consumidores; activarlo globalmente forzaría `k = 1` sin Liquid Glass. |
| **PGE-P1-008** | `DialogsActivity` / `ChatActivity` / `MainTabsActivity` | Varias | **DEUDA ARQUITECTÓNICA** | **P2** | `VERIFICADO` | Invalidación manual paralela a `GlassEngine`; `hash.unsupported()` en `TopicsFragment` en tablets. |
| **PGE-P1-002** | `BlurredBackgroundSourceBitmap.draw` | 58-68 | **DEUDA TÉCNICA (NO BUG VISUAL)** | **P3** | `VERIFICADO` | `matrixForDraw` es código muerto; `bitmapMatrix` es correcta para coordenadas de fuente/padre. |
| **PGE-P1-003** | `BlurredBackgroundDrawableRenderNode.updateDisplayList` | 132 | **DEUDA TÉCNICA SIN BUG** | **P3** | `VERIFICADO` | `c.save()` redundante antes de `endRecording()`, inocuo por contrato de `RecordingCanvas`. |
| **PGE-P1-009** | `PatataConfig.isLiquidGlassSupported` vs `LiteModeSettingsActivity` | 706-708 / 630 | **INCONSISTENCIA UX** | **P3** | `VERIFICADO` | `PatataConfig` habilita Liquid Glass desde API 31 (donde solo hay blur GPU), mientras `LiquidGlassEffect` AGSL requiere API 33+. |
