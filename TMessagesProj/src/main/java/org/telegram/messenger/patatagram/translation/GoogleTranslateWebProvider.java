package org.telegram.messenger.patatagram.translation;

import android.net.Uri;
import android.os.SystemClock;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONTokener;
import org.telegram.messenger.patatagram.PatataConfig;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Proveedor predeterminado de traducción basado en el endpoint web público de Google Translate (client=gtx).
 *
 * Características:
 * - Solicitud HTTPS directa desde el dispositivo Android sin servidor intermedio ni clave API.
 * - Sin dependencias externas (usa HttpURLConnection y org.json.JSONArray del SDK de Android).
 * - División en bloques seguros para textos largos, con pausas breves entre bloques.
 * - Timeouts explícitos de conexión y lectura, y soporte de cancelación inmediata.
 * - Privacidad estricta: nunca registra el contenido del mensaje en logs.
 */
public final class GoogleTranslateWebProvider implements TranslationProvider {

    private static final String ENDPOINT_BASE =
            "https://translate.googleapis.com/translate_a/single?client=gtx"
            + "&dt=t&ie=UTF-8&oe=UTF-8&otf=1&ssel=0&tsel=0&kc=7";

    private static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 12_000;
    private static final int MAX_CHUNK_CHARS = 1_800;

    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "PatataGoogleTranslateThread");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public String getId() {
        return PatataConfig.PROVIDER_GOOGLE_WEB;
    }

    @Override
    public boolean isExternalService() {
        return true;
    }

    @Override
    public CancellableTask translate(TranslationRequest request, Callback callback) {
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AtomicReference<HttpURLConnection> activeConnection = new AtomicReference<>(null);

        final CancellableTask task = () -> {
            if (cancelled.compareAndSet(false, true)) {
                HttpURLConnection conn = activeConnection.getAndSet(null);
                if (conn != null) {
                    executor.execute(() -> {
                        try {
                            conn.disconnect();
                        } catch (Throwable ignore) {
                        }
                    });
                }
            }
        };

        executor.execute(() -> {
            if (cancelled.get()) {
                return;
            }
            String plainText = request.getPlainText();
            if (TextUtils.isEmpty(plainText) || TextUtils.isEmpty(plainText.trim())) {
                callback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_TEXT));
                return;
            }

            String sourceLang = normalizeLanguageForGoogle(request.sourceLanguage, true);
            String targetLang = normalizeLanguageForGoogle(request.targetLanguage, false);
            List<String> chunks = splitIntoChunks(plainText, MAX_CHUNK_CHARS);

            StringBuilder combinedTranslation = new StringBuilder();
            String detectedLang = null;

            for (int i = 0; i < chunks.size(); i++) {
                if (cancelled.get()) {
                    callback.onError(TranslationError.of(TranslationError.ErrorType.CANCELLED));
                    return;
                }
                if (i > 0) {
                    SystemClock.sleep(180);
                    if (cancelled.get()) {
                        callback.onError(TranslationError.of(TranslationError.ErrorType.CANCELLED));
                        return;
                    }
                }

                ChunkOutcome outcome = translateSingleChunk(
                        chunks.get(i),
                        sourceLang,
                        targetLang,
                        cancelled,
                        activeConnection
                );
                if (cancelled.get()) {
                    callback.onError(TranslationError.of(TranslationError.ErrorType.CANCELLED));
                    return;
                }
                if (outcome.error != null) {
                    callback.onError(outcome.error);
                    return;
                }
                if (detectedLang == null && !TextUtils.isEmpty(outcome.detectedLanguage)) {
                    detectedLang = outcome.detectedLanguage;
                }
                if (i > 0 && combinedTranslation.length() > 0
                        && combinedTranslation.charAt(combinedTranslation.length() - 1) != '\n'
                        && !outcome.translatedText.startsWith("\n")) {
                    combinedTranslation.append('\n');
                }
                combinedTranslation.append(outcome.translatedText);
            }

            String finalTranslated = combinedTranslation.toString().trim();
            if (finalTranslated.isEmpty()) {
                callback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
                return;
            }

            TranslationResult result = new TranslationResult(
                    plainText,
                    finalTranslated,
                    detectedLang != null ? detectedLang : sourceLang,
                    request.targetLanguage,
                    getId(),
                    false,
                    System.currentTimeMillis()
            );
            callback.onSuccess(result);
        });

        return task;
    }

    private ChunkOutcome translateSingleChunk(
            String chunkText,
            String sourceLang,
            String targetLang,
            AtomicBoolean cancelled,
            AtomicReference<HttpURLConnection> activeConnection
    ) {
        HttpURLConnection connection = null;
        try {
            String urlStr = ENDPOINT_BASE
                    + "&sl=" + Uri.encode(sourceLang)
                    + "&tl=" + Uri.encode(targetLang)
                    + "&q=" + Uri.encode(chunkText);

            URL url = new URL(urlStr);
            connection = (HttpURLConnection) url.openConnection();
            activeConnection.set(connection);

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setUseCaches(false);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01");
            connection.setRequestProperty("Accept-Charset", "UTF-8");

            if (cancelled.get()) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.CANCELLED));
            }

            int status = connection.getResponseCode();
            if (status == 429) {
                return ChunkOutcome.failure(TranslationError.ofHttp(TranslationError.ErrorType.RATE_LIMITED, status));
            }
            if (status < 200 || status >= 300) {
                return ChunkOutcome.failure(TranslationError.ofHttp(TranslationError.ErrorType.NETWORK_ERROR, status));
            }

            InputStream inputStream = connection.getInputStream();
            if (inputStream == null) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
            }

            StringBuilder rawResponse = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                char[] buffer = new char[2048];
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    if (cancelled.get()) {
                        return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.CANCELLED));
                    }
                    rawResponse.append(buffer, 0, read);
                }
            }

            return parseGoogleResponse(rawResponse.toString());
        } catch (SocketTimeoutException timeoutEx) {
            if (cancelled.get()) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.CANCELLED));
            }
            return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.TIMEOUT));
        } catch (Throwable t) {
            if (cancelled.get()) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.CANCELLED));
            }
            return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.NETWORK_ERROR));
        } finally {
            activeConnection.compareAndSet(connection, null);
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private static ChunkOutcome parseGoogleResponse(String jsonText) {
        if (TextUtils.isEmpty(jsonText)) {
            return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
        }
        try {
            Object rootObj = new JSONTokener(jsonText).nextValue();
            if (!(rootObj instanceof JSONArray)) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.PARSE_ERROR));
            }
            JSONArray rootArray = (JSONArray) rootObj;
            if (rootArray.length() == 0) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
            }

            JSONArray sentences = rootArray.optJSONArray(0);
            if (sentences == null || sentences.length() == 0) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
            }

            StringBuilder translated = new StringBuilder();
            for (int i = 0; i < sentences.length(); i++) {
                JSONArray sentenceEntry = sentences.optJSONArray(i);
                if (sentenceEntry != null && sentenceEntry.length() > 0 && !sentenceEntry.isNull(0)) {
                    String segment = sentenceEntry.optString(0, null);
                    if (segment != null) {
                        translated.append(segment);
                    }
                }
            }

            if (translated.length() == 0) {
                return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
            }

            String detectedSourceLang = null;
            if (rootArray.length() > 2 && !rootArray.isNull(2)) {
                String langCandidate = rootArray.optString(2, null);
                if (!TextUtils.isEmpty(langCandidate)) {
                    detectedSourceLang = langCandidate;
                }
            }

            return ChunkOutcome.success(translated.toString(), detectedSourceLang);
        } catch (Throwable parseEx) {
            return ChunkOutcome.failure(TranslationError.of(TranslationError.ErrorType.PARSE_ERROR));
        }
    }

    private static List<String> splitIntoChunks(String text, int maxChunkSize) {
        List<String> result = new ArrayList<>();
        if (text.length() <= maxChunkSize) {
            result.add(text);
            return result;
        }
        int start = 0;
        int length = text.length();
        while (start < length) {
            int end = Math.min(start + maxChunkSize, length);
            if (end < length) {
                int splitAt = text.lastIndexOf('\n', end);
                if (splitAt <= start) {
                    splitAt = text.lastIndexOf(". ", end);
                    if (splitAt > start) {
                        splitAt += 1;
                    }
                }
                if (splitAt <= start) {
                    splitAt = text.lastIndexOf(' ', end);
                }
                if (splitAt > start) {
                    end = splitAt + 1;
                }
            }
            String piece = text.substring(start, end);
            if (!piece.isEmpty()) {
                result.add(piece);
            }
            start = end;
        }
        return result;
    }

    private static String normalizeLanguageForGoogle(String code, boolean allowAuto) {
        if (TextUtils.isEmpty(code) || "und".equalsIgnoreCase(code) || "auto".equalsIgnoreCase(code)) {
            return allowAuto ? "auto" : PatataConfig.getSystemOrAppLanguageCode();
        }
        String trimmed = code.trim();
        if ("zh-cn".equalsIgnoreCase(trimmed) || "zh_cn".equalsIgnoreCase(trimmed) || "zh-hans".equalsIgnoreCase(trimmed)) {
            return "zh-CN";
        }
        if ("zh-tw".equalsIgnoreCase(trimmed) || "zh_tw".equalsIgnoreCase(trimmed) || "zh-hant".equalsIgnoreCase(trimmed)) {
            return "zh-TW";
        }
        return PatataConfig.normalizeLanguageCode(trimmed);
    }

    private static final class ChunkOutcome {
        final String translatedText;
        final String detectedLanguage;
        final TranslationError error;

        private ChunkOutcome(String translatedText, String detectedLanguage, TranslationError error) {
            this.translatedText = translatedText;
            this.detectedLanguage = detectedLanguage;
            this.error = error;
        }

        static ChunkOutcome success(String translatedText, String detectedLanguage) {
            return new ChunkOutcome(translatedText, detectedLanguage, null);
        }

        static ChunkOutcome failure(TranslationError error) {
            return new ChunkOutcome(null, null, error);
        }
    }
}
