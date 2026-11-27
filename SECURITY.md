# Política de seguridad (Security Policy)

## Reportar una vulnerabilidad

Si detectas una vulnerabilidad de seguridad en **PatataGram**, **no la publiques en un Issue público**.

Envía un reporte privado al mantenedor a través de los canales privados de GitHub (*Security Advisories* en `ishigami98/PatataGram` si están habilitados) o contactando directamente con `@ishigami98`.

Incluye en tu reporte:

- Descripción técnica del problema y su impacto potencial.
- Versión afectada de PatataGram.
- Pasos para reproducir el fallo.

> [!CAUTION]
> **Nunca incluyas** credenciales reales, `API Hash`, tokens de sesión, archivos `local.properties`, claves de firma ni datos personales de terceros en reportes públicos o capturas de pantalla.

## Buenas prácticas del proyecto

- El `PATATAGRAM_API_HASH` nunca debe formar parte del código versionado; se inyecta localmente mediante `local.properties` o variables de entorno.
- Las compilaciones `release` y `standalone` exigen un keystore privado configurado fuera del repositorio (`signing/keystore.properties` o variables `PATATA_*`).
