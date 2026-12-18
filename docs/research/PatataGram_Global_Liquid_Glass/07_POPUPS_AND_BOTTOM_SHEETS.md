# 07 — Popups and Bottom Sheets

## 1. Menús emergentes (`ItemOptions`)
- En `ItemOptions.show()`, el `BlurredBackgroundDrawableViewFactory(scrimBlur3SourceBitmap)` que genera el fondo de menús contextuales y del selector de cuentas ahora invoca:
  `menuFactory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS));`
- En `BlurredBackgroundProviderImpl`, `messageMenuBackground` y `scrimMenuBackground` utilizan alfa translúcido calibrado (`0.48f` en modo claro / `0.52f` en modo oscuro cuando Liquid Glass PR #1 está activo), manteniendo legibilidad total de los ítems de menú junto con refracción periférica y borde especular 1dp.
- Los `BottomSheet` y `AlertDialog` estándar de Telegram se conservaron con sus superficies limpias donde no requieren refracción pesada, evitando interferir con textos densos o formularios.
