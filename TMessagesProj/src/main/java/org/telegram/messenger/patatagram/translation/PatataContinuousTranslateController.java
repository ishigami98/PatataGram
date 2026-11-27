package org.telegram.messenger.patatagram.translation;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Controlador de traducción continua por conversación activa en PatataGram.
 *
 * Responsabilidades:
 * - Mantener el estado activo/inactivo de traducción continua por (cuenta, dialogId) durante la sesión.
 * - Encolar únicamente los mensajes de texto compatibles actualmente visibles en pantalla.
 * - Limitar la concurrencia máxima (MAX_CONCURRENT = 2) para evitar saturar la red o congelar el scroll.
 * - Deduplicar solicitudes en curso y reutilizar TranslationCache / PatataTranslationManager.
 * - Cancelar tareas pendientes al desactivar el modo o al salir de ChatActivity.
 */
public final class PatataContinuousTranslateController {

    private static final int MAX_CONCURRENT = 2;
    private static final int MAX_QUEUE_SIZE = 16;

    public interface MessageUpdateListener {
        void onMessageContinuousTranslationUpdated(MessageObject messageObject);
    }

    private static final class QueuedItem {
        final int account;
        final long dialogId;
        final int messageId;
        final String taskKey;
        final MessageObject messageObject;
        final String targetLang;
        final String providerId;
        final MessageUpdateListener listener;
        TranslationProvider.CancellableTask runningTask;
        boolean cancelled;

        QueuedItem(
                int account,
                long dialogId,
                int messageId,
                String taskKey,
                MessageObject messageObject,
                String targetLang,
                String providerId,
                MessageUpdateListener listener
        ) {
            this.account = account;
            this.dialogId = dialogId;
            this.messageId = messageId;
            this.taskKey = taskKey;
            this.messageObject = messageObject;
            this.targetLang = targetLang;
            this.providerId = providerId;
            this.listener = listener;
        }
    }

    private static volatile PatataContinuousTranslateController instance;

    private final Set<String> enabledDialogs = new HashSet<>();
    private final ArrayDeque<QueuedItem> pendingQueue = new ArrayDeque<>();
    private final Map<String, QueuedItem> inFlightTasks = new HashMap<>();

    private PatataContinuousTranslateController() {
    }

    public static PatataContinuousTranslateController getInstance() {
        if (instance == null) {
            synchronized (PatataContinuousTranslateController.class) {
                if (instance == null) {
                    instance = new PatataContinuousTranslateController();
                }
            }
        }
        return instance;
    }

    private static String makeDialogKey(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    private static String makeTaskKey(int account, long dialogId, int messageId, String providerId, String targetLang) {
        return account + "_" + dialogId + "_" + messageId + "_" + providerId + "_" + targetLang;
    }

    public boolean isDialogEnabled(int account, long dialogId) {
        if (dialogId == 0 || !PatataConfig.isTranslationEnabled()) {
            return false;
        }
        return enabledDialogs.contains(makeDialogKey(account, dialogId));
    }

    public boolean toggleDialog(int account, long dialogId) {
        boolean nextState = !isDialogEnabled(account, dialogId);
        setDialogEnabled(account, dialogId, nextState);
        return nextState;
    }

    public void setDialogEnabled(int account, long dialogId, boolean enabled) {
        String key = makeDialogKey(account, dialogId);
        if (enabled && PatataConfig.isTranslationEnabled() && dialogId != 0) {
            enabledDialogs.add(key);
        } else {
            enabledDialogs.remove(key);
            cancelDialogTasks(account, dialogId);
        }
    }

    /**
     * Procesa la lista de mensajes actualmente visibles en el RecyclerView del chat.
     */
    public void enqueueVisibleMessages(
            int account,
            long dialogId,
            List<MessageObject> visibleMessages,
            MessageUpdateListener listener
    ) {
        if (!isDialogEnabled(account, dialogId) || visibleMessages == null || visibleMessages.isEmpty()) {
            return;
        }

        final String providerId = PatataConfig.getTranslationProvider();
        final String targetLang = PatataConfig.normalizeLanguageCode(PatataConfig.getEffectiveTargetLanguage());
        final PatataTranslationManager manager = PatataTranslationManager.getInstance();

        for (int i = 0; i < visibleMessages.size(); i++) {
            MessageObject msg = visibleMessages.get(i);
            if (!isEligibleMessage(msg)) {
                continue;
            }

            CharSequence rawText = getOriginalMessageText(msg);
            if (!manager.isTranslatableText(rawText)) {
                continue;
            }

            // Si ya tiene traducción continua aplicada para este idioma y proveedor, solo asegurar el layout
            if (msg.isPatataContinuousReadyFor(providerId, targetLang)) {
                if (!msg.isPatataContinuousDisplayApplied() || !msg.isPatataContinuousDisplayModeUpToDate()) {
                    if (msg.applyPatataContinuousTranslationDisplay()) {
                        if (listener != null) {
                            listener.onMessageContinuousTranslationUpdated(msg);
                        }
                    }
                }
                continue;
            }

            // Consultar caché en memoria de forma síncrona primero para respuesta instantánea al hacer scroll
            TranslationResult cached = manager.getCache().get(rawText.toString(), targetLang, providerId);
            if (cached != null && !TextUtils.isEmpty(cached.translatedText)) {
                applyResultToMessage(msg, cached, providerId, targetLang, listener);
                continue;
            }

            String taskKey = makeTaskKey(account, dialogId, msg.getId(), providerId, targetLang);
            if (inFlightTasks.containsKey(taskKey) || isQueued(taskKey)) {
                continue;
            }

            // Limitar tamaño de cola descartando los más antiguos si el usuario hace scroll muy rápido
            while (pendingQueue.size() >= MAX_QUEUE_SIZE) {
                QueuedItem dropped = pendingQueue.pollFirst();
                if (dropped != null && dropped.messageObject != null) {
                    dropped.messageObject.patataContinuousLoading = false;
                }
            }

            msg.patataContinuousLoading = true;
            pendingQueue.addLast(new QueuedItem(
                    account,
                    dialogId,
                    msg.getId(),
                    taskKey,
                    msg,
                    targetLang,
                    providerId,
                    listener
            ));
        }

        pumpQueue();
    }

    private boolean isQueued(String taskKey) {
        for (QueuedItem item : pendingQueue) {
            if (taskKey.equals(item.taskKey)) {
                return true;
            }
        }
        return false;
    }

    private void pumpQueue() {
        while (inFlightTasks.size() < MAX_CONCURRENT && !pendingQueue.isEmpty()) {
            final QueuedItem item = pendingQueue.pollFirst();
            if (item == null || item.cancelled) {
                continue;
            }
            if (!isDialogEnabled(item.account, item.dialogId)) {
                item.messageObject.patataContinuousLoading = false;
                continue;
            }

            CharSequence rawText = getOriginalMessageText(item.messageObject);
            if (TextUtils.isEmpty(rawText)) {
                item.messageObject.patataContinuousLoading = false;
                continue;
            }

            inFlightTasks.put(item.taskKey, item);

            TLRPC.InputPeer peer = null;
            try {
                peer = MessagesController.getInstance(item.account).getInputPeer(item.dialogId);
            } catch (Throwable ignore) {
            }

            ArrayList<TLRPC.MessageEntity> entities = item.messageObject.messageOwner != null
                    ? item.messageObject.messageOwner.entities
                    : null;

            String knownSourceLang = item.messageObject.messageOwner != null
                    && !PatataTranslationManager.isUnknownLanguageCode(item.messageObject.messageOwner.originalLanguage)
                    ? item.messageObject.messageOwner.originalLanguage
                    : "auto";

            TranslationRequest request = new TranslationRequest(
                    rawText,
                    knownSourceLang,
                    item.targetLang,
                    item.providerId,
                    item.account,
                    peer,
                    item.messageId,
                    entities,
                    false
            );

            item.runningTask = PatataTranslationManager.getInstance().translate(request, new TranslationProvider.Callback() {
                @Override
                public void onSuccess(TranslationResult result) {
                    inFlightTasks.remove(item.taskKey);
                    item.messageObject.patataContinuousLoading = false;
                    if (!item.cancelled && isDialogEnabled(item.account, item.dialogId)) {
                        applyResultToMessage(item.messageObject, result, item.providerId, item.targetLang, item.listener);
                    }
                    pumpQueue();
                }

                @Override
                public void onError(TranslationError error) {
                    inFlightTasks.remove(item.taskKey);
                    item.messageObject.patataContinuousLoading = false;
                    pumpQueue();
                }
            });
        }
    }

    private void applyResultToMessage(
            MessageObject msg,
            TranslationResult result,
            String providerId,
            String targetLang,
            MessageUpdateListener listener
    ) {
        if (msg == null || result == null || TextUtils.isEmpty(result.translatedText)) {
            return;
        }
        CharSequence orig = getOriginalMessageText(msg);
        String origTrimmed = orig != null ? orig.toString().trim() : "";
        String transTrimmed = result.translatedText.trim();

        // Si el idioma detectado coincide exactamente con el idioma destino o el texto es idéntico,
        // marcamos como procesado pero sin duplicar el mismo texto debajo del mensaje original.
        String detectedNorm = result.detectedSourceLanguage != null
                ? PatataConfig.normalizeLanguageCode(result.detectedSourceLanguage)
                : "";
        boolean sameLang = !TextUtils.isEmpty(detectedNorm)
                && !"auto".equalsIgnoreCase(detectedNorm)
                && !"und".equalsIgnoreCase(detectedNorm)
                && detectedNorm.equalsIgnoreCase(targetLang);
        boolean identicalText = origTrimmed.equalsIgnoreCase(transTrimmed);

        String resolvedSourceLang = result.detectedSourceLanguage;
        if (PatataTranslationManager.isUnknownLanguageCode(resolvedSourceLang)
                && msg.messageOwner != null
                && !PatataTranslationManager.isUnknownLanguageCode(msg.messageOwner.originalLanguage)) {
            resolvedSourceLang = msg.messageOwner.originalLanguage;
        } else if (!PatataTranslationManager.isUnknownLanguageCode(resolvedSourceLang)
                && msg.messageOwner != null
                && PatataTranslationManager.isUnknownLanguageCode(msg.messageOwner.originalLanguage)) {
            msg.messageOwner.originalLanguage = resolvedSourceLang;
        }

        if (sameLang || identicalText) {
            msg.setPatataContinuousResult(providerId, targetLang, resolvedSourceLang, null, true);
            return;
        }

        msg.setPatataContinuousResult(
                providerId,
                targetLang,
                resolvedSourceLang,
                transTrimmed,
                false
        );
        if (msg.applyPatataContinuousTranslationDisplay()) {
            if (listener != null) {
                AndroidUtilities.runOnUIThread(() -> listener.onMessageContinuousTranslationUpdated(msg));
            }
        }
    }

    public void cancelDialogTasks(int account, long dialogId) {
        Iterator<QueuedItem> qIt = pendingQueue.iterator();
        while (qIt.hasNext()) {
            QueuedItem item = qIt.next();
            if (item.account == account && item.dialogId == dialogId) {
                item.cancelled = true;
                if (item.messageObject != null) {
                    item.messageObject.patataContinuousLoading = false;
                }
                qIt.remove();
            }
        }

        Iterator<Map.Entry<String, QueuedItem>> fIt = inFlightTasks.entrySet().iterator();
        while (fIt.hasNext()) {
            Map.Entry<String, QueuedItem> entry = fIt.next();
            QueuedItem item = entry.getValue();
            if (item.account == account && item.dialogId == dialogId) {
                item.cancelled = true;
                if (item.messageObject != null) {
                    item.messageObject.patataContinuousLoading = false;
                }
                if (item.runningTask != null) {
                    try {
                        item.runningTask.cancel();
                    } catch (Throwable ignore) {
                    }
                }
                fIt.remove();
            }
        }
    }

    public void cancelAllPendingTasks() {
        for (QueuedItem item : pendingQueue) {
            item.cancelled = true;
            if (item.messageObject != null) {
                item.messageObject.patataContinuousLoading = false;
            }
        }
        pendingQueue.clear();
        for (QueuedItem item : inFlightTasks.values()) {
            item.cancelled = true;
            if (item.messageObject != null) {
                item.messageObject.patataContinuousLoading = false;
            }
            if (item.runningTask != null) {
                try {
                    item.runningTask.cancel();
                } catch (Throwable ignore) {
                }
            }
        }
        inFlightTasks.clear();
    }

    public void clearAllActiveDialogs() {
        enabledDialogs.clear();
        cancelAllPendingTasks();
    }

    public static boolean isEligibleMessage(MessageObject msg) {
        if (msg == null || msg.messageOwner == null) {
            return false;
        }
        if (msg.isOut() && false) {
            // Permitimos traducir tanto mensajes entrantes como propios si tienen otro idioma
        }
        int type = msg.type;
        if (type != MessageObject.TYPE_TEXT
                && type != MessageObject.TYPE_PHOTO
                && type != MessageObject.TYPE_VIDEO
                && type != MessageObject.TYPE_GIF
                && type != MessageObject.TYPE_VOICE
                && type != MessageObject.TYPE_MUSIC
                && type != MessageObject.TYPE_FILE) {
            return false;
        }
        if (msg.isSponsored() || msg.messageOwner instanceof TLRPC.TL_messageService) {
            return false;
        }
        return !TextUtils.isEmpty(msg.messageOwner.message);
    }

    private static CharSequence getOriginalMessageText(MessageObject msg) {
        if (msg == null || msg.messageOwner == null) {
            return null;
        }
        return msg.messageOwner.message;
    }
}
