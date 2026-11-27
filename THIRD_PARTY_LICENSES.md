# Licencias de terceros (Third-Party Licenses)

PatataGram hereda las dependencias de Telegram para Android `13.0.2` sin añadir bibliotecas propietarias ocultas. A continuación se resumen las dependencias declaradas en el proyecto (`build.gradle`, `TMessagesProj/build.gradle`, `TMessagesProj_App/build.gradle` y submódulos en `TMessagesProj/jni/`).

> [!NOTE]
> Algunas dependencias de plataforma (Google Play Services, Firebase, Play Integrity, ML Kit, reCAPTCHA, AndroidX Credentials Play Services y Huawei HMS) se rigen por los términos de licencia de sus respectivos SDKs y no por licencias OSI estándar. Su verificación completa depende del modo de distribución elegido.

## 1. Bibliotecas AndroidX y Kotlin

| Componente | Licencia |
| :--- | :--- |
| AndroidX (`core`, `palette`, `exifinterface`, `dynamicanimation`, `sharetarget`, `interpolator`, `biometric`, `webkit`, `car.app`, `mediarouter`, `credentials`) | Apache License 2.0 |
| `coreLibraryDesugaring` (`com.android.tools:desugar_jdk_libs`) | GNU GPL v2 with Classpath Exception |
| `org.jetbrains.kotlin:kotlin-gradle-plugin` | Apache License 2.0 |

## 2. Bibliotecas Java / Android de terceros

| Dependencia | Uso principal | Licencia |
| :--- | :--- | :--- |
| `io.noties.markwon` (`core`, `ext-strikethrough`, `ext-tables`, `html`, `inline-parser`, `ext-latex`) | Renderizado Markdown y LaTeX | Apache License 2.0 |
| `ru.noties:jlatexmath-android` / `jlatexmath` | Fórmulas matemáticas | GNU GPL v2 with Classpath Exception |
| `com.google.code.gson:gson` | Serialización JSON | Apache License 2.0 |
| `com.google.guava:guava` | Utilidades Java | Apache License 2.0 |
| `com.google.zxing:core` | Lectura y generación de códigos QR | Apache License 2.0 |
| `com.neovisionaries:nv-websocket-client` | Cliente WebSocket | Apache License 2.0 |
| `org.nanohttpd:nanohttpd` | Servidor HTTP local embebido | BSD-3-Clause |
| `com.googlecode.mp4parser:isoparser` | Procesamiento de contenedores MP4 | Apache License 2.0 |
| `com.stripe:stripe-android` | Integración de pagos heredada | MIT License |
| `TMessagesProj_Modules:media3` | Reproducción multimedia (ExoPlayer / Media3) | Apache License 2.0 |

## 3. SDKs de Google y plataformas móviles

| Dependencia | Licencia / Términos |
| :--- | :--- |
| Google Play Services (`maps`, `auth`, `vision`, `wearable`, `location`, `wallet`, `cast-framework`, `safetynet`) | Google APIs Terms of Service / Android SDK License |
| Firebase (`firebase-messaging`, `firebase-datatransport`, `firebase-appindexing`) | Apache-2.0 / Google APIs Terms of Service |
| Google Play Integrity (`com.google.android.play:integrity`) | Play Core Software Development Kit Terms of Service |
| Google reCAPTCHA (`com.google.android.recaptcha:recaptcha`) | Google APIs Terms of Service |
| Google ML Kit (`language-id`, `play-services-mlkit-*`) | Google APIs Terms of Service |
| Google Play Billing (`com.android.billingclient:billing`) | Google Play Billing Library Terms |

## 4. Componentes nativos C/C++ (`TMessagesProj/jni/`)

| Componente | Licencia |
| :--- | :--- |
| `tdlib/td` | Boost Software License 1.0 (BSL-1.0) |
| `ffmpeg` | GNU LGPL v2.1+ / GPL |
| `boringssl` | OpenSSL / ISC / BSD-style |
| `dav1d`, `libvpx`, `libyuv`, `ogg`, `opus`, `opusfile`, `libsrtp`, `pffft`, `rnnoise`, `libevent`, `webrtc` | BSD / ISC / MIT (según archivos `LICENSE` y `README.chromium` internos) |
| `openh264` | BSD-2-Clause |
| `abseil-cpp`, `wasm-micro-runtime (wamr)` | Apache License 2.0 |
| `boost-regex` | Boost Software License 1.0 |
| `tgcalls`, `tlottie`, `wallet-engine`, `libprisma` | Licencias heredadas del código oficial de Telegram |
