# Licencias de terceros (Third-Party Licenses)

PatataGram hereda las dependencias de Telegram para Android `13.0.2`. A continuación se resumen las dependencias declaradas en [build.gradle](build.gradle), [TMessagesProj/build.gradle](TMessagesProj/build.gradle), [TMessagesProj_App/build.gradle](TMessagesProj_App/build.gradle) y los submódulos en `TMessagesProj/jni/` y `TMessagesProj_Modules/`.

> [!NOTE]
> Algunas dependencias de plataforma (Google Play Services, Firebase, Play Integrity, ML Kit, reCAPTCHA, Play Billing) se rigen por los términos de servicio de sus respectivos SDKs y no por licencias OSI estándar. Las dependencias Maven cuyo POM no se ha inspeccionado localmente figuran marcadas como *pendiente de verificación*.

## 1. Submódulos nativos y librerías verificadas localmente en el repositorio

| Componente | Archivo de licencia verificado | Licencia |
| :--- | :--- | :--- |
| `tdlib/td` | `TMessagesProj/jni/td/LICENSE_1_0.txt` | Boost Software License 1.0 (BSL-1.0) |
| `ffmpeg` | `TMessagesProj/jni/third_party/ffmpeg/COPYING.LGPLv2.1` | GNU LGPL v2.1 |
| `boringssl` | `TMessagesProj/jni/third_party/boringssl/LICENSE` | Apache License 2.0 |
| `wasm-micro-runtime (wamr)` | `TMessagesProj/jni/third_party/wamr/LICENSE` | Apache License 2.0 |
| `TMessagesProj_Modules/media` | `TMessagesProj_Modules/media/LICENSE` | Apache License 2.0 |
| `libvpx` | `TMessagesProj/jni/third_party/libvpx/LICENSE` | BSD (The WebM Project) |
| `openh264` | `TMessagesProj/jni/third_party/openh264/LICENSE` | BSD-2-Clause |
| `dav1d` | `TMessagesProj/jni/third_party/dav1d/COPYING` | BSD-2-Clause |
| `opus` | `TMessagesProj/jni/third_party/xiph/opus/COPYING` | BSD-3-Clause |
| `libsrtp`, `pffft`, `jni_zero`, `libevent`, `ooura`, `spl_sqrt_floor`, `fft`, `g711`, `g722`, `portaudio`, `base64`, `sigslot` | Archivos `LICENSE` presentes en `TMessagesProj/jni/` | Licencias permisivas propias en cada subcarpeta |

## 2. Dependencias Gradle / Maven (metadatos pendientes de verificación offline)

| Componente | Estado de verificación |
| :--- | :--- |
| AndroidX (`core`, `palette`, `exifinterface`, `dynamicanimation`, `sharetarget`, `interpolator`, `biometric`, `webkit`, `car.app`, `mediarouter`, `credentials`) | Licencia estándar AOSP (Apache-2.0) — *POM no inspeccionado localmente* |
| `com.android.tools:desugar_jdk_libs` | *Pendiente de verificación de POM local* |
| `io.noties.markwon:*` y `jlatexmath` | *Pendiente de verificación de POM local* (ver aviso sobre `jlatexmath` en [build.gradle](build.gradle)) |
| `gson`, `guava`, `zxing`, `nv-websocket-client`, `nanohttpd`, `isoparser`, `stripe-android` | *Pendiente de verificación de POM local* |
| `abseil-cpp`, `boost-regex`, `libyuv`, `ogg`, `opusfile`, `rnnoise`, `tgcalls`, `tlottie`, `wallet-engine`, `libprisma` | *Archivo de licencia raíz no verificado individualmente en esta auditoría* |

## 3. SDKs de Google y plataformas móviles

| Dependencia | Términos aplicables |
| :--- | :--- |
| Google Play Services (`maps`, `auth`, `vision`, `wearable`, `location`, `wallet`, `cast-framework`, `safetynet`) | Google APIs Terms of Service / Android SDK License |
| Firebase (`firebase-messaging`, `firebase-datatransport`, `firebase-appindexing`) | Google APIs Terms of Service |
| Google Play Integrity (`com.google.android.play:integrity`) | Play Core SDK Terms of Service |
| Google reCAPTCHA (`com.google.android.recaptcha:recaptcha`) | Google APIs Terms of Service |
| Google ML Kit (`language-id`, `play-services-mlkit-*`) | Google APIs Terms of Service |
| Google Play Billing (`com.android.billingclient:billing`) | Google Play Billing Library Terms |
