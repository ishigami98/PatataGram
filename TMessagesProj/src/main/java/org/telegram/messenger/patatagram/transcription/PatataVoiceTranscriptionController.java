package org.telegram.messenger.patatagram.transcription;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognitionService;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.util.LruCache;

import androidx.annotation.Keep;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.patatagram.PatataBackgroundManager;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.translation.TranslationError;
import org.telegram.messenger.patatagram.translation.TranslationProvider;
import org.telegram.messenger.patatagram.translation.TranslationRequest;
import org.telegram.messenger.patatagram.translation.TranslationResult;
import org.telegram.messenger.patatagram.translation.PatataTranslationManager;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.ForegroundDetector;
import org.telegram.ui.Components.TranscribeButton;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Controlador de transcripción de mensajes de voz y videomensajes de PatataGram (estilo WhatsApp).
 *
 * Características:
 * - Reutiliza el área desplegable nativa debajo del reproductor en ChatMessageCell y TranscribeButton.
 * - Acumulador progresivo de segmentos (TranscriptionAccumulator) con detección de reinicios de ventana
 *   en onPartialResults, deduplicación de solapamientos y encadenamiento automático de sesiones para
 *   audios largos de varios minutos.
 * - Diferenciación visual entre segmentos confirmados y el fragmento en curso durante el reconocimiento.
 * - Caché LRU en memoria + persistencia duradera en SharedPreferences por cuenta/mensaje/documento y en SQLite
 *   (MessagesStorage.updateMessageVoiceTranscription) para sobrevivir cierres de chat y reinicios de la app.
 * - Soporte de mostrar/ocultar transcripción y copia del texto completo sin reprocesar audios ya transcritos.
 */
public final class PatataVoiceTranscriptionController {

    private static final String ERROR_PREFIX = "⚠ ";
    private static final String PREFS_NAME = "patata_voice_transcriptions";
    private static final String LEGACY_PREFS_NAME = "yulex_voice_transcriptions";
    private static final String KEY_MIGRATED_FROM_LEGACY = "_patata_migrated_v1";
    private static final String KEY_TEXT_PREFIX = "text_";
    private static final String KEY_OPEN_PREFIX = "open_";
    private static final String EXTRA_UNSTABLE_TEXT = "android.speech.extra.UNSTABLE_TEXT";
    private static final int MAX_CACHE_ENTRIES = 500;
    private static final int TARGET_SAMPLE_RATE = 16000;
    private static final int BYTES_PER_SECOND_16K_MONO = TARGET_SAMPLE_RATE * 2; // 32000 bytes/s (32 bytes/ms)

    private static final PatataVoiceTranscriptionController INSTANCE = new PatataVoiceTranscriptionController();

    private final LruCache<String, String> transcriptionCache = new LruCache<>(MAX_CACHE_ENTRIES);
    private final Set<Integer> activeRequests = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ConcurrentHashMap<Integer, TranscriptionAccumulator> activeAccumulators = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, MessageObject> pendingTelegramById = new ConcurrentHashMap<>();
    private final Set<String> hydratedMessageKeys = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private volatile SharedPreferences transcriptionPrefs;

    private final ExecutorService audioDecodeExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PatataVoiceTranscribeWorker");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        t.setDaemon(true);
        return t;
    });

    private PatataVoiceTranscriptionController() {
    }

    public static PatataVoiceTranscriptionController getInstance() {
        return INSTANCE;
    }

    private SharedPreferences getPrefs() {
        SharedPreferences prefs = transcriptionPrefs;
        if (prefs == null && ApplicationLoader.applicationContext != null) {
            synchronized (this) {
                prefs = transcriptionPrefs;
                if (prefs == null) {
                    prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                    migrateFromLegacyTranscriptionPrefsIfNeeded(ApplicationLoader.applicationContext, prefs);
                    transcriptionPrefs = prefs;
                }
            }
        }
        return prefs;
    }

    @SuppressWarnings("unchecked")
    private static void migrateFromLegacyTranscriptionPrefsIfNeeded(Context context, SharedPreferences targetPrefs) {
        if (context == null || targetPrefs == null) {
            return;
        }
        try {
            if (targetPrefs.getBoolean(KEY_MIGRATED_FROM_LEGACY, false)) {
                return;
            }
            SharedPreferences legacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE);
            Map<String, ?> legacyEntries = legacyPrefs != null ? legacyPrefs.getAll() : null;
            SharedPreferences.Editor editor = targetPrefs.edit();
            if (legacyEntries != null && !legacyEntries.isEmpty()) {
                for (Map.Entry<String, ?> entry : legacyEntries.entrySet()) {
                    String key = entry.getKey();
                    Object val = entry.getValue();
                    if (key == null || val == null || targetPrefs.contains(key)) {
                        continue;
                    }
                    if (val instanceof Boolean) {
                        editor.putBoolean(key, (Boolean) val);
                    } else if (val instanceof Integer) {
                        editor.putInt(key, (Integer) val);
                    } else if (val instanceof Long) {
                        editor.putLong(key, (Long) val);
                    } else if (val instanceof Float) {
                        editor.putFloat(key, (Float) val);
                    } else if (val instanceof String) {
                        editor.putString(key, (String) val);
                    } else if (val instanceof Set) {
                        editor.putStringSet(key, (Set<String>) val);
                    }
                }
            }
            editor.putBoolean(KEY_MIGRATED_FROM_LEGACY, true);
            editor.commit();
        } catch (Throwable ignore) {
        }
    }

    public int getCacheSize() {
        int memSize;
        synchronized (transcriptionCache) {
            memSize = transcriptionCache.size();
        }
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            int persistedCount = 0;
            for (String k : prefs.getAll().keySet()) {
                if (k != null && k.startsWith(KEY_TEXT_PREFIX)) {
                    persistedCount++;
                }
            }
            return Math.max(memSize, persistedCount);
        }
        return memSize;
    }

    public void clearCache() {
        synchronized (transcriptionCache) {
            transcriptionCache.evictAll();
        }
        hydratedMessageKeys.clear();
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
    }

    public String getProviderDisplayName(String providerId) {
        if (PatataConfig.VOICE_PROVIDER_TELEGRAM.equals(providerId)) {
            return LocaleController.getString(R.string.PatataVoiceProviderTelegram);
        } else if (PatataConfig.VOICE_PROVIDER_ANDROID_LOCAL.equals(providerId)) {
            return LocaleController.getString(R.string.PatataVoiceProviderAndroidLocal);
        }
        return LocaleController.getString(R.string.PatataVoiceProviderAuto);
    }

    public boolean isTranscribing(MessageObject messageObject) {
        if (messageObject == null) {
            return false;
        }
        int hash = getMessageHash(messageObject);
        if (activeRequests.contains(hash)) {
            return true;
        }
        if (messageObject.messageOwner != null && messageObject.messageOwner.voiceTranscriptionId != 0) {
            return pendingTelegramById.containsKey(messageObject.messageOwner.voiceTranscriptionId);
        }
        return false;
    }

    /**
     * Restaura automáticamente desde el almacenamiento persistente la transcripción y su estado (abierto/oculto)
     * cuando ChatActivity recarga los mensajes o al reiniciar la aplicación.
     */
    public void restorePersistedTranscriptionIfNeeded(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        if (!messageObject.isVoice() && !messageObject.isRoundVideo()) {
            return;
        }

        int reqHash = getMessageHash(messageObject);
        if (activeRequests.contains(reqHash)) {
            messageObject.messageOwner.voiceTranscriptionOpen = true;
            messageObject.messageOwner.voiceTranscriptionFinal = false;
            TranscribeButton.openVideoTranscription(messageObject);
            TranscriptionAccumulator acc = activeAccumulators.get(reqHash);
            if (acc != null) {
                String currentLive = acc.getFullText();
                if (!TextUtils.isEmpty(currentLive)) {
                    messageObject.messageOwner.voiceTranscription = currentLive;
                }
            }
            if (TextUtils.isEmpty(messageObject.messageOwner.voiceTranscription)) {
                messageObject.messageOwner.voiceTranscription = LocaleController.getString(R.string.PatataVoiceTranscribingStatus);
            }
            return;
        }

        String existing = messageObject.messageOwner.voiceTranscription;
        if (!TextUtils.isEmpty(existing) && isCleanFinalTranscription(existing, messageObject.messageOwner.voiceTranscriptionFinal)) {
            if (messageObject.messageOwner.voiceTranscriptionOpen) {
                TranscribeButton.openVideoTranscription(messageObject);
            }
            return;
        }

        String msgKey = buildMsgStorageKey(messageObject);
        if (hydratedMessageKeys.contains(msgKey) && !TextUtils.isEmpty(existing)) {
            return;
        }

        String savedText = getSavedTranscriptionText(messageObject);
        if (!TextUtils.isEmpty(savedText)) {
            hydratedMessageKeys.add(msgKey);
            boolean isOpen = getSavedOpenState(messageObject, true);
            messageObject.messageOwner.voiceTranscription = savedText;
            messageObject.messageOwner.voiceTranscriptionFinal = true;
            messageObject.messageOwner.voiceTranscriptionOpen = isOpen;
            if (isOpen) {
                TranscribeButton.openVideoTranscription(messageObject);
            }
        }
    }

    /**
     * Construye el texto enriquecido (CharSequence) para mostrar debajo del mensaje de voz.
     * Mientras el reconocimiento está activo, diferencia visualmente los segmentos ya confirmados
     * (texto principal normal) del fragmento parcial en progreso (cursiva con opacidad suave).
     */
    public CharSequence formatTranscriptionForDisplay(MessageObject messageObject, CharSequence fallbackText) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return fallbackText;
        }
        int reqHash = getMessageHash(messageObject);
        if (activeRequests.contains(reqHash)) {
            TranscriptionAccumulator acc = activeAccumulators.get(reqHash);
            if (acc != null) {
                String confirmed = acc.getConfirmedText();
                String inProgress = acc.getInProgressText();
                if (!confirmed.isEmpty() || !inProgress.isEmpty()) {
                    SpannableStringBuilder ssb = new SpannableStringBuilder();
                    if (!confirmed.isEmpty()) {
                        ssb.append(confirmed);
                    }
                    if (!inProgress.isEmpty()) {
                        if (ssb.length() > 0) {
                            ssb.append(' ');
                        }
                        int start = ssb.length();
                        ssb.append(inProgress);
                        int end = ssb.length();
                        ssb.setSpan(new InProgressSegmentSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    return ssb;
                }
            }
        }
        return fallbackText;
    }

    private static final class InProgressSegmentSpan extends CharacterStyle {
        @Override
        public void updateDrawState(TextPaint tp) {
            if (tp != null) {
                tp.setTypeface(Typeface.create(tp.getTypeface(), Typeface.ITALIC));
                int alpha = Math.max(110, (int) (tp.getAlpha() * 0.72f));
                tp.setAlpha(alpha);
            }
        }
    }

    public boolean hasCachedTranscription(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        restorePersistedTranscriptionIfNeeded(messageObject);
        String saved = getSavedTranscriptionText(messageObject);
        if (!TextUtils.isEmpty(saved)) {
            return true;
        }
        String existing = messageObject.messageOwner.voiceTranscription;
        return isCleanFinalTranscription(existing, messageObject.messageOwner.voiceTranscriptionFinal);
    }

    public String getCopyableTranscriptionText(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return null;
        }
        restorePersistedTranscriptionIfNeeded(messageObject);
        String existing = messageObject.messageOwner.voiceTranscription;
        if (isCleanFinalTranscription(existing, messageObject.messageOwner.voiceTranscriptionFinal)) {
            return existing.trim();
        }
        String saved = getSavedTranscriptionText(messageObject);
        if (!TextUtils.isEmpty(saved)) {
            return saved.trim();
        }
        int reqHash = getMessageHash(messageObject);
        TranscriptionAccumulator acc = activeAccumulators.get(reqHash);
        if (acc != null && acc.hasText()) {
            return acc.getFullText();
        }
        return null;
    }

    private boolean isCleanFinalTranscription(String text, boolean isFinalFlag) {
        if (TextUtils.isEmpty(text) || !isFinalFlag) {
            return false;
        }
        return !text.startsWith(ERROR_PREFIX)
                && !TextUtils.equals(text, LocaleController.getString(R.string.PatataVoiceTranscribingStatus))
                && !TextUtils.equals(text, LocaleController.getString(R.string.PatataVoiceTranscriptionErrorDownload));
    }

    private String getSavedTranscriptionText(MessageObject messageObject) {
        if (messageObject == null) {
            return null;
        }
        String msgKey = buildMsgStorageKey(messageObject);
        String docKey = buildDocStorageKey(messageObject);
        synchronized (transcriptionCache) {
            String cached = transcriptionCache.get(msgKey);
            if (!TextUtils.isEmpty(cached)) {
                return cached;
            }
            if (!TextUtils.isEmpty(docKey)) {
                cached = transcriptionCache.get(docKey);
                if (!TextUtils.isEmpty(cached)) {
                    transcriptionCache.put(msgKey, cached);
                    return cached;
                }
            }
        }
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            String persisted = prefs.getString(KEY_TEXT_PREFIX + msgKey, null);
            if (TextUtils.isEmpty(persisted) && !TextUtils.isEmpty(docKey)) {
                persisted = prefs.getString(KEY_TEXT_PREFIX + docKey, null);
            }
            if (!TextUtils.isEmpty(persisted)) {
                synchronized (transcriptionCache) {
                    transcriptionCache.put(msgKey, persisted);
                    if (!TextUtils.isEmpty(docKey)) {
                        transcriptionCache.put(docKey, persisted);
                    }
                }
                return persisted;
            }
        }
        return null;
    }

    private boolean getSavedOpenState(MessageObject messageObject, boolean defaultOpen) {
        if (messageObject == null) {
            return defaultOpen;
        }
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            String msgKey = buildMsgStorageKey(messageObject);
            if (prefs.contains(KEY_OPEN_PREFIX + msgKey)) {
                return prefs.getBoolean(KEY_OPEN_PREFIX + msgKey, defaultOpen);
            }
        }
        return defaultOpen;
    }

    private void persistTranscriptionState(MessageObject messageObject, String cleanText, boolean isOpen) {
        if (messageObject == null) {
            return;
        }
        String msgKey = buildMsgStorageKey(messageObject);
        String docKey = buildDocStorageKey(messageObject);
        if (!TextUtils.isEmpty(cleanText)) {
            synchronized (transcriptionCache) {
                transcriptionCache.put(msgKey, cleanText);
                if (!TextUtils.isEmpty(docKey)) {
                    transcriptionCache.put(docKey, cleanText);
                }
            }
        }
        hydratedMessageKeys.add(msgKey);
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            SharedPreferences.Editor editor = prefs.edit();
            if (!TextUtils.isEmpty(cleanText)) {
                editor.putString(KEY_TEXT_PREFIX + msgKey, cleanText);
                if (!TextUtils.isEmpty(docKey)) {
                    editor.putString(KEY_TEXT_PREFIX + docKey, cleanText);
                }
            }
            editor.putBoolean(KEY_OPEN_PREFIX + msgKey, isOpen);
            editor.apply();
        }
    }

    public void toggleTranscription(MessageObject messageObject, ChatMessageCell.ChatMessageCellDelegate delegate) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        restorePersistedTranscriptionIfNeeded(messageObject);
        boolean currentlyOpen = messageObject.isVoiceTranscriptionOpen();
        onTranscribePressed(messageObject, !currentlyOpen, delegate);
    }

    public void onTranscribePressed(MessageObject messageObject, boolean toOpen, ChatMessageCell.ChatMessageCellDelegate delegate) {
        if (messageObject == null || messageObject.messageOwner == null || !messageObject.isSent()) {
            return;
        }
        final int account = messageObject.currentAccount;
        final long dialogId = messageObject.getDialogId();
        final int messageId = messageObject.getId();
        final int reqHash = getMessageHash(messageObject);

        if (!toOpen) {
            // Si se cancela/oculta manualmente mientras se estaba reconociendo, conservar el texto obtenido hasta ese momento
            activeRequests.remove(reqHash);
            TranscriptionAccumulator acc = activeAccumulators.remove(reqHash);
            String partialCaptured = null;
            if (acc != null) {
                acc.commitPendingWindow();
                if (acc.hasText()) {
                    partialCaptured = acc.getFullText();
                }
            }
            if (!TextUtils.isEmpty(partialCaptured)) {
                messageObject.messageOwner.voiceTranscription = partialCaptured;
                messageObject.messageOwner.voiceTranscriptionFinal = true;
                persistTranscriptionState(messageObject, partialCaptured, false);
                MessagesStorage.getInstance(account).updateMessageVoiceTranscription(dialogId, messageId, partialCaptured, messageObject.messageOwner);
            } else {
                String existing = getSavedTranscriptionText(messageObject);
                if (!TextUtils.isEmpty(existing)) {
                    messageObject.messageOwner.voiceTranscription = existing;
                    messageObject.messageOwner.voiceTranscriptionFinal = true;
                    persistTranscriptionState(messageObject, existing, false);
                } else {
                    persistTranscriptionState(messageObject, null, false);
                }
            }
            messageObject.messageOwner.voiceTranscriptionOpen = false;
            MessagesStorage.getInstance(account).updateMessageVoiceTranscriptionOpen(dialogId, messageId, messageObject.messageOwner);
            final String finalTextOnClose = messageObject.messageOwner.voiceTranscription;
            AndroidUtilities.runOnUIThread(() -> {
                NotificationCenter.getInstance(account).postNotificationName(
                        NotificationCenter.voiceTranscriptionUpdate,
                        messageObject,
                        null,
                        finalTextOnClose,
                        Boolean.FALSE,
                        Boolean.TRUE
                );
            });
            return;
        }

        // 1. Verificar caché en memoria o transcripción persistida
        String cachedText = getSavedTranscriptionText(messageObject);
        if (TextUtils.isEmpty(cachedText) && isCleanFinalTranscription(messageObject.messageOwner.voiceTranscription, messageObject.messageOwner.voiceTranscriptionFinal)) {
            cachedText = messageObject.messageOwner.voiceTranscription;
        }

        if (!TextUtils.isEmpty(cachedText)) {
            final String finalCached = cachedText;
            TranscribeButton.openVideoTranscription(messageObject);
            messageObject.messageOwner.voiceTranscription = finalCached;
            messageObject.messageOwner.voiceTranscriptionOpen = true;
            messageObject.messageOwner.voiceTranscriptionFinal = true;
            persistTranscriptionState(messageObject, finalCached, true);
            MessagesStorage.getInstance(account).updateMessageVoiceTranscription(dialogId, messageId, finalCached, messageObject.messageOwner);
            AndroidUtilities.runOnUIThread(() -> {
                NotificationCenter.getInstance(account).postNotificationName(
                        NotificationCenter.voiceTranscriptionUpdate,
                        messageObject,
                        null,
                        finalCached,
                        Boolean.TRUE,
                        Boolean.TRUE
                );
            });
            maybeAppendTargetTranslation(messageObject, finalCached);
            return;
        }

        if (activeRequests.contains(reqHash)) {
            return;
        }
        activeRequests.add(reqHash);
        activeAccumulators.put(reqHash, new TranscriptionAccumulator());

        // 2. Mostrar estado de procesamiento inmediatamente debajo del reproductor sin bloquear la UI
        String loadingText = LocaleController.getString(R.string.PatataVoiceTranscribingStatus);
        TranscribeButton.openVideoTranscription(messageObject);
        messageObject.messageOwner.voiceTranscription = loadingText;
        messageObject.messageOwner.voiceTranscriptionOpen = true;
        messageObject.messageOwner.voiceTranscriptionFinal = false;
        AndroidUtilities.runOnUIThread(() -> {
            NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.voiceTranscriptionUpdate,
                    messageObject,
                    null,
                    loadingText,
                    Boolean.TRUE,
                    Boolean.FALSE
            );
        });

        String provider = PatataConfig.getVoiceTranscriptionProvider();
        if (PatataConfig.VOICE_PROVIDER_ANDROID_LOCAL.equals(provider)) {
            transcribeWithAndroidLocalEngine(messageObject);
        } else {
            transcribeWithTelegramNative(messageObject, true);
        }
    }

    @Keep
    private static native byte[] nativeDecodeAudioToPcm16k(String path);

    private void transcribeWithTelegramNative(final MessageObject messageObject, final boolean allowLocalFallback) {
        final int account = messageObject.currentAccount;
        final long start = SystemClock.elapsedRealtime();
        final long minDuration = 300;
        final TLRPC.InputPeer peer = MessagesController.getInstance(account).getInputPeer(messageObject.messageOwner.peer_id);
        final int messageId = messageObject.messageOwner.id;

        TLRPC.TL_messages_transcribeAudio req = new TLRPC.TL_messages_transcribeAudio();
        req.peer = peer;
        req.msg_id = messageId;

        int flags = 0;
        if (!UserConfig.getInstance(account).isPremium()) {
            flags |= ConnectionsManager.RequestFlagDoNotWaitFloodWait;
        }

        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> {
            if (res instanceof TLRPC.TL_messages_transcribedAudio) {
                TLRPC.TL_messages_transcribedAudio r = (TLRPC.TL_messages_transcribedAudio) res;
                String text = r.text;
                long id = r.transcription_id;
                boolean isFinal = !r.pending;

                if ((r.flags & 2) != 0) {
                    MessagesController.getInstance(account).updateTranscribeAudioTrialCurrentNumber(r.trial_remains_num);
                    MessagesController.getInstance(account).updateTranscribeAudioTrialCooldownUntil(r.trial_remains_until_date);
                }

                if (!isFinal && id != 0) {
                    pendingTelegramById.put(id, messageObject);
                    messageObject.messageOwner.voiceTranscriptionId = id;
                    if (!TextUtils.isEmpty(text)) {
                        updateStreamingProgress(messageObject, text);
                    }
                    return;
                }

                if (!TextUtils.isEmpty(text)) {
                    long elapsed = SystemClock.elapsedRealtime() - start;
                    AndroidUtilities.runOnUIThread(
                            () -> applySuccessfulTranscription(messageObject, text),
                            Math.max(0, minDuration - elapsed)
                    );
                    return;
                }
            }

            if (allowLocalFallback || (err != null && err.text != null && err.text.contains("PREMIUM"))) {
                transcribeWithAndroidLocalEngine(messageObject);
            } else {
                String errorMsg = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorTelegramOnly);
                AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, errorMsg));
            }
        }, flags);
    }

    /**
     * Recibe actualizaciones asíncronas TL_updateTranscribedAudio enviadas por MTProto.
     */
    public boolean onTelegramTranscriptionUpdate(MessageObject messageObject, long transcriptionId, String text, boolean isFinal) {
        MessageObject target = messageObject;
        if (target == null && transcriptionId != 0) {
            target = pendingTelegramById.get(transcriptionId);
        }
        if (target == null || target.messageOwner == null) {
            return false;
        }
        final MessageObject finalTarget = target;
        final String finalText = text;
        if (isFinal) {
            pendingTelegramById.remove(transcriptionId);
            if (!TextUtils.isEmpty(finalText) && !finalText.trim().isEmpty()) {
                AndroidUtilities.runOnUIThread(() -> applySuccessfulTranscription(finalTarget, finalText));
            } else {
                transcribeWithAndroidLocalEngine(finalTarget);
            }
        } else if (!TextUtils.isEmpty(finalText)) {
            updateStreamingProgress(finalTarget, finalText);
        }
        return true;
    }

    private void transcribeWithAndroidLocalEngine(final MessageObject messageObject) {
        if (PatataBackgroundManager.getInstance().isCurrentlyRestrictedInBackground()) {
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorGeneric);
            AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
            return;
        }

        final Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorGeneric);
            AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
            return;
        }

        if (Build.VERSION.SDK_INT < 33) {
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorUnsupportedAndroid);
            AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
            return;
        }

        if (Build.VERSION.SDK_INT >= 23 && context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            AndroidUtilities.runOnUIThread(() -> {
                Activity fgActivity = null;
                if (ForegroundDetector.getInstance() != null) {
                    fgActivity = ForegroundDetector.getInstance().getForegroundActivity();
                }
                if (fgActivity == null) {
                    fgActivity = LaunchActivity.instance;
                }
                if (fgActivity != null && Build.VERSION.SDK_INT >= 23) {
                    try {
                        fgActivity.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2049);
                    } catch (Throwable ignore) {
                    }
                }
                String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorPermission);
                applyErrorOrPreservePartial(messageObject, err);
            });
            return;
        }

        audioDecodeExecutor.execute(() -> {
            final int reqHash = getMessageHash(messageObject);
            if (!activeRequests.contains(reqHash)) {
                return;
            }

            File audioFile = resolveOrDownloadAudioFile(messageObject);
            if (audioFile == null || !audioFile.exists() || audioFile.length() == 0) {
                String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorDownloadFailed);
                AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
                return;
            }

            byte[] decodedPcm = decodeAudioFileToPcm16kBytes(audioFile, reqHash);
            if (!activeRequests.contains(reqHash)) {
                return;
            }
            if (decodedPcm == null || decodedPcm.length < 640) {
                String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorDecodeFailed);
                AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
                return;
            }

            TranscriptionAccumulator accumulator = activeAccumulators.get(reqHash);
            if (accumulator == null) {
                accumulator = new TranscriptionAccumulator();
                activeAccumulators.put(reqHash, accumulator);
            }

            runSynchronizedSpeechRecognizerSession(
                    context,
                    messageObject,
                    decodedPcm,
                    0,
                    accumulator,
                    reqHash,
                    true
            );
        });
    }

    /**
     * Ejecuta una sesión de reconocimiento sincronizada enviando muestras PCM desde startOffset.
     * Si el audio es largo y SpeechRecognizer finaliza el segmento antes de consumir todo decodedPcm,
     * encadena automáticamente la siguiente sesión conservando el texto acumulado en TranscriptionAccumulator.
     */
    private void runSynchronizedSpeechRecognizerSession(
            final Context context,
            final MessageObject messageObject,
            final byte[] decodedPcm,
            final int startOffset,
            final TranscriptionAccumulator accumulator,
            final int reqHash,
            final boolean allowFallbackToDefaultService
    ) {
        if (!activeRequests.contains(reqHash)) {
            return;
        }
        try {
            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
            final ParcelFileDescriptor readSide = pipe[0];
            final ParcelFileDescriptor writeSide = pipe[1];

            final int pipeCapacityBytes = configureAndMeasurePipeCapacity(writeSide.getFileDescriptor());
            final CountDownLatch readyForSpeechLatch = new CountDownLatch(1);
            final AtomicBoolean sessionFinished = new AtomicBoolean(false);
            final AtomicBoolean pipeReadConfirmed = new AtomicBoolean(startOffset > 0);
            final AtomicBoolean pipeBrokenByEngine = new AtomicBoolean(false);
            final AtomicLong totalBytesWritten = new AtomicLong(0);
            final AtomicLong lastWriteProgressMs = new AtomicLong(SystemClock.elapsedRealtime());
            final AtomicInteger currentPcmOffset = new AtomicInteger(startOffset);

            AndroidUtilities.runOnUIThread(() -> startSpeechRecognizerWithPipe(
                    context,
                    messageObject,
                    decodedPcm,
                    startOffset,
                    currentPcmOffset,
                    accumulator,
                    readSide,
                    writeSide,
                    reqHash,
                    pipeCapacityBytes,
                    readyForSpeechLatch,
                    sessionFinished,
                    pipeReadConfirmed,
                    pipeBrokenByEngine,
                    totalBytesWritten,
                    lastWriteProgressMs,
                    allowFallbackToDefaultService
            ));

            try (OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(writeSide)) {
                final int frameBytes = 640; // 20 ms de PCM 16-bit 16 kHz mono (320 muestras * 2 bytes)
                int offset = startOffset & ~1;

                // Pre-cargar únicamente los primeros 160 ms (5120 bytes) para que el motor detecte flujo válido al abrir el FD
                int primerBytes = Math.min(decodedPcm.length - offset, frameBytes * 8);
                if (primerBytes > 0) {
                    out.write(decodedPcm, offset, primerBytes);
                    out.flush();
                    offset += primerBytes;
                    currentPcmOffset.set(offset);
                    totalBytesWritten.addAndGet(primerBytes);
                    lastWriteProgressMs.set(SystemClock.elapsedRealtime());
                }

                // Esperar a onReadyForSpeech antes de enviar el resto del audio sincronizado en tiempo real
                try {
                    readyForSpeechLatch.await(1500L, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                final long streamClockStartMs = SystemClock.elapsedRealtime();
                long streamedAfterPrimerBytes = 0L;

                while (offset < decodedPcm.length && !sessionFinished.get() && activeRequests.contains(reqHash)) {
                    int chunk = Math.min(frameBytes, decodedPcm.length - offset);
                    lastWriteProgressMs.set(SystemClock.elapsedRealtime());
                    out.write(decodedPcm, offset, chunk);
                    offset += chunk;
                    currentPcmOffset.set(offset);
                    streamedAfterPrimerBytes += chunk;
                    long writtenNow = totalBytesWritten.addAndGet(chunk);
                    lastWriteProgressMs.set(SystemClock.elapsedRealtime());

                    if (writtenNow > pipeCapacityBytes + 2048) {
                        pipeReadConfirmed.set(true);
                    }

                    // Sincronización con reloj de tiempo real (32 bytes = 1 ms a 16 kHz 16-bit mono)
                    long targetElapsedMs = (streamedAfterPrimerBytes * 1000L) / BYTES_PER_SECOND_16K_MONO;
                    long actualElapsedMs = SystemClock.elapsedRealtime() - streamClockStartMs;
                    long sleepMs = targetElapsedMs - actualElapsedMs;
                    if (sleepMs > 2L) {
                        try {
                            Thread.sleep(Math.min(22L, sleepMs));
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }

                // Añadir silencio digital breve al finalizar el flujo para que el detector de actividad de voz (VAD) cierre el último segmento
                int minTrailingSilence = 12800; // 400 ms de silencio a 16 kHz
                int neededExtraBytes = minTrailingSilence;
                if (!pipeReadConfirmed.get()) {
                    int minTotalForProof = pipeCapacityBytes + 6400;
                    neededExtraBytes = Math.max(minTrailingSilence, (int) (minTotalForProof - totalBytesWritten.get()));
                }
                byte[] silenceFrame = new byte[frameBytes];
                int silenceWritten = 0;

                while (silenceWritten < neededExtraBytes && !sessionFinished.get() && activeRequests.contains(reqHash)) {
                    int chunk = Math.min(frameBytes, neededExtraBytes - silenceWritten);
                    lastWriteProgressMs.set(SystemClock.elapsedRealtime());
                    out.write(silenceFrame, 0, chunk);
                    silenceWritten += chunk;
                    long writtenNow = totalBytesWritten.addAndGet(chunk);
                    lastWriteProgressMs.set(SystemClock.elapsedRealtime());

                    if (writtenNow > pipeCapacityBytes + 2048) {
                        pipeReadConfirmed.set(true);
                    }

                    try {
                        Thread.sleep(15L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                out.flush();
            } catch (Throwable writeErr) {
                if (!sessionFinished.get() && totalBytesWritten.get() <= pipeCapacityBytes && startOffset == 0) {
                    pipeBrokenByEngine.set(true);
                }
                FileLog.d("PatataVoiceTranscriptionController pipe stream finished/interrupted: " + writeErr.getMessage());
            }
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController pipe setup error", t);
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorGeneric);
            AndroidUtilities.runOnUIThread(() -> applyErrorOrPreservePartial(messageObject, err));
        }
    }

    private int configureAndMeasurePipeCapacity(FileDescriptor writeFd) {
        final int F_SETPIPE_SZ = 1031;
        final int F_GETPIPE_SZ = 1032;
        try {
            Class<?> osClass = Class.forName("android.system.Os");
            Method fcntlInt = osClass.getMethod("fcntlInt", FileDescriptor.class, int.class, int.class);
            try {
                fcntlInt.invoke(null, writeFd, F_SETPIPE_SZ, 16384);
            } catch (Throwable ignore) {
            }
            Object actualSize = fcntlInt.invoke(null, writeFd, F_GETPIPE_SZ, 0);
            if (actualSize instanceof Integer && (Integer) actualSize > 0) {
                return (Integer) actualSize;
            }
        } catch (Throwable ignore) {
        }
        return 65536;
    }

    private ComponentName findGoogleRecognitionService(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            List<ResolveInfo> services = pm.queryIntentServices(new Intent(RecognitionService.SERVICE_INTERFACE), 0);
            if (services != null) {
                ComponentName fallbackGoogle = null;
                for (ResolveInfo info : services) {
                    if (info == null || info.serviceInfo == null) {
                        continue;
                    }
                    ServiceInfo si = info.serviceInfo;
                    if (!si.enabled) {
                        continue;
                    }
                    if ("com.google.android.tts".equals(si.packageName)) {
                        return new ComponentName(si.packageName, si.name);
                    }
                    if ("com.google.android.googlequicksearchbox".equals(si.packageName)
                            || "com.google.android.as".equals(si.packageName)) {
                        fallbackGoogle = new ComponentName(si.packageName, si.name);
                    }
                }
                if (fallbackGoogle != null) {
                    return fallbackGoogle;
                }
            }
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController findGoogleRecognitionService error", t);
        }
        return null;
    }

    private File resolveOrDownloadAudioFile(final MessageObject messageObject) {
        final int account = messageObject.currentAccount;
        File path = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
        if (path != null && path.exists() && path.length() > 0) {
            return path;
        }
        TLRPC.Document document = messageObject.getDocument();
        if (document != null) {
            File docPath = FileLoader.getInstance(account).getPathToAttach(document, true);
            if (docPath != null && docPath.exists() && docPath.length() > 0) {
                return docPath;
            }
            String dlStatus = LocaleController.getString(R.string.PatataVoiceTranscriptionErrorDownload);
            updateStreamingProgress(messageObject, dlStatus);
            AndroidUtilities.runOnUIThread(() -> {
                FileLoader.getInstance(account).loadFile(document, messageObject, FileLoader.PRIORITY_HIGH, 0);
            });

            int hash = getMessageHash(messageObject);
            long deadline = SystemClock.elapsedRealtime() + 15000L;
            while (SystemClock.elapsedRealtime() < deadline && activeRequests.contains(hash)) {
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                path = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
                if (path != null && path.exists() && path.length() > 0) {
                    updateStreamingProgress(messageObject, LocaleController.getString(R.string.PatataVoiceTranscribingStatus));
                    return path;
                }
                docPath = FileLoader.getInstance(account).getPathToAttach(document, true);
                if (docPath != null && docPath.exists() && docPath.length() > 0) {
                    updateStreamingProgress(messageObject, LocaleController.getString(R.string.PatataVoiceTranscribingStatus));
                    return docPath;
                }
            }
        }
        return null;
    }

    private void startSpeechRecognizerWithPipe(
            final Context context,
            final MessageObject messageObject,
            final byte[] decodedPcm,
            final int segmentStartOffset,
            final AtomicInteger currentPcmOffset,
            final TranscriptionAccumulator accumulator,
            final ParcelFileDescriptor readPipe,
            final ParcelFileDescriptor writePipe,
            final int reqHash,
            final int pipeCapacityBytes,
            final CountDownLatch readyForSpeechLatch,
            final AtomicBoolean sessionFinished,
            final AtomicBoolean pipeReadConfirmed,
            final AtomicBoolean pipeBrokenByEngine,
            final AtomicLong totalBytesWritten,
            final AtomicLong lastWriteProgressMs,
            final boolean usePreferredGoogleComponent
    ) {
        if (!activeRequests.contains(reqHash)) {
            sessionFinished.set(true);
            readyForSpeechLatch.countDown();
            try {
                readPipe.close();
            } catch (Throwable ignore) {
            }
            try {
                writePipe.close();
            } catch (Throwable ignore) {
            }
            return;
        }

        SpeechRecognizer recognizer = null;
        ComponentName preferredComponent = usePreferredGoogleComponent ? findGoogleRecognitionService(context) : null;
        try {
            if (preferredComponent != null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context, preferredComponent);
            } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context);
            }
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController createSpeechRecognizer failed", t);
        }

        if (recognizer == null) {
            sessionFinished.set(true);
            readyForSpeechLatch.countDown();
            try {
                readPipe.close();
            } catch (Throwable ignore) {
            }
            try {
                writePipe.close();
            } catch (Throwable ignore) {
            }
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoEngine);
            applyErrorOrPreservePartial(messageObject, err);
            return;
        }

        final SpeechRecognizer finalRecognizer = recognizer;
        final boolean boundToCustomComponent = preferredComponent != null;

        // Watchdog que verifica cada 600 ms que el motor esté consumiendo el pipe (y no bloqueado usando el micrófono físico)
        final Runnable[] pipeWatchdogHolder = new Runnable[1];
        pipeWatchdogHolder[0] = new Runnable() {
            @Override
            public void run() {
                if (sessionFinished.get() || !activeRequests.contains(reqHash)) {
                    return;
                }
                long idleMs = SystemClock.elapsedRealtime() - lastWriteProgressMs.get();
                if (!pipeReadConfirmed.get() && (pipeBrokenByEngine.get() || (totalBytesWritten.get() >= pipeCapacityBytes && idleMs > 2500L))) {
                    sessionFinished.set(true);
                    readyForSpeechLatch.countDown();
                    try {
                        writePipe.close();
                    } catch (Throwable ignore) {
                    }
                    try {
                        readPipe.close();
                    } catch (Throwable ignore) {
                    }
                    try {
                        finalRecognizer.cancel();
                        finalRecognizer.destroy();
                    } catch (Throwable ignore) {
                    }
                    if (boundToCustomComponent) {
                        audioDecodeExecutor.execute(() -> runSynchronizedSpeechRecognizerSession(
                                context, messageObject, decodedPcm, segmentStartOffset, accumulator, reqHash, false
                        ));
                    } else {
                        String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorExternalAudioNotSupported);
                        applyErrorOrPreservePartial(messageObject, err);
                    }
                    return;
                }
                AndroidUtilities.runOnUIThread(pipeWatchdogHolder[0], 600L);
            }
        };
        AndroidUtilities.runOnUIThread(pipeWatchdogHolder[0], 1200L);

        finalRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                readyForSpeechLatch.countDown();
            }

            @Override
            public void onBeginningOfSpeech() {
                readyForSpeechLatch.countDown();
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int error) {
                if (sessionFinished.getAndSet(true)) {
                    return;
                }
                readyForSpeechLatch.countDown();
                accumulator.commitPendingWindow();
                cleanup();
                if (!activeRequests.contains(reqHash)) {
                    return;
                }

                if (boundToCustomComponent && !accumulator.hasText() && segmentStartOffset == 0
                        && (error == SpeechRecognizer.ERROR_CLIENT
                        || error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        || error == SpeechRecognizer.ERROR_SERVER
                        || error == 12 /* ERROR_LANGUAGE_NOT_SUPPORTED */
                        || error == 13 /* ERROR_LANGUAGE_UNAVAILABLE */)) {
                    audioDecodeExecutor.execute(() -> runSynchronizedSpeechRecognizerSession(
                            context, messageObject, decodedPcm, 0, accumulator, reqHash, false
                    ));
                    return;
                }

                if (!pipeReadConfirmed.get() && pipeBrokenByEngine.get() && !accumulator.hasText()) {
                    applyErrorOrPreservePartial(
                            messageObject,
                            ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorExternalAudioNotSupported)
                    );
                    return;
                }

                // Si es un audio largo y aún queda PCM por transcribir tras una pausa o límite de sesión, continuar en el siguiente segmento
                if (pipeReadConfirmed.get() && shouldContinueNextSegment(error)) {
                    if (scheduleNextSegmentIfRemaining(
                            context,
                            messageObject,
                            decodedPcm,
                            segmentStartOffset,
                            currentPcmOffset.get(),
                            accumulator,
                            reqHash,
                            usePreferredGoogleComponent
                    )) {
                        return;
                    }
                }

                if (accumulator.hasText() && pipeReadConfirmed.get()) {
                    applySuccessfulTranscription(messageObject, accumulator.getFullText());
                } else {
                    String msg = mapSpeechRecognizerErrorToMessage(error);
                    applyErrorOrPreservePartial(messageObject, ERROR_PREFIX + msg);
                }
            }

            @Override
            public void onResults(Bundle results) {
                if (sessionFinished.getAndSet(true)) {
                    return;
                }
                readyForSpeechLatch.countDown();
                String segmentText = extractBestMatch(results);
                accumulator.onSegmentFinalized(segmentText);
                cleanup();
                if (!activeRequests.contains(reqHash)) {
                    return;
                }
                if (!pipeReadConfirmed.get()) {
                    if (boundToCustomComponent) {
                        audioDecodeExecutor.execute(() -> runSynchronizedSpeechRecognizerSession(
                                context, messageObject, decodedPcm, segmentStartOffset, accumulator, reqHash, false
                        ));
                    } else {
                        applyErrorOrPreservePartial(
                                messageObject,
                                ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorExternalAudioNotSupported)
                        );
                    }
                    return;
                }

                // Si SpeechRecognizer cerró el segmento antes de que terminara el audio largo, encadenar el siguiente segmento
                if (scheduleNextSegmentIfRemaining(
                        context,
                        messageObject,
                        decodedPcm,
                        segmentStartOffset,
                        currentPcmOffset.get(),
                        accumulator,
                        reqHash,
                        usePreferredGoogleComponent
                )) {
                    return;
                }

                String finalResult = accumulator.getFullText();
                if (!TextUtils.isEmpty(finalResult)) {
                    applySuccessfulTranscription(messageObject, finalResult);
                } else {
                    applyErrorOrPreservePartial(
                            messageObject,
                            ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoSpeech)
                    );
                }
            }

            @Override
            public void onSegmentResults(Bundle segmentResults) {
                if (!pipeReadConfirmed.get()) {
                    return;
                }
                String segmentText = extractBestMatch(segmentResults);
                accumulator.onSegmentFinalized(segmentText);
                if (accumulator.hasText()) {
                    publishLiveProgress(messageObject, accumulator);
                }
            }

            @Override
            public void onEndOfSegmentedSession() {
                if (sessionFinished.getAndSet(true)) {
                    return;
                }
                readyForSpeechLatch.countDown();
                accumulator.commitPendingWindow();
                cleanup();
                if (!activeRequests.contains(reqHash)) {
                    return;
                }
                if (!pipeReadConfirmed.get()) {
                    applyErrorOrPreservePartial(
                            messageObject,
                            ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorExternalAudioNotSupported)
                    );
                    return;
                }

                if (scheduleNextSegmentIfRemaining(
                        context,
                        messageObject,
                        decodedPcm,
                        segmentStartOffset,
                        currentPcmOffset.get(),
                        accumulator,
                        reqHash,
                        usePreferredGoogleComponent
                )) {
                    return;
                }

                String finalResult = accumulator.getFullText();
                if (!TextUtils.isEmpty(finalResult)) {
                    applySuccessfulTranscription(messageObject, finalResult);
                } else {
                    applyErrorOrPreservePartial(
                            messageObject,
                            ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoSpeech)
                    );
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                if (partialResults == null || !pipeReadConfirmed.get()) {
                    return;
                }
                String mainPartial = extractBestMatch(partialResults);
                String unstablePartial = extractUnstableMatch(partialResults);
                accumulator.onPartialUpdate(mainPartial, unstablePartial);
                if (accumulator.hasText()) {
                    publishLiveProgress(messageObject, accumulator);
                }
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }

            private boolean shouldContinueNextSegment(int error) {
                return error == SpeechRecognizer.ERROR_NO_MATCH
                        || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        || error == SpeechRecognizer.ERROR_CLIENT
                        || error == 11; /* ERROR_SERVER_DISCONNECTED */
            }

            private String extractBestMatch(Bundle bundle) {
                if (bundle == null) {
                    return "";
                }
                ArrayList<String> matches = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty() && matches.get(0) != null) {
                    return matches.get(0).trim();
                }
                return "";
            }

            private String extractUnstableMatch(Bundle bundle) {
                if (bundle == null) {
                    return "";
                }
                ArrayList<String> unstable = bundle.getStringArrayList(EXTRA_UNSTABLE_TEXT);
                if (unstable != null && !unstable.isEmpty() && unstable.get(0) != null) {
                    return unstable.get(0).trim();
                }
                return "";
            }

            private void cleanup() {
                AndroidUtilities.cancelRunOnUIThread(pipeWatchdogHolder[0]);
                try {
                    readPipe.close();
                } catch (Throwable ignore) {
                }
                try {
                    writePipe.close();
                } catch (Throwable ignore) {
                }
                try {
                    finalRecognizer.destroy();
                } catch (Throwable ignore) {
                }
            }
        });

        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15000L);
            if (context.getPackageName() != null) {
                intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.getPackageName());
            }

            String configuredLang = PatataConfig.getVoiceTranscriptionLanguage();
            if (!TextUtils.isEmpty(configuredLang) && !"auto".equalsIgnoreCase(configuredLang)) {
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, configuredLang);
            } else {
                Locale currentLocale = LocaleController.getInstance().getCurrentLocale();
                if (currentLocale != null) {
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocale.toLanguageTag());
                }
            }

            if (Build.VERSION.SDK_INT >= 33) {
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readPipe);
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1);
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, TARGET_SAMPLE_RATE);
            }

            finalRecognizer.startListening(intent);

            AndroidUtilities.runOnUIThread(() -> {
                try {
                    readPipe.close();
                } catch (Throwable ignore) {
                }
            }, 200L);
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController startListening failed", t);
            sessionFinished.set(true);
            readyForSpeechLatch.countDown();
            AndroidUtilities.cancelRunOnUIThread(pipeWatchdogHolder[0]);
            try {
                readPipe.close();
            } catch (Throwable ignore) {
            }
            try {
                writePipe.close();
            } catch (Throwable ignore) {
            }
            try {
                finalRecognizer.destroy();
            } catch (Throwable ignore) {
            }
            String err = ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoEngine);
            applyErrorOrPreservePartial(messageObject, err);
        }
    }

    /**
     * Comprueba si aún quedan más de 350 ms de audio PCM por procesar tras el cierre de un segmento,
     * y en tal caso lanza automáticamente la siguiente sesión de SpeechRecognizer manteniendo el acumulador.
     */
    private boolean scheduleNextSegmentIfRemaining(
            final Context context,
            final MessageObject messageObject,
            final byte[] decodedPcm,
            final int previousStartOffset,
            final int reachedOffset,
            final TranscriptionAccumulator accumulator,
            final int reqHash,
            final boolean usePreferredGoogleComponent
    ) {
        if (!activeRequests.contains(reqHash) || decodedPcm == null) {
            return false;
        }
        final int minRemainingBytes = 11200; // ~350 ms a 16 kHz 16-bit mono
        final int minAdvanceBytes = 6400;    // ~200 ms de avance mínimo garantizado por segmento
        int remaining = decodedPcm.length - reachedOffset;
        if (remaining <= minRemainingBytes || reachedOffset < previousStartOffset + minAdvanceBytes) {
            return false;
        }

        if (accumulator.hasText()) {
            publishLiveProgress(messageObject, accumulator);
        }

        // Retroceder 120 ms (3840 bytes) en la frontera del segmento para no cortar sílabas;
        // el acumulador deduplica cualquier palabra solapada automáticamente.
        final int nextStartOffset = Math.max(
                previousStartOffset + minAdvanceBytes,
                (reachedOffset - 3840) & ~1
        );

        audioDecodeExecutor.execute(() -> {
            if (!activeRequests.contains(reqHash)) {
                return;
            }
            runSynchronizedSpeechRecognizerSession(
                    context,
                    messageObject,
                    decodedPcm,
                    nextStartOffset,
                    accumulator,
                    reqHash,
                    usePreferredGoogleComponent
            );
        });
        return true;
    }

    private void publishLiveProgress(final MessageObject messageObject, final TranscriptionAccumulator accumulator) {
        if (messageObject == null || accumulator == null) {
            return;
        }
        String fullLiveText = accumulator.getFullText();
        if (!TextUtils.isEmpty(fullLiveText)) {
            updateStreamingProgress(messageObject, fullLiveText);
        }
    }

    private String mapSpeechRecognizerErrorToMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoSpeech);
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return LocaleController.getString(R.string.PatataVoiceTranscriptionErrorPermission);
            case SpeechRecognizer.ERROR_AUDIO:
                return LocaleController.getString(R.string.PatataVoiceTranscriptionErrorExternalAudioNotSupported);
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return LocaleController.formatString(R.string.PatataVoiceTranscriptionErrorDetailFormat, "ERROR_NETWORK (" + error + ")");
            case SpeechRecognizer.ERROR_CLIENT:
                return LocaleController.formatString(R.string.PatataVoiceTranscriptionErrorDetailFormat, "ERROR_CLIENT (" + error + ")");
            case SpeechRecognizer.ERROR_SERVER:
            case 11: // ERROR_SERVER_DISCONNECTED
                return LocaleController.formatString(R.string.PatataVoiceTranscriptionErrorDetailFormat, "ERROR_SERVER (" + error + ")");
            case 12: // ERROR_LANGUAGE_NOT_SUPPORTED
            case 13: // ERROR_LANGUAGE_UNAVAILABLE
                return LocaleController.formatString(R.string.PatataVoiceTranscriptionErrorDetailFormat, "LANGUAGE_UNAVAILABLE (" + error + ")");
            default:
                return LocaleController.formatString(R.string.PatataVoiceTranscriptionErrorDetailFormat, "CODE_" + error);
        }
    }

    private byte[] decodeAudioFileToPcm16kBytes(File audioFile, int reqHash) {
        try {
            byte[] nativePcm = nativeDecodeAudioToPcm16k(audioFile.getAbsolutePath());
            if (nativePcm != null && nativePcm.length >= 640) {
                return nativePcm;
            }
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController nativeDecodeAudioToPcm16k fallback", t);
        }

        MediaExtractor extractor = null;
        MediaCodec codec = null;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(65536);
            extractor = new MediaExtractor();
            extractor.setDataSource(audioFile.getAbsolutePath());

            int audioTrackIndex = -1;
            MediaFormat inputFormat = null;
            int trackCount = extractor.getTrackCount();
            for (int i = 0; i < trackCount; i++) {
                MediaFormat format = extractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrackIndex = i;
                    inputFormat = format;
                    break;
                }
            }

            if (audioTrackIndex < 0 || inputFormat == null) {
                return null;
            }

            extractor.selectTrack(audioTrackIndex);
            String mime = inputFormat.getString(MediaFormat.KEY_MIME);
            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(inputFormat, null, null, 0);
            codec.start();

            int sampleRate = inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                    ? inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    : 48000;
            int channels = inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                    ? inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    : 1;

            MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
            boolean inputDone = false;
            boolean outputDone = false;
            byte[] writeBuf = new byte[4096];

            while (!outputDone && activeRequests.contains(reqHash)) {
                if (!inputDone) {
                    int inIndex = codec.dequeueInputBuffer(10000);
                    if (inIndex >= 0) {
                        ByteBuffer inputBuffer = codec.getInputBuffer(inIndex);
                        if (inputBuffer != null) {
                            int sampleSize = extractor.readSampleData(inputBuffer, 0);
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                inputDone = true;
                            } else {
                                long presentationTimeUs = extractor.getSampleTime();
                                codec.queueInputBuffer(inIndex, 0, sampleSize, presentationTimeUs, 0);
                                extractor.advance();
                            }
                        }
                    }
                }

                int outIndex = codec.dequeueOutputBuffer(bufferInfo, 10000);
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat outFormat = codec.getOutputFormat();
                    if (outFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    }
                    if (outFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = Math.max(1, outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT));
                    }
                } else if (outIndex >= 0) {
                    ByteBuffer outputBuffer = codec.getOutputBuffer(outIndex);
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        outputBuffer.position(bufferInfo.offset);
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size);
                        outputBuffer.order(ByteOrder.LITTLE_ENDIAN);

                        int totalShorts = bufferInfo.size / 2;
                        int frames = totalShorts / Math.max(1, channels);
                        double ratio = (double) sampleRate / (double) TARGET_SAMPLE_RATE;
                        if (ratio <= 0) {
                            ratio = 1.0;
                        }
                        int outFrames = (int) (frames / ratio);
                        int byteIdx = 0;

                        for (int f = 0; f < outFrames; f++) {
                            int srcFrame = Math.min(frames - 1, (int) (f * ratio));
                            int sum = 0;
                            for (int c = 0; c < channels; c++) {
                                int shortPos = (srcFrame * channels + c) * 2 + bufferInfo.offset;
                                if (shortPos + 1 < bufferInfo.offset + bufferInfo.size) {
                                    sum += outputBuffer.getShort(shortPos);
                                }
                            }
                            short monoSample = (short) (sum / Math.max(1, channels));
                            writeBuf[byteIdx++] = (byte) (monoSample & 0xFF);
                            writeBuf[byteIdx++] = (byte) ((monoSample >> 8) & 0xFF);
                            if (byteIdx >= writeBuf.length - 2) {
                                out.write(writeBuf, 0, byteIdx);
                                byteIdx = 0;
                            }
                        }
                        if (byteIdx > 0) {
                            out.write(writeBuf, 0, byteIdx);
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false);
                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true;
                    }
                }
            }
            return out.toByteArray();
        } catch (Throwable t) {
            FileLog.e("PatataVoiceTranscriptionController decodeAudioFileToPcm16kBytes failed", t);
            return null;
        } finally {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Throwable ignore) {
                }
                try {
                    codec.release();
                } catch (Throwable ignore) {
                }
            }
            if (extractor != null) {
                try {
                    extractor.release();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private void updateStreamingProgress(final MessageObject messageObject, final String partialText) {
        if (messageObject == null || messageObject.messageOwner == null || TextUtils.isEmpty(partialText)) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!activeRequests.contains(getMessageHash(messageObject))) {
                return;
            }
            TranscribeButton.openVideoTranscription(messageObject);
            messageObject.messageOwner.voiceTranscription = partialText;
            messageObject.messageOwner.voiceTranscriptionOpen = true;
            messageObject.messageOwner.voiceTranscriptionFinal = false;
            NotificationCenter.getInstance(messageObject.currentAccount).postNotificationName(
                    NotificationCenter.voiceTranscriptionUpdate,
                    messageObject,
                    null,
                    partialText,
                    Boolean.TRUE,
                    Boolean.FALSE
            );
        });
    }

    private void applySuccessfulTranscription(final MessageObject messageObject, final String rawText) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        final int account = messageObject.currentAccount;
        final long dialogId = messageObject.getDialogId();
        final int messageId = messageObject.getId();
        final int reqHash = getMessageHash(messageObject);
        activeRequests.remove(reqHash);
        activeAccumulators.remove(reqHash);

        final String cleanText = rawText != null ? rawText.trim() : "";
        if (cleanText.isEmpty()) {
            applyErrorState(messageObject, ERROR_PREFIX + LocaleController.getString(R.string.PatataVoiceTranscriptionErrorNoSpeech));
            return;
        }

        TranscribeButton.openVideoTranscription(messageObject);
        messageObject.messageOwner.voiceTranscription = cleanText;
        messageObject.messageOwner.voiceTranscriptionOpen = true;
        messageObject.messageOwner.voiceTranscriptionFinal = true;

        persistTranscriptionState(messageObject, cleanText, true);
        MessagesStorage.getInstance(account).updateMessageVoiceTranscription(dialogId, messageId, cleanText, messageObject.messageOwner);
        NotificationCenter.getInstance(account).postNotificationName(
                NotificationCenter.voiceTranscriptionUpdate,
                messageObject,
                null,
                cleanText,
                Boolean.TRUE,
                Boolean.TRUE
        );

        maybeAppendTargetTranslation(messageObject, cleanText);
    }

    private void maybeAppendTargetTranslation(final MessageObject messageObject, final String baseTranscription) {
        if (!PatataConfig.isVoiceTranscriptionTranslateEnabled() || TextUtils.isEmpty(baseTranscription)) {
            return;
        }
        String translatedHeaderPrefix = "🌐 ";
        if (baseTranscription.contains(translatedHeaderPrefix)) {
            return;
        }
        final String targetLang = PatataConfig.getEffectiveTargetLanguage();
        final int account = messageObject.currentAccount;
        final long dialogId = messageObject.getDialogId();
        final int messageId = messageObject.getId();

        TranslationRequest request = new TranslationRequest(
                baseTranscription,
                "auto",
                targetLang,
                PatataConfig.PROVIDER_GOOGLE_WEB,
                account,
                null,
                messageId,
                null,
                false
        );

        PatataTranslationManager.getInstance().translate(
                request,
                new TranslationProvider.Callback() {
                    @Override
                    public void onSuccess(TranslationResult result) {
                        if (result == null || TextUtils.isEmpty(result.translatedText)) {
                            return;
                        }
                        String translated = result.translatedText.trim();
                        if (translated.isEmpty() || translated.equalsIgnoreCase(baseTranscription.trim())) {
                            return;
                        }
                        if (!TextUtils.isEmpty(result.detectedSourceLanguage)
                                && PatataConfig.normalizeLanguageCode(result.detectedSourceLanguage)
                                .equals(PatataConfig.normalizeLanguageCode(targetLang))) {
                            return;
                        }
                        String langBadge = targetLang.toUpperCase(Locale.ROOT);
                        String header = "🌐 " + LocaleController.formatString(R.string.PatataVoiceTranscriptionTranslatedHeader, langBadge);
                        String combined = baseTranscription + "\n\n" + header + ":\n" + translated;

                        messageObject.messageOwner.voiceTranscription = combined;
                        messageObject.messageOwner.voiceTranscriptionFinal = true;
                        persistTranscriptionState(messageObject, combined, messageObject.messageOwner.voiceTranscriptionOpen);
                        MessagesStorage.getInstance(account).updateMessageVoiceTranscription(dialogId, messageId, combined, messageObject.messageOwner);
                        if (messageObject.messageOwner.voiceTranscriptionOpen) {
                            NotificationCenter.getInstance(account).postNotificationName(
                                    NotificationCenter.voiceTranscriptionUpdate,
                                    messageObject,
                                    null,
                                    combined,
                                    Boolean.TRUE,
                                    Boolean.TRUE
                            );
                        }
                    }

                    @Override
                    public void onError(TranslationError error) {
                        // Conservar la transcripción original intacta si falla la traducción secundaria
                    }
                }
        );
    }

    /**
     * Si ocurre un error a mitad del reconocimiento pero ya se habían reconocido segmentos anteriores,
     * conserva y persiste todo el texto obtenido hasta ese momento en lugar de sobrescribirlo con un error.
     */
    private void applyErrorOrPreservePartial(final MessageObject messageObject, final String errorMessage) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        final int reqHash = getMessageHash(messageObject);
        TranscriptionAccumulator acc = activeAccumulators.get(reqHash);
        if (acc != null) {
            acc.commitPendingWindow();
            if (acc.hasText()) {
                applySuccessfulTranscription(messageObject, acc.getFullText());
                return;
            }
        }
        applyErrorState(messageObject, errorMessage);
    }

    private void applyErrorState(final MessageObject messageObject, final String errorMessage) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        final int account = messageObject.currentAccount;
        final int reqHash = getMessageHash(messageObject);
        activeRequests.remove(reqHash);
        activeAccumulators.remove(reqHash);

        TranscribeButton.openVideoTranscription(messageObject);
        messageObject.messageOwner.voiceTranscription = errorMessage;
        messageObject.messageOwner.voiceTranscriptionOpen = true;
        messageObject.messageOwner.voiceTranscriptionFinal = true;

        NotificationCenter.getInstance(account).postNotificationName(
                NotificationCenter.voiceTranscriptionUpdate,
                messageObject,
                null,
                errorMessage,
                Boolean.TRUE,
                Boolean.TRUE
        );
    }

    private static int getMessageHash(MessageObject messageObject) {
        if (messageObject == null) {
            return 0;
        }
        return (messageObject.currentAccount * 31 + (int) (messageObject.getDialogId() ^ (messageObject.getDialogId() >>> 32))) * 31 + messageObject.getId();
    }

    private static String buildMsgStorageKey(MessageObject messageObject) {
        if (messageObject == null) {
            return "";
        }
        return "msg_" + messageObject.currentAccount + "_" + messageObject.getDialogId() + "_" + messageObject.getId();
    }

    private static String buildDocStorageKey(MessageObject messageObject) {
        if (messageObject == null) {
            return "";
        }
        TLRPC.Document doc = messageObject.getDocument();
        if (doc != null && doc.id != 0) {
            return "doc_" + doc.id;
        }
        return "";
    }

    /**
     * Acumulador progresivo de transcripción por mensaje.
     *
     * Gestiona:
     * 1. Segmentos ya confirmados (confirmedSegments).
     * 2. Ventana parcial estable actual (currentWindowStable) e inestable (currentWindowUnstable).
     * 3. Detección automática cuando SpeechRecognizer reinicia su ventana de hipótesis interna en
     *    onPartialResults («cambio de página»), consolidando el segmento anterior antes de iniciar el nuevo.
     * 4. Concatenación inteligente sin duplicar palabras solapadas entre segmentos.
     */
    private static final class TranscriptionAccumulator {
        private final StringBuilder confirmedSegments = new StringBuilder();
        private String currentWindowStable = "";
        private String currentWindowUnstable = "";

        synchronized void onPartialUpdate(String mainHypothesis, String unstableTail) {
            String cleanMain = cleanWhitespace(mainHypothesis);
            String cleanUnstable = cleanWhitespace(unstableTail);

            if (cleanMain.isEmpty() && cleanUnstable.isEmpty()) {
                // El motor limpió la ventana parcial para iniciar un nuevo segmento: consolidar lo acumulado en la ventana actual
                commitPendingWindow();
                return;
            }

            if (!cleanMain.isEmpty()) {
                if (currentWindowStable.isEmpty()) {
                    currentWindowStable = cleanMain;
                } else if (isNewUtteranceWindow(currentWindowStable, cleanMain)) {
                    // El motor inició una nueva ventana («cambió de página») en onPartialResults:
                    // guardar el segmento anterior en confirmedSegments antes de actualizar la ventana activa.
                    appendWithoutOverlap(confirmedSegments, currentWindowStable);
                    currentWindowStable = cleanMain;
                } else {
                    currentWindowStable = mergeSameWindowHypothesis(currentWindowStable, cleanMain);
                }
            }
            currentWindowUnstable = cleanUnstable;
        }

        synchronized void onSegmentFinalized(String finalSegmentText) {
            String cleanFinal = cleanWhitespace(finalSegmentText);
            if (!cleanFinal.isEmpty()) {
                if (!currentWindowStable.isEmpty()) {
                    if (isNewUtteranceWindow(currentWindowStable, cleanFinal)) {
                        appendWithoutOverlap(confirmedSegments, currentWindowStable);
                        appendWithoutOverlap(confirmedSegments, cleanFinal);
                    } else {
                        String mergedWindow = mergeSameWindowHypothesis(currentWindowStable, cleanFinal);
                        appendWithoutOverlap(confirmedSegments, mergedWindow);
                    }
                } else {
                    appendWithoutOverlap(confirmedSegments, cleanFinal);
                }
            } else {
                commitPendingWindow();
            }
            currentWindowStable = "";
            currentWindowUnstable = "";
        }

        synchronized void commitPendingWindow() {
            String pending = combineWindow(currentWindowStable, currentWindowUnstable);
            if (!pending.isEmpty()) {
                appendWithoutOverlap(confirmedSegments, pending);
            }
            currentWindowStable = "";
            currentWindowUnstable = "";
        }

        synchronized String getConfirmedText() {
            return confirmedSegments.toString().trim();
        }

        synchronized String getInProgressText() {
            return combineWindow(currentWindowStable, currentWindowUnstable);
        }

        synchronized String getFullText() {
            StringBuilder full = new StringBuilder(confirmedSegments.toString().trim());
            String inProgress = getInProgressText();
            if (!inProgress.isEmpty()) {
                appendWithoutOverlap(full, inProgress);
            }
            return full.toString().trim();
        }

        synchronized boolean hasText() {
            return confirmedSegments.length() > 0
                    || !currentWindowStable.isEmpty()
                    || !currentWindowUnstable.isEmpty();
        }

        private static String combineWindow(String stable, String unstable) {
            if (stable.isEmpty()) {
                return unstable;
            }
            if (unstable.isEmpty()) {
                return stable;
            }
            StringBuilder sb = new StringBuilder(stable);
            appendWithoutOverlap(sb, unstable);
            return sb.toString().trim();
        }

        /**
         * Detecta si newHypothesis corresponde a un nuevo segmento/ventana independiente (reinicio del buffer
         * parcial de SpeechRecognizer) en lugar de una extensión o corrección de prevHypothesis.
         */
        private static boolean isNewUtteranceWindow(String prevHypothesis, String newHypothesis) {
            String[] prevWords = splitWords(prevHypothesis);
            String[] newWords = splitWords(newHypothesis);
            if (prevWords.length < 2 || newWords.length == 0) {
                return false;
            }

            // 1. Si comparten la primera o segunda palabra inicial, es la misma ventana evolucionando
            String p0 = normalizeWord(prevWords[0]);
            String n0 = normalizeWord(newWords[0]);
            if (!p0.isEmpty() && p0.equals(n0)) {
                return false;
            }
            if (prevWords.length >= 2 && newWords.length >= 2) {
                String p1 = normalizeWord(prevWords[1]);
                String n1 = normalizeWord(newWords[1]);
                if (!p1.isEmpty() && (p1.equals(n1) || p1.equals(n0) || p0.equals(n1))) {
                    return false;
                }
            }

            // 2. Comprobar si el inicio de newWords aparece como sub-secuencia dentro de prevWords (ventana deslizante)
            int overlapAtTail = findTailHeadOverlapWords(prevWords, newWords);
            if (overlapAtTail > 0) {
                return false;
            }

            // 3. Si prevWords tenía contenido sustancial y newWords empezó con palabras totalmente distintas y más cortas,
            //    SpeechRecognizer acaba de reiniciar su buffer parcial para un nuevo segmento.
            return prevWords.length >= 3 || prevHypothesis.length() >= 14;
        }

        /**
         * Combina dos hipótesis pertenecientes a la misma ventana. Si el reconocedor deslizó la ventana
         * descartando palabras del principio, conserva el prefijo de prevHypothesis y añade la actualización.
         */
        private static String mergeSameWindowHypothesis(String prevHypothesis, String newHypothesis) {
            String[] prevWords = splitWords(prevHypothesis);
            String[] newWords = splitWords(newHypothesis);
            if (prevWords.length == 0) {
                return newHypothesis;
            }
            if (newWords.length == 0) {
                return prevHypothesis;
            }

            String p0 = normalizeWord(prevWords[0]);
            String n0 = normalizeWord(newWords[0]);
            if (!p0.isEmpty() && p0.equals(n0)) {
                // Misma frase desde el inicio: si newHypothesis es una actualización normal, usar newHypothesis;
                // pero si newHypothesis se truncó drásticamente a 1 palabra cuando prev tenía muchas, conservar prev.
                if (prevWords.length >= 5 && newWords.length <= 1) {
                    return prevHypothesis;
                }
                return newHypothesis;
            }

            // Si el final de prevWords solapa con el principio de newWords (ventana deslizante), unir sin duplicar
            int overlap = findTailHeadOverlapWords(prevWords, newWords);
            if (overlap > 0) {
                StringBuilder merged = new StringBuilder(prevHypothesis);
                appendRemainingWords(merged, newWords, overlap);
                return merged.toString().trim();
            }

            // Si newHypothesis es más largo o similar y corrigió la primera palabra de una frase corta, usar newHypothesis
            if (prevWords.length <= 2) {
                return newHypothesis;
            }

            // En caso contrario, conservar prevHypothesis y concatenar newHypothesis sin solapamiento
            StringBuilder merged = new StringBuilder(prevHypothesis);
            appendWithoutOverlap(merged, newHypothesis);
            return merged.toString().trim();
        }

        /**
         * Añade addition a target eliminando cualquier solapamiento de palabras entre el final de target
         * y el comienzo de addition, evitando repetir palabras al unir segmentos consecutivos.
         */
        static void appendWithoutOverlap(StringBuilder target, String addition) {
            String cleanAdd = cleanWhitespace(addition);
            if (cleanAdd.isEmpty()) {
                return;
            }
            String existing = target.toString().trim();
            if (existing.isEmpty()) {
                target.setLength(0);
                target.append(cleanAdd);
                return;
            }

            String[] existingWords = splitWords(existing);
            String[] addWords = splitWords(cleanAdd);
            if (addWords.length == 0) {
                return;
            }

            // 1. Verificar si addition ya está íntegramente contenido al final de existing
            if (existingWords.length >= addWords.length) {
                boolean alreadyEndsWithAddition = true;
                int offset = existingWords.length - addWords.length;
                for (int i = 0; i < addWords.length; i++) {
                    if (!normalizeWord(existingWords[offset + i]).equals(normalizeWord(addWords[i]))) {
                        alreadyEndsWithAddition = false;
                        break;
                    }
                }
                if (alreadyEndsWithAddition) {
                    return;
                }
            }

            // 2. Verificar si addition contiene todo existing como prefijo exacto
            if (addWords.length > existingWords.length) {
                boolean additionStartsWithExisting = true;
                for (int i = 0; i < existingWords.length; i++) {
                    if (!normalizeWord(existingWords[i]).equals(normalizeWord(addWords[i]))) {
                        additionStartsWithExisting = false;
                        break;
                    }
                }
                if (additionStartsWithExisting) {
                    target.setLength(0);
                    target.append(cleanAdd);
                    return;
                }
            }

            // 3. Buscar el mayor solapamiento k (de hasta 10 palabras) entre el sufijo de existing y el prefijo de addition
            int overlap = findTailHeadOverlapWords(existingWords, addWords);
            if (overlap >= addWords.length) {
                return;
            }
            appendRemainingWords(target, addWords, overlap);
        }

        private static int findTailHeadOverlapWords(String[] tailSource, String[] headSource) {
            int maxK = Math.min(10, Math.min(tailSource.length, headSource.length));
            for (int k = maxK; k >= 1; k--) {
                boolean match = true;
                int tailStart = tailSource.length - k;
                for (int i = 0; i < k; i++) {
                    String w1 = normalizeWord(tailSource[tailStart + i]);
                    String w2 = normalizeWord(headSource[i]);
                    if (w1.isEmpty() || !w1.equals(w2)) {
                        match = false;
                        break;
                    }
                }
                if (match) {
                    return k;
                }
            }
            return 0;
        }

        private static void appendRemainingWords(StringBuilder target, String[] words, int startIndex) {
            for (int i = startIndex; i < words.length; i++) {
                String w = words[i];
                if (w == null || w.isEmpty()) {
                    continue;
                }
                if (target.length() > 0 && target.charAt(target.length() - 1) != ' ' && target.charAt(target.length() - 1) != '\n') {
                    target.append(' ');
                }
                target.append(w);
            }
        }

        private static String[] splitWords(String text) {
            String clean = cleanWhitespace(text);
            if (clean.isEmpty()) {
                return new String[0];
            }
            return clean.split("\\s+");
        }

        private static String cleanWhitespace(String text) {
            if (text == null) {
                return "";
            }
            return text.trim().replaceAll("[ \\t]+", " ");
        }

        private static String normalizeWord(String word) {
            if (word == null || word.isEmpty()) {
                return "";
            }
            int start = 0;
            int end = word.length();
            while (start < end && !Character.isLetterOrDigit(word.charAt(start))) {
                start++;
            }
            while (end > start && !Character.isLetterOrDigit(word.charAt(end - 1))) {
                end--;
            }
            if (start >= end) {
                return "";
            }
            return word.substring(start, end).toLowerCase(Locale.ROOT);
        }
    }
}
