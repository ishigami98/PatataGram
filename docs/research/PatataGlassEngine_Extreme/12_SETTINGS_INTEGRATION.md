# 12 — Settings Integration

## 1. Nuevas preferencias en `PatataConfig.java`
Se añadieron 5 claves persistentes en `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`:
- `KEY_GLASS_REFRACTION_INTENSITY` (por defecto `0.90f`)
- `KEY_GLASS_FRESNEL_INTENSITY` (por defecto `0.85f`)
- `KEY_GLASS_SPECULAR_INTENSITY` (por defecto `0.80f`)
- `KEY_GLASS_INNER_SHADOW_INTENSITY` (por defecto `0.35f`)
- `KEY_GLASS_DISPERSION_ENABLED` (por defecto `true`)

`PatataGlassConfig.java` expone los getters correspondientes, incluyendo `getFresnelExponent()` (`2.4f`) y `getDispersionIntensity()` (`0.45f` si está habilitada y el perfil usa AGSL; `0f` en caso contrario).

## 2. Controles en `PatataSettingsActivity.java`
En `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java` se añadieron dos controles dentro de la sección de apariencia / Liquid Glass:
- **`ITEM_GLASS_DISPERSION` (`UItem.asCheck`):** activa o desactiva la dispersión cromática en bordes, con su descripción mostrada mediante `UItem.asShadow(...)` (verificando previamente que `UItem.asCheck` solo dispone de sobrecargas `(CharSequence)` y `(int, CharSequence)`).
- **`ITEM_GLASS_INTENSITY`:** selector cíclico de intensidad con tres presets: **Balanced**, **Expressive** y **Extreme**, ajustando de forma coordinada los parámetros de refracción, Fresnel, especular y sombra interna.

## 3. Recursos de idioma (`strings.xml`)
Se agregaron las cadenas localizadas en inglés (`TMessagesProj/src/main/res/values/strings.xml`) y español (`TMessagesProj/src/main/res/values-es/strings.xml`), incluyendo `PatataLiquidGlassDispersionDesc` y las etiquetas de los presets de intensidad.
