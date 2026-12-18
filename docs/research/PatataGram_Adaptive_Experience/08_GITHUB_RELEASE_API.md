# 08 — GitHub Release API

## 1. Endpoint oficial utilizado
`PatataUpdateManager` consulta exclusivamente la API oficial de GitHub Releases:
`https://api.github.com/repos/ishigami98/PatataGram/releases/latest`

Con cabeceras `Accept: application/vnd.github+json` y `User-Agent: PatataGram/<versionName>`, sin scraping HTML.

## 2. Campos procesados
- Release: `tag_name`, `name`, `body`, `html_url`, `draft`, `prerelease`.
- Assets: `name`, `content_type`, `size`, `browser_download_url`, `digest` (opcional).
- Si `draft == true` o `prerelease == true`, la release se descarta por defecto.

## 3. Selección explícita del asset APK
`selectBestReleaseApkAsset(JSONArray assets)` filtra estrictamente:
- Acepta únicamente assets `.apk` o `application/vnd.android.package-archive` con URL HTTPS perteneciente a `github.com` o `*.githubusercontent.com`.
- Excluye explícitamente archivos con `debug` en el nombre, `.zip` y `.tar.gz`.
- Si hay múltiples APKs válidos, puntúa prioridad para `patatagram`, `release`, `afat`, `universal` y coincidencia con `Build.SUPPORTED_ABIS`.
