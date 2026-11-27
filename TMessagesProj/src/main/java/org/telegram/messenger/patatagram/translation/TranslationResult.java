package org.telegram.messenger.patatagram.translation;

/**
 * Resultado exitoso inmutable de una operación de traducción en PatataGram.
 */
public final class TranslationResult {

    public final String originalText;
    public final String translatedText;
    public final String detectedSourceLanguage;
    public final String targetLanguage;
    public final String providerId;
    public final boolean fromCache;
    public final long timestampMs;

    public TranslationResult(
            String originalText,
            String translatedText,
            String detectedSourceLanguage,
            String targetLanguage,
            String providerId,
            boolean fromCache,
            long timestampMs
    ) {
        this.originalText = originalText != null ? originalText : "";
        this.translatedText = translatedText != null ? translatedText : "";
        this.detectedSourceLanguage = detectedSourceLanguage;
        this.targetLanguage = targetLanguage;
        this.providerId = providerId;
        this.fromCache = fromCache;
        this.timestampMs = timestampMs;
    }

    public TranslationResult asCachedCopy() {
        if (fromCache) {
            return this;
        }
        return new TranslationResult(
                originalText,
                translatedText,
                detectedSourceLanguage,
                targetLanguage,
                providerId,
                true,
                timestampMs
        );
    }
}
