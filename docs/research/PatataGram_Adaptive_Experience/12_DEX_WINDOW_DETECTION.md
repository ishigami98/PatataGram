# 12 — DeX and Window Detection

## 1. Diagnóstico del problema original
En Telegram 13.0.2:
1. `AndroidUtilities.isTabletForce()` consultaba únicamente `ApplicationLoader.applicationContext.getResources().getBoolean(R.bool.isTablet)`, ligado a `smallestScreenWidthDp` del contexto global de aplicación. En un teléfono conectado a Samsung DeX, `sw < 600dp` seguía devolviendo `false` aunque la ventana tuviera más de `1000dp` de ancho.
2. `LaunchActivity.setupActionBarLayout()` y `checkLayout()` desactivaban el diseño de dos columnas siempre que `AndroidUtilities.isInMultiwindow` era `true` (caso habitual en DeX y modo ventana libre).

## 2. Detección basada en ancho real (`PatataAdaptiveLayoutHelper`)
`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataAdaptiveLayoutHelper.java` utiliza únicamente APIs públicas de Android:
- **API 30+:** `WindowManager.getCurrentWindowMetrics().getBounds().width() / density`.
- **Respaldo (< API 30 / override):** `Configuration.screenWidthDp` y `AndroidUtilities.displaySize.x / density`.
- No comprueba marca Samsung, modelo de dispositivo ni APIs privadas de DeX, por lo que funciona igual en Samsung DeX, modo escritorio de Android y monitores externos genéricos.
