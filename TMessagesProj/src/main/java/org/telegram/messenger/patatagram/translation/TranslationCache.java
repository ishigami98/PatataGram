package org.telegram.messenger.patatagram.translation;

import android.util.LruCache;

import java.util.Locale;

/**
 * Caché acotada en memoria (LRU) para resultados de traducción de PatataGram.
 *
 * Reglas de seguridad y privacidad:
 * - Solo vive en memoria RAM; jamás persiste textos de mensajes en disco.
 * - Nunca almacena traducciones fallidas ni respuestas vacías.
 * - Clave compuesta por: providerId + targetLanguage + originalText.
 */
public final class TranslationCache {

    private static final int MAX_ENTRIES = 120;
    private static final int MAX_TEXT_LENGTH_TO_CACHE = 4096;
    private static final long TTL_MS = 30L * 60L * 1000L; // 30 minutos

    private final LruCache<String, TranslationResult> cache = new LruCache<>(MAX_ENTRIES);

    public synchronized TranslationResult get(String originalText, String targetLanguage, String providerId) {
        if (originalText == null || originalText.isEmpty() || originalText.length() > MAX_TEXT_LENGTH_TO_CACHE) {
            return null;
        }
        String key = buildKey(originalText, targetLanguage, providerId);
        TranslationResult cached = cache.get(key);
        if (cached == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        if (now - cached.timestampMs > TTL_MS) {
            cache.remove(key);
            return null;
        }
        return cached.asCachedCopy();
    }

    public synchronized void put(TranslationResult result) {
        if (result == null
                || result.originalText == null
                || result.originalText.isEmpty()
                || result.originalText.length() > MAX_TEXT_LENGTH_TO_CACHE
                || result.translatedText == null
                || result.translatedText.trim().isEmpty()) {
            return;
        }
        String key = buildKey(result.originalText, result.targetLanguage, result.providerId);
        cache.put(key, result);
    }

    public synchronized void clear() {
        cache.evictAll();
    }

    public synchronized int size() {
        return cache.size();
    }

    private static String buildKey(String originalText, String targetLanguage, String providerId) {
        String normProvider = providerId != null ? providerId.trim().toLowerCase(Locale.ROOT) : "";
        String normTarget = targetLanguage != null ? targetLanguage.trim().toLowerCase(Locale.ROOT) : "";
        return normProvider + "|" + normTarget + "|" + originalText;
    }
}
