package org.telegram.messenger.patatagram.translation;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.PatataConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Coordinador central del sistema de traducción integrado de PatataGram.
 *
 * Responsabilidades:
 * - Registro y resolución de proveedores de traducción (Google Translate Web y Telegram MTProto).
 * - Consulta y actualización de la caché LRU en memoria ({@link TranslationCache}).
 * - Entrega garantizada de resultados y errores en el hilo principal (UI thread).
 * - Catálogo de idiomas de destino compatibles y formateo localizado de nombres de idioma.
 */
public final class PatataTranslationManager {

    public static final class LanguageOption {
        public final String code;
        public final String nativeName;

        public LanguageOption(String code, String nativeName) {
            this.code = code;
            this.nativeName = nativeName;
        }
    }

    private static final PatataTranslationManager INSTANCE = new PatataTranslationManager();

    private final Map<String, TranslationProvider> providers = new LinkedHashMap<>();
    private final TranslationCache cache = new TranslationCache();
    private final List<LanguageOption> supportedLanguages;

    private PatataTranslationManager() {
        registerProvider(new GoogleTranslateWebProvider());
        registerProvider(new TelegramNativeTranslationProvider());

        List<LanguageOption> langs = new ArrayList<>();
        langs.add(new LanguageOption("es", "Español"));
        langs.add(new LanguageOption("en", "English"));
        langs.add(new LanguageOption("pt", "Português"));
        langs.add(new LanguageOption("fr", "Français"));
        langs.add(new LanguageOption("de", "Deutsch"));
        langs.add(new LanguageOption("it", "Italiano"));
        langs.add(new LanguageOption("ru", "Русский"));
        langs.add(new LanguageOption("ja", "日本語"));
        langs.add(new LanguageOption("ko", "한국어"));
        langs.add(new LanguageOption("zh-CN", "中文 (简体)"));
        langs.add(new LanguageOption("zh-TW", "中文 (繁體)"));
        langs.add(new LanguageOption("ar", "العربية"));
        langs.add(new LanguageOption("uk", "Українська"));
        langs.add(new LanguageOption("tr", "Türkçe"));
        langs.add(new LanguageOption("nl", "Nederlands"));
        langs.add(new LanguageOption("pl", "Polski"));
        langs.add(new LanguageOption("hi", "हिन्दी"));
        langs.add(new LanguageOption("id", "Bahasa Indonesia"));
        langs.add(new LanguageOption("vi", "Tiếng Việt"));
        langs.add(new LanguageOption("ca", "Català"));
        supportedLanguages = Collections.unmodifiableList(langs);
    }

    public static PatataTranslationManager getInstance() {
        return INSTANCE;
    }

    public void registerProvider(TranslationProvider provider) {
        if (provider != null && !TextUtils.isEmpty(provider.getId())) {
            providers.put(provider.getId(), provider);
        }
    }

    public TranslationProvider getProvider(String providerId) {
        TranslationProvider provider = providers.get(providerId);
        if (provider == null) {
            provider = providers.get(PatataConfig.PROVIDER_GOOGLE_WEB);
        }
        return provider;
    }

    public List<LanguageOption> getSupportedLanguages() {
        return supportedLanguages;
    }

    public void clearCache() {
        cache.clear();
    }

    public int getCacheSize() {
        return cache.size();
    }

    public TranslationCache getCache() {
        return cache;
    }

    /**
     * Comprueba si un texto contiene caracteres alfabéticos/ideográficos traducibles
     * (descarta cadenas vacías, solo espacios, números puros o emojis/símbolos aislados).
     */
    public boolean isTranslatableText(CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            return false;
        }
        String str = text.toString().trim();
        if (str.isEmpty()) {
            return false;
        }
        int len = str.length();
        for (int i = 0; i < len; ) {
            int cp = str.codePointAt(i);
            if (Character.isLetter(cp)) {
                return true;
            }
            i += Character.charCount(cp);
        }
        return false;
    }

    public String getProviderDisplayName(String providerId) {
        if (PatataConfig.PROVIDER_TELEGRAM_NATIVE.equals(providerId)) {
            return getString(R.string.PatataTranslateProviderTelegram);
        }
        return getString(R.string.PatataTranslateProviderGoogle);
    }

    public String getDisplayModeName(int displayMode) {
        if (displayMode == PatataConfig.TRANSLATE_DISPLAY_ONLY_TRANSLATION) {
            return getString(R.string.PatataTranslateDisplayOnlyTranslation);
        }
        return getString(R.string.PatataTranslateDisplayBoth);
    }

    public String getLanguageDisplayName(String languageCode) {
        if (TextUtils.isEmpty(languageCode)) {
            String sysCode = PatataConfig.getSystemOrAppLanguageCode();
            return LocaleController.formatString(
                    R.string.PatataTranslateTargetLangAutoFormat,
                    getLanguageDisplayName(sysCode)
            );
        }
        if ("auto".equalsIgnoreCase(languageCode) || "und".equalsIgnoreCase(languageCode)) {
            return getString(R.string.PatataTranslateLangAutoDetected);
        }
        for (int i = 0; i < supportedLanguages.size(); i++) {
            LanguageOption opt = supportedLanguages.get(i);
            if (opt.code.equalsIgnoreCase(languageCode)) {
                return opt.nativeName + " (" + opt.code.toUpperCase(Locale.ROOT) + ")";
            }
        }
        try {
            Locale currentLocale = LocaleController.getInstance().getCurrentLocale();
            Locale targetLocale = Locale.forLanguageTag(languageCode);
            String display = targetLocale.getDisplayLanguage(currentLocale != null ? currentLocale : Locale.getDefault());
            if (!TextUtils.isEmpty(display)) {
                return Character.toUpperCase(display.charAt(0)) + display.substring(1);
            }
        } catch (Throwable ignore) {
        }
        return languageCode.toUpperCase(Locale.ROOT);
    }

    /**
     * Determina si un código de idioma es nulo, vacío o representa un idioma aún no detectado.
     */
    public static boolean isUnknownLanguageCode(String languageCode) {
        if (TextUtils.isEmpty(languageCode)) {
            return true;
        }
        String trimmed = languageCode.trim();
        return trimmed.isEmpty()
                || "auto".equalsIgnoreCase(trimmed)
                || "und".equalsIgnoreCase(trimmed)
                || "none".equalsIgnoreCase(trimmed)
                || "?".equals(trimmed);
    }

    /**
     * Obtiene el emoji de bandera correspondiente al código de idioma indicado (p. ej. el idioma original detectado).
     * Respeta variantes regionales explícitas (ej. en-GB, en-US, es-ES, es-MX, pt-BR, pt-PT, zh-CN, zh-TW)
     * y asigna banderas representativas consistentes a códigos base ISO 639-1.
     * Si el idioma no puede determinarse, devuelve el icono neutro 🌐 sin inventar una bandera ni usar el idioma destino.
     */
    public static String getLanguageFlagEmoji(String languageCode) {
        if (isUnknownLanguageCode(languageCode)) {
            return "🌐";
        }

        String normalized = languageCode.trim().replace('_', '-');
        String lower = normalized.toLowerCase(Locale.ROOT);

        if ("zh-hans".equals(lower) || "zh-cn".equals(lower) || "zh-sg".equals(lower)) {
            return countryCodeToFlagEmoji("CN");
        }
        if ("zh-hant".equals(lower) || "zh-tw".equals(lower)) {
            return countryCodeToFlagEmoji("TW");
        }
        if ("zh-hk".equals(lower) || "zh-mo".equals(lower)) {
            return countryCodeToFlagEmoji("HK");
        }

        String[] parts = normalized.split("-");
        String baseLang = parts.length > 0 ? parts[0].toLowerCase(Locale.ROOT) : lower;

        // Si existe subetiqueta regional ISO 3166-1 alpha-2 válida (ej. en-GB, en-US, es-MX, pt-PT), respetarla
        for (int i = 1; i < parts.length; i++) {
            String subtag = parts[i].toUpperCase(Locale.ROOT);
            if (subtag.length() == 2 && isAsciiAlpha(subtag.charAt(0)) && isAsciiAlpha(subtag.charAt(1))) {
                if ("UK".equals(subtag)) {
                    subtag = "GB";
                }
                return countryCodeToFlagEmoji(subtag);
            }
        }

        String countryCode = resolveRepresentativeCountryForLanguage(baseLang);
        if (!TextUtils.isEmpty(countryCode)) {
            return countryCodeToFlagEmoji(countryCode);
        }
        return "🌐";
    }

    /**
     * Obtiene el emoji de bandera para selectores del idioma de destino (con respaldo al idioma destino efectivo).
     */
    public static String getTargetLanguageFlagEmoji(String targetLanguageCode) {
        String effective = !isUnknownLanguageCode(targetLanguageCode)
                ? targetLanguageCode
                : PatataConfig.getEffectiveTargetLanguage();
        return getLanguageFlagEmoji(effective);
    }

    /**
     * Devuelve el código corto en mayúsculas del idioma original para mostrar entre paréntesis en el indicador de traducción.
     * Si el idioma es desconocido ("auto", "und", vacío), devuelve cadena vacía para no mostrar un código falso.
     */
    public static String getDisplayLanguageShortCode(String languageCode) {
        if (isUnknownLanguageCode(languageCode)) {
            return "";
        }
        String normalized = languageCode.trim().replace('_', '-');
        String lower = normalized.toLowerCase(Locale.ROOT);
        if ("zh-cn".equals(lower) || "zh-hans".equals(lower) || "zh".equals(lower) || "zh-sg".equals(lower)) {
            return "ZH";
        }
        if ("zh-tw".equals(lower) || "zh-hant".equals(lower)) {
            return "ZH-TW";
        }
        if ("zh-hk".equals(lower) || "zh-mo".equals(lower)) {
            return "ZH-HK";
        }
        int dashIdx = normalized.indexOf('-');
        String base = dashIdx > 0 ? normalized.substring(0, dashIdx) : normalized;
        if ("iw".equalsIgnoreCase(base)) {
            return "HE";
        }
        if ("in".equalsIgnoreCase(base)) {
            return "ID";
        }
        return base.toUpperCase(Locale.ROOT);
    }

    /**
     * Construye el encabezado indicador superior de mensaje traducido usando la bandera y el código
     * del idioma original detectado del mensaje:
     * ej. "🇺🇸 Traducido (EN)", "🇪🇸 Traducido (ES)", "🇨🇳 Traducido (ZH)", "🇧🇷 Traducido (PT)".
     * Cuando el idioma original no puede determinarse, devuelve el indicador neutro "🌐 Traducido".
     */
    public static String formatTranslatedIndicatorHeader(String sourceLanguageCode) {
        String flag = getLanguageFlagEmoji(sourceLanguageCode);
        String label = LocaleController.getString(R.string.PatataContinuousTranslatedLabel);
        String badge = getDisplayLanguageShortCode(sourceLanguageCode);
        if (!TextUtils.isEmpty(badge)) {
            return flag + " " + label + " (" + badge + ")";
        }
        return flag + " " + label;
    }

    private static boolean isAsciiAlpha(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }

    private static String countryCodeToFlagEmoji(String countryCode) {
        if (countryCode == null || countryCode.length() != 2) {
            return "🌐";
        }
        char c1 = Character.toUpperCase(countryCode.charAt(0));
        char c2 = Character.toUpperCase(countryCode.charAt(1));
        if (c1 < 'A' || c1 > 'Z' || c2 < 'A' || c2 > 'Z') {
            return "🌐";
        }
        int firstCodePoint = 0x1F1E6 + (c1 - 'A');
        int secondCodePoint = 0x1F1E6 + (c2 - 'A');
        return new String(Character.toChars(firstCodePoint))
                + new String(Character.toChars(secondCodePoint));
    }

    private static String resolveRepresentativeCountryForLanguage(String baseLang) {
        if (TextUtils.isEmpty(baseLang)) {
            return null;
        }
        switch (baseLang) {
            case "es":
                return "ES";
            case "en":
                return "US";
            case "pt":
                return "BR";
            case "fr":
                return "FR";
            case "de":
                return "DE";
            case "it":
                return "IT";
            case "ja":
                return "JP";
            case "zh":
                return "CN";
            case "ko":
                return "KR";
            case "ru":
                return "RU";
            case "ar":
                return "SA";
            case "uk":
                return "UA";
            case "tr":
                return "TR";
            case "nl":
                return "NL";
            case "pl":
                return "PL";
            case "hi":
                return "IN";
            case "id":
            case "in":
                return "ID";
            case "vi":
                return "VN";
            case "ca":
                return "AD";
            case "el":
                return "GR";
            case "he":
            case "iw":
                return "IL";
            case "th":
                return "TH";
            case "sv":
                return "SE";
            case "da":
                return "DK";
            case "fi":
                return "FI";
            case "no":
            case "nb":
            case "nn":
                return "NO";
            case "cs":
                return "CZ";
            case "ro":
                return "RO";
            case "hu":
                return "HU";
            case "bg":
                return "BG";
            case "hr":
                return "HR";
            case "sr":
                return "RS";
            case "sk":
                return "SK";
            case "sl":
                return "SI";
            case "et":
                return "EE";
            case "lv":
                return "LV";
            case "lt":
                return "LT";
            case "fa":
                return "IR";
            case "ur":
                return "PK";
            case "bn":
                return "BD";
            case "ms":
                return "MY";
            case "tl":
            case "fil":
                return "PH";
            case "kk":
                return "KZ";
            case "uz":
                return "UZ";
            case "az":
                return "AZ";
            case "ka":
                return "GE";
            case "hy":
                return "AM";
            case "be":
                return "BY";
            default:
                return null;
        }
    }

    public String getErrorMessage(TranslationError error) {
        if (error == null) {
            return getString(R.string.PatataTranslateErrorGeneric);
        }
        switch (error.type) {
            case EMPTY_TEXT:
                return getString(R.string.PatataTranslateErrorEmptyText);
            case NETWORK_ERROR:
                return getString(R.string.PatataTranslateErrorNetwork);
            case TIMEOUT:
                return getString(R.string.PatataTranslateErrorTimeout);
            case RATE_LIMITED:
                return getString(R.string.PatataTranslateErrorRateLimit);
            case SERVER_RESTRICTED:
                return getString(R.string.PatataTranslateErrorTelegramRestricted);
            case PARSE_ERROR:
            case EMPTY_RESPONSE:
                return getString(R.string.PatataTranslateErrorInvalidResponse);
            case CANCELLED:
            case UNKNOWN:
            default:
                return getString(R.string.PatataTranslateErrorGeneric);
        }
    }

    public TranslationProvider.CancellableTask translate(
            TranslationRequest request,
            TranslationProvider.Callback uiCallback
    ) {
        if (request == null || uiCallback == null) {
            return () -> {};
        }

        final String plainText = request.getPlainText();
        if (TextUtils.isEmpty(plainText) || TextUtils.isEmpty(plainText.trim())) {
            AndroidUtilities.runOnUIThread(() ->
                    uiCallback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_TEXT))
            );
            return () -> {};
        }

        final TranslationProvider provider = getProvider(request.providerId);
        final String effectiveProviderId = provider.getId();
        final String effectiveTargetLang = !TextUtils.isEmpty(request.targetLanguage)
                ? request.targetLanguage
                : PatataConfig.getEffectiveTargetLanguage();

        if (!request.bypassCache) {
            TranslationResult cached = cache.get(plainText, effectiveTargetLang, effectiveProviderId);
            if (cached != null) {
                if (isUnknownLanguageCode(cached.detectedSourceLanguage)
                        && !isUnknownLanguageCode(request.sourceLanguage)) {
                    final TranslationResult updatedCached = new TranslationResult(
                            cached.originalText,
                            cached.translatedText,
                            request.sourceLanguage,
                            cached.targetLanguage,
                            cached.providerId,
                            true,
                            cached.timestampMs
                    );
                    cache.put(updatedCached);
                    AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(updatedCached));
                } else {
                    AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(cached));
                }
                return () -> {};
            }
        }

        TranslationRequest normalizedRequest = new TranslationRequest(
                request.originalText,
                request.sourceLanguage,
                effectiveTargetLang,
                effectiveProviderId,
                request.currentAccount,
                request.peer,
                request.messageId,
                request.entities,
                request.bypassCache
        );

        return provider.translate(normalizedRequest, new TranslationProvider.Callback() {
            @Override
            public void onSuccess(TranslationResult result) {
                if (result != null && isUnknownLanguageCode(result.detectedSourceLanguage)) {
                    if (!isUnknownLanguageCode(request.sourceLanguage)) {
                        TranslationResult enriched = new TranslationResult(
                                result.originalText,
                                result.translatedText,
                                request.sourceLanguage,
                                result.targetLanguage,
                                result.providerId,
                                result.fromCache,
                                result.timestampMs
                        );
                        cache.put(enriched);
                        AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(enriched));
                        return;
                    }
                    if (org.telegram.messenger.LanguageDetector.hasSupport()) {
                        final java.util.concurrent.atomic.AtomicBoolean completed = new java.util.concurrent.atomic.AtomicBoolean(false);
                        final Runnable fallbackDeliver = () -> {
                            if (completed.compareAndSet(false, true)) {
                                cache.put(result);
                                AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(result));
                            }
                        };
                        AndroidUtilities.runOnUIThread(fallbackDeliver, 650);
                        org.telegram.messenger.LanguageDetector.detectLanguage(
                                plainText,
                                detected -> {
                                    if (completed.compareAndSet(false, true)) {
                                        AndroidUtilities.cancelRunOnUIThread(fallbackDeliver);
                                        String resolvedSource = !isUnknownLanguageCode(detected)
                                                ? detected
                                                : result.detectedSourceLanguage;
                                        TranslationResult enriched = new TranslationResult(
                                                result.originalText,
                                                result.translatedText,
                                                resolvedSource,
                                                result.targetLanguage,
                                                result.providerId,
                                                result.fromCache,
                                                result.timestampMs
                                        );
                                        cache.put(enriched);
                                        AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(enriched));
                                    }
                                },
                                err -> fallbackDeliver.run()
                        );
                        return;
                    }
                }
                cache.put(result);
                AndroidUtilities.runOnUIThread(() -> uiCallback.onSuccess(result));
            }

            @Override
            public void onError(TranslationError error) {
                if (error != null && error.type == TranslationError.ErrorType.CANCELLED) {
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> uiCallback.onError(error));
            }
        });
    }
}
