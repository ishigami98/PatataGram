package org.telegram.messenger.patatagram.deleted;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;

import androidx.collection.LongSparseArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.URLSpanNoUnderline;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gestor asíncrono del historial local de mensajes eliminados y su visualización en el chat en PatataGram.
 *
 * Garantías de privacidad y rendimiento:
 * - Solo actúa si el historial de mensajes eliminados o la visualización en el chat están activados.
 * - Utiliza exclusivamente la base de datos aislada de PatataGram ("patata_deleted_messages.db") sin alterar
 *   las filas de messages_v2 de Telegram, evitando desincronizaciones, agujeros de paginación o mensajes fantasma.
 * - Conserva una copia física deduplicada de los adjuntos multimedia en un directorio protegido ("patata_deleted_media")
 *   independiente de la caché volátil de Telegram.
 * - Ignora estrictamente mensajes salientes propios (out), mensajes de servicio, chats secretos,
 *   mensajes con autodestrucción/TTL, efímeros (ver una vez) y mensajes con protección noforwards.
 */
public final class PatataDeletedMessagesManager implements NotificationCenter.NotificationCenterDelegate {

    public static final String REVEAL_DELETED_URL_SCHEME = "patata://reveal_deleted_msg";
    public static final String LEGACY_REVEAL_DELETED_URL_SCHEME = "yulex://reveal_deleted_msg";
    public static final String HIDE_DELETED_URL_SCHEME = "patata://hide_deleted_msg";
    public static final String LEGACY_HIDE_DELETED_URL_SCHEME = "yulex://hide_deleted_msg";

    private static final String VAULT_DIR_NAME = "patata_deleted_media";
    private static final int MAX_SERIALIZED_MSG_BYTES = 256 * 1024;
    private static final long MAX_FALLBACK_DOWNLOAD_BYTES = 50L * 1024L * 1024L;

    public static boolean isRevealDeletedUrl(String url) {
        return REVEAL_DELETED_URL_SCHEME.equals(url) || LEGACY_REVEAL_DELETED_URL_SCHEME.equals(url);
    }

    public static boolean isHideDeletedUrl(String url) {
        return HIDE_DELETED_URL_SCHEME.equals(url) || LEGACY_HIDE_DELETED_URL_SCHEME.equals(url);
    }

    public interface EntriesCallback {
        void onLoaded(List<DeletedMessageEntry> entries);
    }

    public interface CountCallback {
        void onCount(int deletedCount);
    }

    public interface MediaPreservedListener {
        void onDeletedMediaUpdated(int accountSlot, long dialogId, int messageId);
    }

    private static final class ExtractedMediaInfo {
        final String mediaType;
        String mediaPath;
        String mediaThumbPath;
        final String mediaFileName;
        final String mediaMimeType;
        long mediaSize;
        final int mediaDuration;
        final int mediaWidth;
        final int mediaHeight;
        final byte[] mediaBlob;

        ExtractedMediaInfo(
                String mediaType,
                String mediaPath,
                String mediaThumbPath,
                String mediaFileName,
                String mediaMimeType,
                long mediaSize,
                int mediaDuration,
                int mediaWidth,
                int mediaHeight,
                byte[] mediaBlob
        ) {
            this.mediaType = mediaType != null ? mediaType : "";
            this.mediaPath = mediaPath != null ? mediaPath : "";
            this.mediaThumbPath = mediaThumbPath != null ? mediaThumbPath : "";
            this.mediaFileName = mediaFileName != null ? mediaFileName : "";
            this.mediaMimeType = mediaMimeType != null ? mediaMimeType : "";
            this.mediaSize = Math.max(0L, mediaSize);
            this.mediaDuration = Math.max(0, mediaDuration);
            this.mediaWidth = Math.max(0, mediaWidth);
            this.mediaHeight = Math.max(0, mediaHeight);
            this.mediaBlob = mediaBlob;
        }
    }

    private static final class PendingVaultDownload {
        final int accountSlot;
        final long dialogId;
        final int messageId;
        final TLRPC.Message message;
        final String vaultBaseName;
        final String vaultExtension;

        PendingVaultDownload(
                int accountSlot,
                long dialogId,
                int messageId,
                TLRPC.Message message,
                String vaultBaseName,
                String vaultExtension
        ) {
            this.accountSlot = accountSlot;
            this.dialogId = dialogId;
            this.messageId = messageId;
            this.message = message;
            this.vaultBaseName = vaultBaseName;
            this.vaultExtension = vaultExtension;
        }
    }

    private static volatile PatataDeletedMessagesManager instance;

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PatataDeletedMsgsDB");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    private volatile PatataDeletedMessagesDatabase database;
    private volatile File cachedVaultDir;

    private final Set<String> revealedMessageKeys = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ConcurrentHashMap<String, DeletedMessageEntry> cachedDeletedEntries = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> selfDeletedMessageKeys = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PendingVaultDownload> pendingDownloadsByFileName = new ConcurrentHashMap<>();
    private final Set<Integer> registeredObserverAccounts = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<MediaPreservedListener> mediaListeners = new CopyOnWriteArraySet<>();

    private PatataDeletedMessagesManager() {
    }

    public static PatataDeletedMessagesManager getInstance() {
        if (instance == null) {
            synchronized (PatataDeletedMessagesManager.class) {
                if (instance == null) {
                    instance = new PatataDeletedMessagesManager();
                }
            }
        }
        return instance;
    }

    public void addMediaPreservedListener(MediaPreservedListener listener) {
        if (listener != null) {
            mediaListeners.add(listener);
        }
    }

    public void removeMediaPreservedListener(MediaPreservedListener listener) {
        if (listener != null) {
            mediaListeners.remove(listener);
        }
    }

    private void notifyMediaListeners(int accountSlot, long dialogId, int messageId) {
        if (mediaListeners.isEmpty()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            for (MediaPreservedListener l : mediaListeners) {
                try {
                    l.onDeletedMediaUpdated(accountSlot, dialogId, messageId);
                } catch (Throwable ignore) {
                }
            }
        });
    }

    public static boolean isCaptureActive() {
        return PatataConfig.isDeletedMessagesLogEnabled() || PatataConfig.isShowDeletedMessagesInChatEnabled();
    }

    public void markMessagesDeletedBySelf(int accountSlot, long dialogId, List<Integer> messageIds) {
        if (!isCaptureActive() || messageIds == null || messageIds.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < messageIds.size(); i++) {
            Integer mid = messageIds.get(i);
            if (mid != null && mid != 0) {
                String key = buildKey(accountSlot, dialogId, mid);
                selfDeletedMessageKeys.put(key, now);
                DeletedMessageEntry existing = cachedDeletedEntries.get(key);
                if (existing != null) {
                    cachedDeletedEntries.put(key, new DeletedMessageEntry(
                            existing.rowId,
                            existing.accountSlot,
                            existing.accountUserId,
                            existing.dialogId,
                            existing.topicId,
                            existing.messageId,
                            existing.senderId,
                            existing.messageDate,
                            existing.capturedAtMs,
                            now,
                            true,
                            existing.isOut,
                            true,
                            existing.textContent,
                            existing.mediaType,
                            existing.mediaPath,
                            existing.mediaThumbPath,
                            existing.mediaFileName,
                            existing.mediaMimeType,
                            existing.mediaSize,
                            existing.mediaDuration,
                            existing.mediaWidth,
                            existing.mediaHeight,
                            existing.mediaBlob
                    ));
                }
            }
        }
        final List<Integer> copy = new ArrayList<>(messageIds);
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.markMessageIdsDeleted(accountSlot, dialogId, copy, true);
            }
        });
    }

    public boolean isDeletedBySelf(int accountSlot, long dialogId, int messageId) {
        if (messageId == 0) {
            return false;
        }
        String key = buildKey(accountSlot, dialogId, messageId);
        if (selfDeletedMessageKeys.containsKey(key)) {
            return true;
        }
        DeletedMessageEntry entry = cachedDeletedEntries.get(key);
        if (entry != null && entry.isSelfDeleted) {
            return true;
        }
        return false;
    }

    private PatataDeletedMessagesDatabase getDb() {
        if (database == null) {
            synchronized (this) {
                if (database == null && ApplicationLoader.applicationContext != null) {
                    database = new PatataDeletedMessagesDatabase(ApplicationLoader.applicationContext);
                }
            }
        }
        return database;
    }

    public File getMediaVaultDir() {
        if (cachedVaultDir != null && cachedVaultDir.exists() && cachedVaultDir.isDirectory()) {
            return cachedVaultDir;
        }
        synchronized (this) {
            if (ApplicationLoader.applicationContext == null) {
                return null;
            }
            File vault = null;
            try {
                File extDir = ApplicationLoader.applicationContext.getExternalFilesDir(null);
                if (extDir != null) {
                    File candidate = new File(extDir, VAULT_DIR_NAME);
                    if ((candidate.exists() || candidate.mkdirs()) && candidate.canWrite()) {
                        vault = candidate;
                    }
                }
            } catch (Throwable ignore) {
            }
            if (vault == null) {
                try {
                    File cacheSub = new File(new File(ApplicationLoader.applicationContext.getFilesDir(), "cache"), VAULT_DIR_NAME);
                    if ((cacheSub.exists() || cacheSub.mkdirs()) && cacheSub.canWrite()) {
                        vault = cacheSub;
                    }
                } catch (Throwable ignore) {
                }
            }
            if (vault != null) {
                try {
                    File nomedia = new File(vault, ".nomedia");
                    if (!nomedia.exists()) {
                        AndroidUtilities.createEmptyFile(nomedia);
                    }
                } catch (Throwable ignore) {
                }
                cachedVaultDir = vault;
            }
            return vault;
        }
    }

    private static String buildKey(int accountSlot, long dialogId, int messageId) {
        return accountSlot + "_" + dialogId + "_" + messageId;
    }

    private static String buildKey(MessageObject messageObject) {
        if (messageObject == null) {
            return "";
        }
        return buildKey(messageObject.currentAccount, messageObject.getDialogId(), messageObject.getId());
    }

    /**
     * Evalúa si un mensaje recibido cumple las reglas de compatibilidad y privacidad para su captura local.
     */
    public static boolean isMessageCompatibleForCapture(long dialogId, TLRPC.Message msg) {
        if (msg == null || msg instanceof TLRPC.TL_messageService || msg instanceof TLRPC.TL_messageEmpty) {
            return false;
        }
        // Excluir chats secretos
        if (DialogObject.isEncryptedDialog(dialogId)) {
            return false;
        }
        // Excluir mensajes con autodestrucción / TTL o efímeros
        if (msg.ttl > 0 || msg.ttl_period > 0 || MessageObject.isEphemeralAndNotWelcome(msg)) {
            return false;
        }
        if (msg.media != null && msg.media.ttl_seconds > 0) {
            return false;
        }
        // Excluir mensajes protegidos contra copia o reenvío
        if (msg.noforwards) {
            return false;
        }
        String text = msg.message != null ? msg.message.trim() : "";
        String media = describeMediaType(msg);
        return !text.isEmpty() || !media.isEmpty();
    }

    public static String describeMediaType(TLRPC.Message msg) {
        if (msg == null || msg.media == null || msg.media instanceof TLRPC.TL_messageMediaEmpty) {
            return "";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaPhoto) {
            return "photo";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaDocument) {
            TLRPC.Document doc = msg.media.document;
            if (doc != null) {
                if (MessageObject.isStickerDocument(doc) || MessageObject.isAnimatedStickerDocument(doc, true) || MessageObject.isVideoStickerDocument(doc) || MessageObject.isAnyKindOfStickerOrEmoji(doc)) {
                    return "sticker";
                }
                if (MessageObject.isVoiceDocument(doc)) {
                    return "voice";
                }
                if (MessageObject.isGifDocument(doc)) {
                    return "gif";
                }
                if (MessageObject.isRoundVideoDocument(doc) || MessageObject.isVideoDocument(doc)) {
                    return "video";
                }
                if (MessageObject.isMusicDocument(doc)) {
                    return "audio";
                }
            }
            return "document";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaWebPage) {
            return "webpage";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaPoll) {
            return "poll";
        }
        return "media";
    }

    public static String formatMediaBadge(String mediaType) {
        if (TextUtils.isEmpty(mediaType)) {
            return "";
        }
        switch (mediaType) {
            case "photo":
                return "📷 [" + LocaleController.getString(R.string.AttachPhoto) + "]";
            case "video":
                return "🎬 [" + LocaleController.getString(R.string.AttachVideo) + "]";
            case "gif":
                return "🎞️ [" + LocaleController.getString(R.string.AttachGif) + "]";
            case "voice":
                return "🎤 [" + LocaleController.getString(R.string.AttachAudio) + "]";
            case "audio":
                return "🎵 [" + LocaleController.getString(R.string.AttachMusic) + "]";
            case "sticker":
                return "🏷️ [" + LocaleController.getString(R.string.AttachSticker) + "]";
            case "poll":
                return "📊 [" + LocaleController.getString(R.string.Poll) + "]";
            case "document":
                return "📎 [" + LocaleController.getString(R.string.AttachDocument) + "]";
            default:
                return "";
        }
    }

    private static long extractSenderId(long dialogId, TLRPC.Message msg, long selfUserId) {
        if (msg == null) {
            return dialogId;
        }
        if (msg.from_id != null) {
            long peerId = DialogObject.getPeerDialogId(msg.from_id);
            if (peerId != 0) {
                return peerId;
            }
        }
        if (msg.out && selfUserId != 0) {
            return selfUserId;
        }
        return dialogId;
    }

    public static long extractTopicId(int currentAccount, long dialogId, TLRPC.Message message) {
        if (message == null) {
            return 0L;
        }
        try {
            TLRPC.Chat chat = dialogId < 0 ? MessagesController.getInstance(currentAccount).getChat(-dialogId) : null;
            TLRPC.User user = dialogId > 0 ? MessagesController.getInstance(currentAccount).getUser(dialogId) : null;
            int flags = 0;
            if (chat != null) {
                flags = ChatObject.isForum(chat) ? (flags | MessagesStorage.FORUM_TYPE_CHAT) : (flags & ~MessagesStorage.FORUM_TYPE_CHAT);
                flags = ChatObject.isMonoForum(chat) ? (flags | MessagesStorage.FORUM_TYPE_DIRECT) : (flags & ~MessagesStorage.FORUM_TYPE_DIRECT);
            }
            if (user != null) {
                flags = UserObject.isBotForum(user) ? (flags | MessagesStorage.FORUM_TYPE_BOT) : (flags & ~MessagesStorage.FORUM_TYPE_BOT);
            }
            long topicId = MessageObject.getTopicId(currentAccount, message, flags);
            if (topicId != 0) {
                return topicId;
            }
        } catch (Throwable ignore) {
        }
        if (message.reply_to != null && message.reply_to.forum_topic) {
            long tid = message.reply_to.reply_to_top_id != 0 ? message.reply_to.reply_to_top_id : message.reply_to.reply_to_msg_id;
            if (tid != 0) {
                return tid;
            }
        }
        return 0L;
    }

    private static byte[] serializeMessageSafe(TLRPC.Message msg) {
        if (msg == null) {
            return null;
        }
        NativeByteBuffer buffer = null;
        try {
            int size = msg.getObjectSize();
            if (size <= 0 || size > MAX_SERIALIZED_MSG_BYTES) {
                return null;
            }
            buffer = new NativeByteBuffer(size);
            msg.serializeToStream(buffer);
            int limit = buffer.limit();
            if (limit <= 0) {
                return null;
            }
            byte[] bytes = new byte[limit];
            buffer.position(0);
            buffer.buffer.get(bytes);
            return bytes;
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (buffer != null) {
                try {
                    buffer.reuse();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    public static TLRPC.Message deserializeMessageSafe(byte[] blob) {
        if (blob == null || blob.length == 0) {
            return null;
        }
        NativeByteBuffer buffer = null;
        try {
            buffer = new NativeByteBuffer(blob.length);
            buffer.writeBytes(blob);
            buffer.position(0);
            return TLRPC.Message.TLdeserialize(buffer, buffer.readInt32(false), false);
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (buffer != null) {
                try {
                    buffer.reuse();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private static String sanitizeExtension(String ext, String fallbackExt) {
        if (TextUtils.isEmpty(ext)) {
            return fallbackExt;
        }
        String clean = ext.trim().toLowerCase(Locale.ROOT);
        if (!clean.startsWith(".")) {
            clean = "." + clean;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clean.length() && sb.length() <= 10; i++) {
            char c = clean.charAt(i);
            if (c == '.' || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            }
        }
        return sb.length() > 1 ? sb.toString() : fallbackExt;
    }

    private static String resolveExtensionForDocument(TLRPC.Document doc, String mediaType, String fileName) {
        if (!TextUtils.isEmpty(fileName)) {
            int dot = fileName.lastIndexOf('.');
            if (dot >= 0 && dot < fileName.length() - 1) {
                return sanitizeExtension(fileName.substring(dot), ".bin");
            }
        }
        if (doc != null && !TextUtils.isEmpty(doc.mime_type)) {
            String mime = doc.mime_type.toLowerCase(Locale.ROOT);
            if (mime.contains("ogg") || mime.contains("opus")) {
                return ".ogg";
            }
            if (mime.contains("mpeg") || mime.contains("mp3")) {
                return ".mp3";
            }
            if (mime.contains("mp4")) {
                return "audio".equals(mediaType) ? ".m4a" : ".mp4";
            }
            if (mime.contains("webm")) {
                return ".webm";
            }
            if (mime.contains("webp")) {
                return ".webp";
            }
            if (mime.contains("gif")) {
                return ".gif";
            }
            if (mime.contains("png")) {
                return ".png";
            }
            if (mime.contains("jpeg") || mime.contains("jpg")) {
                return ".jpg";
            }
            if (mime.contains("pdf")) {
                return ".pdf";
            }
        }
        switch (mediaType) {
            case "voice":
                return ".ogg";
            case "audio":
                return ".mp3";
            case "video":
            case "gif":
                return ".mp4";
            case "sticker":
                return ".webp";
            case "photo":
                return ".jpg";
            default:
                return ".bin";
        }
    }

    private File copyToVaultDeduplicated(File srcFile, String vaultBaseName, String vaultExtension) {
        if (srcFile == null || !srcFile.exists() || !srcFile.isFile() || srcFile.length() <= 0) {
            return null;
        }
        File vaultDir = getMediaVaultDir();
        if (vaultDir == null) {
            return null;
        }
        String fileName = vaultBaseName + sanitizeExtension(vaultExtension, ".bin");
        File destFile = new File(vaultDir, fileName);
        try {
            if (destFile.exists() && destFile.isFile() && destFile.length() == srcFile.length() && destFile.length() > 0) {
                return destFile;
            }
            if (srcFile.getAbsolutePath().equals(destFile.getAbsolutePath())) {
                return destFile;
            }
            if (AndroidUtilities.copyFile(srcFile, destFile) && destFile.exists() && destFile.length() > 0) {
                return destFile;
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    private File saveThumbBytesToVault(byte[] thumbBytes, String vaultBaseName) {
        if (thumbBytes == null || thumbBytes.length == 0) {
            return null;
        }
        File vaultDir = getMediaVaultDir();
        if (vaultDir == null) {
            return null;
        }
        File thumbDest = new File(vaultDir, "thumb_" + vaultBaseName + ".jpg");
        if (thumbDest.exists() && thumbDest.isFile() && thumbDest.length() > 0) {
            return thumbDest;
        }
        Bitmap bitmap = null;
        FileOutputStream fos = null;
        try {
            bitmap = BitmapFactory.decodeByteArray(thumbBytes, 0, thumbBytes.length);
            if (bitmap == null) {
                bitmap = ImageLoader.getStrippedPhotoBitmap(thumbBytes, null);
            }
            if (bitmap != null) {
                fos = new FileOutputStream(thumbDest);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
                fos.flush();
                if (thumbDest.exists() && thumbDest.length() > 0) {
                    return thumbDest;
                }
            }
        } catch (Throwable ignore) {
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (Throwable ignore) {
                }
            }
        }
        return null;
    }

    private File findExistingFileForMessage(int accountSlot, TLRPC.Message msg) {
        if (msg == null) {
            return null;
        }
        try {
            if (!TextUtils.isEmpty(msg.attachPath)) {
                File f = new File(msg.attachPath);
                if (f.exists() && f.isFile() && f.length() > 0) {
                    return f;
                }
            }
            FileLoader loader = FileLoader.getInstance(accountSlot);
            try {
                File byMsg = loader.getPathToMessage(msg);
                if (byMsg != null && byMsg.exists() && byMsg.isFile() && byMsg.length() > 0) {
                    return byMsg;
                }
            } catch (Throwable ignore) {
            }
            if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null && msg.media.photo.sizes != null) {
                ArrayList<TLRPC.PhotoSize> sizes = msg.media.photo.sizes;
                try {
                    TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(sizes, AndroidUtilities.getPhotoSize(true), false, null, true);
                    if (best == null) {
                        best = FileLoader.getClosestPhotoSizeWithSize(sizes, AndroidUtilities.getPhotoSize());
                    }
                    if (best != null && !(best instanceof TLRPC.TL_photoStrippedSize) && !(best instanceof TLRPC.TL_photoPathSize) && best.location != null && !(best.location instanceof TLRPC.TL_fileLocationUnavailable)) {
                        File f1 = loader.getPathToAttach(best, false);
                        if (f1 != null && f1.exists() && f1.isFile() && f1.length() > 0) {
                            return f1;
                        }
                        File f2 = loader.getPathToAttach(best, true);
                        if (f2 != null && f2.exists() && f2.isFile() && f2.length() > 0) {
                            return f2;
                        }
                    }
                } catch (Throwable ignore) {
                }
                for (int i = sizes.size() - 1; i >= 0; i--) {
                    TLRPC.PhotoSize ps = sizes.get(i);
                    if (ps == null || ps instanceof TLRPC.TL_photoStrippedSize || ps instanceof TLRPC.TL_photoPathSize || ps.location == null || ps.location instanceof TLRPC.TL_fileLocationUnavailable) {
                        continue;
                    }
                    try {
                        File f1 = loader.getPathToAttach(ps, false);
                        if (f1 != null && f1.exists() && f1.isFile() && f1.length() > 0) {
                            return f1;
                        }
                        File f2 = loader.getPathToAttach(ps, true);
                        if (f2 != null && f2.exists() && f2.isFile() && f2.length() > 0) {
                            return f2;
                        }
                    } catch (Throwable ignore) {
                    }
                }
            } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
                TLRPC.Document doc = msg.media.document;
                String[] exts = new String[]{null, "webp", "tgs", "webm", "mp4", "mp3", "ogg"};
                for (String ext : exts) {
                    try {
                        File f1 = loader.getPathToAttach(doc, ext, false);
                        if (f1 != null && f1.exists() && f1.isFile() && f1.length() > 0) {
                            return f1;
                        }
                        File f2 = loader.getPathToAttach(doc, ext, true);
                        if (f2 != null && f2.exists() && f2.isFile() && f2.length() > 0) {
                            return f2;
                        }
                    } catch (Throwable ignore) {
                    }
                }
                if (!TextUtils.isEmpty(doc.localPath)) {
                    File lp = new File(doc.localPath);
                    if (lp.exists() && lp.isFile() && lp.length() > 0) {
                        return lp;
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    private String preserveThumbnailForMessage(int accountSlot, TLRPC.Message msg, String vaultBaseName) {
        if (msg == null || msg.media == null) {
            return "";
        }
        try {
            FileLoader loader = FileLoader.getInstance(accountSlot);
            ArrayList<TLRPC.PhotoSize> thumbs = null;
            if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null) {
                thumbs = msg.media.photo.sizes;
            } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
                thumbs = msg.media.document.thumbs;
            }
            if (thumbs != null && !thumbs.isEmpty()) {
                for (int i = 0; i < thumbs.size(); i++) {
                    TLRPC.PhotoSize ps = thumbs.get(i);
                    if (ps == null || ps instanceof TLRPC.TL_photoPathSize) {
                        continue;
                    }
                    if (!(ps instanceof TLRPC.TL_photoStrippedSize) && ps.location != null && !(ps.location instanceof TLRPC.TL_fileLocationUnavailable)) {
                        try {
                            File tf = loader.getPathToAttach(ps, true);
                            if (tf == null || !tf.exists() || tf.length() <= 0) {
                                tf = loader.getPathToAttach(ps, false);
                            }
                            if (tf != null && tf.exists() && tf.isFile() && tf.length() > 0) {
                                File copied = copyToVaultDeduplicated(tf, "thumb_" + vaultBaseName, ".jpg");
                                if (copied != null) {
                                    return copied.getAbsolutePath();
                                }
                            }
                        } catch (Throwable ignore) {
                        }
                    }
                    if (ps.bytes != null && ps.bytes.length > 0) {
                        File decoded = saveThumbBytesToVault(ps.bytes, vaultBaseName);
                        if (decoded != null) {
                            return decoded.getAbsolutePath();
                        }
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        return "";
    }

    private ExtractedMediaInfo extractAndPreserveMediaSync(
            int accountSlot,
            long dialogId,
            TLRPC.Message msg,
            boolean triggerDownloadIfMissing
    ) {
        String mediaType = describeMediaType(msg);
        if (TextUtils.isEmpty(mediaType)) {
            return new ExtractedMediaInfo("", "", "", "", "", 0L, 0, 0, 0, null);
        }
        byte[] mediaBlob = serializeMessageSafe(msg);
        if ("webpage".equals(mediaType) || "poll".equals(mediaType)) {
            return new ExtractedMediaInfo(mediaType, "", "", "", "", 0L, 0, 0, 0, mediaBlob);
        }

        String fileName = "";
        String mimeType = "";
        long size = 0L;
        int duration = 0;
        int width = 0;
        int height = 0;
        String vaultBaseName = "msg_" + accountSlot + "_" + Math.abs(dialogId) + "_" + msg.id;
        String vaultExt = ".bin";

        if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null) {
            TLRPC.Photo photo = msg.media.photo;
            if (photo.id != 0) {
                vaultBaseName = "photo_" + photo.dc_id + "_" + photo.id;
            }
            vaultExt = ".jpg";
            mimeType = "image/jpeg";
            fileName = "IMG_" + (photo.id != 0 ? photo.id : msg.id) + ".jpg";
            TLRPC.PhotoSize closest = FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize());
            if (closest != null) {
                width = closest.w;
                height = closest.h;
                size = closest.size;
            }
        } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
            TLRPC.Document doc = msg.media.document;
            if (doc.id != 0) {
                vaultBaseName = "doc_" + doc.dc_id + "_" + doc.id;
            }
            size = doc.size;
            mimeType = doc.mime_type != null ? doc.mime_type : "";
            String docName = FileLoader.getDocumentFileName(doc);
            if (!TextUtils.isEmpty(docName)) {
                fileName = docName;
            }
            if (doc.attributes != null) {
                for (int i = 0; i < doc.attributes.size(); i++) {
                    TLRPC.DocumentAttribute attr = doc.attributes.get(i);
                    if (attr instanceof TLRPC.TL_documentAttributeVideo) {
                        duration = (int) Math.round(attr.duration);
                        width = attr.w;
                        height = attr.h;
                    } else if (attr instanceof TLRPC.TL_documentAttributeAudio) {
                        duration = (int) Math.round(attr.duration);
                        if (TextUtils.isEmpty(fileName) && !attr.voice) {
                            String performer = attr.performer != null ? attr.performer.trim() : "";
                            String title = attr.title != null ? attr.title.trim() : "";
                            if (!performer.isEmpty() && !title.isEmpty()) {
                                fileName = performer + " - " + title;
                            } else if (!title.isEmpty()) {
                                fileName = title;
                            }
                        }
                    } else if (attr instanceof TLRPC.TL_documentAttributeImageSize) {
                        width = attr.w;
                        height = attr.h;
                    }
                }
            }
            vaultExt = resolveExtensionForDocument(doc, mediaType, fileName);
            if (TextUtils.isEmpty(fileName)) {
                fileName = mediaType + "_" + (doc.id != 0 ? doc.id : msg.id) + vaultExt;
            } else if (fileName.indexOf('.') < 0) {
                fileName = fileName + vaultExt;
            }
        }

        String preservedPath = "";
        File existingFile = findExistingFileForMessage(accountSlot, msg);
        if (existingFile != null) {
            File copied = copyToVaultDeduplicated(existingFile, vaultBaseName, vaultExt);
            if (copied != null) {
                preservedPath = copied.getAbsolutePath();
                if (copied.length() > 0) {
                    size = copied.length();
                }
            }
        }

        String preservedThumbPath = preserveThumbnailForMessage(accountSlot, msg, vaultBaseName);

        if (TextUtils.isEmpty(preservedPath) && triggerDownloadIfMissing) {
            scheduleFallbackMediaDownload(accountSlot, dialogId, msg.id, msg, vaultBaseName, vaultExt, size);
        }

        return new ExtractedMediaInfo(
                mediaType,
                preservedPath,
                preservedThumbPath,
                fileName,
                mimeType,
                size,
                duration,
                width,
                height,
                mediaBlob
        );
    }

    private void ensureFileObserverRegisteredOnUiThread(int accountSlot) {
        if (registeredObserverAccounts.add(accountSlot)) {
            NotificationCenter.getInstance(accountSlot).addObserver(this, NotificationCenter.fileLoaded);
            NotificationCenter.getInstance(accountSlot).addObserver(this, NotificationCenter.fileLoadFailed);
        }
    }

    private void scheduleFallbackMediaDownload(
            int accountSlot,
            long dialogId,
            int messageId,
            TLRPC.Message msg,
            String vaultBaseName,
            String vaultExt,
            long expectedSize
    ) {
        if (msg == null || msg.media == null || DialogObject.isEncryptedDialog(dialogId)) {
            return;
        }
        if (expectedSize > MAX_FALLBACK_DOWNLOAD_BYTES) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            try {
                ensureFileObserverRegisteredOnUiThread(accountSlot);
                FileLoader loader = FileLoader.getInstance(accountSlot);
                MessageObject msgObj = new MessageObject(accountSlot, msg, false, false);
                if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null) {
                    TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(msg.media.photo.sizes, AndroidUtilities.getPhotoSize());
                    if (best != null) {
                        String attachName = FileLoader.getAttachFileName(best);
                        if (!TextUtils.isEmpty(attachName)) {
                            pendingDownloadsByFileName.put(
                                    attachName,
                                    new PendingVaultDownload(accountSlot, dialogId, messageId, msg, vaultBaseName, vaultExt)
                            );
                            loader.loadFile(
                                    org.telegram.messenger.ImageLocation.getForPhoto(best, msg.media.photo),
                                    msgObj,
                                    "jpg",
                                    FileLoader.PRIORITY_NORMAL,
                                    0
                            );
                        }
                    }
                } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
                    TLRPC.Document doc = msg.media.document;
                    if (doc.size <= MAX_FALLBACK_DOWNLOAD_BYTES) {
                        String attachName = FileLoader.getAttachFileName(doc);
                        if (!TextUtils.isEmpty(attachName)) {
                            pendingDownloadsByFileName.put(
                                    attachName,
                                    new PendingVaultDownload(accountSlot, dialogId, messageId, msg, vaultBaseName, vaultExt)
                            );
                            loader.loadFile(doc, msgObj, FileLoader.PRIORITY_NORMAL, 0);
                        }
                    }
                }
            } catch (Throwable ignore) {
            }
        });
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (args == null || args.length == 0 || !(args[0] instanceof String)) {
            return;
        }
        final String fileName = (String) args[0];
        if (id == NotificationCenter.fileLoaded) {
            final PendingVaultDownload pending = pendingDownloadsByFileName.remove(fileName);
            if (pending == null) {
                return;
            }
            dbExecutor.execute(() -> {
                File downloaded = null;
                if (args.length > 1 && args[1] instanceof File) {
                    File f = (File) args[1];
                    if (f.exists() && f.isFile() && f.length() > 0) {
                        downloaded = f;
                    }
                }
                if (downloaded == null) {
                    downloaded = findExistingFileForMessage(pending.accountSlot, pending.message);
                }
                if (downloaded != null && downloaded.exists() && downloaded.length() > 0) {
                    File copied = copyToVaultDeduplicated(downloaded, pending.vaultBaseName, pending.vaultExtension);
                    String thumbPath = preserveThumbnailForMessage(pending.accountSlot, pending.message, pending.vaultBaseName);
                    if (copied != null) {
                        String vaultPath = copied.getAbsolutePath();
                        long actualSize = copied.length();
                        PatataDeletedMessagesDatabase db = getDb();
                        if (db != null) {
                            db.updateMediaPaths(
                                    pending.accountSlot,
                                    pending.dialogId,
                                    pending.messageId,
                                    vaultPath,
                                    thumbPath,
                                    actualSize
                            );
                        }
                        String key = buildKey(pending.accountSlot, pending.dialogId, pending.messageId);
                        DeletedMessageEntry cached = cachedDeletedEntries.get(key);
                        if (cached != null) {
                            cachedDeletedEntries.put(key, cached.withPreservedMedia(vaultPath, thumbPath, actualSize));
                        }
                        notifyMediaListeners(pending.accountSlot, pending.dialogId, pending.messageId);
                    }
                }
            });
        } else if (id == NotificationCenter.fileLoadFailed) {
            pendingDownloadsByFileName.remove(fileName);
        }
    }

    private void preserveFromStoredEntryIfNeeded(DeletedMessageEntry entry) {
        if (entry == null || !entry.hasMediaAttachment() || entry.hasPreservedFile()) {
            return;
        }
        if (entry.mediaBlob == null || entry.mediaBlob.length == 0) {
            return;
        }
        TLRPC.Message msg = deserializeMessageSafe(entry.mediaBlob);
        if (msg == null) {
            return;
        }
        ExtractedMediaInfo info = extractAndPreserveMediaSync(entry.accountSlot, entry.dialogId, msg, true);
        if (!TextUtils.isEmpty(info.mediaPath) || !TextUtils.isEmpty(info.mediaThumbPath)) {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.updateMediaPaths(
                        entry.accountSlot,
                        entry.dialogId,
                        entry.messageId,
                        info.mediaPath,
                        info.mediaThumbPath,
                        info.mediaSize
                );
            }
            String key = buildKey(entry.accountSlot, entry.dialogId, entry.messageId);
            cachedDeletedEntries.put(key, entry.withPreservedMedia(info.mediaPath, info.mediaThumbPath, info.mediaSize));
            notifyMediaListeners(entry.accountSlot, entry.dialogId, entry.messageId);
        }
    }

    /**
     * Reconstruye un MessageObject funcional (apuntando al archivo conservado en patata_deleted_media)
     * para permitir reproducción de audio/voz en MediaController, visualización en PhotoViewer o miniaturas.
     */
    public MessageObject reconstructMediaMessageObject(int accountSlot, DeletedMessageEntry entry) {
        if (entry == null) {
            return null;
        }
        try {
            TLRPC.Message tlMsg = deserializeMessageSafe(entry.mediaBlob);
            if (tlMsg == null) {
                tlMsg = new TLRPC.TL_message();
                tlMsg.id = entry.messageId;
                tlMsg.dialog_id = entry.dialogId;
                tlMsg.date = entry.messageDate;
                tlMsg.out = false;
                tlMsg.message = entry.textContent != null ? entry.textContent : "";
                tlMsg.peer_id = MessagesController.getInstance(accountSlot).getPeer(entry.dialogId);
                long senderId = entry.senderId != 0 ? entry.senderId : entry.dialogId;
                tlMsg.from_id = MessagesController.getInstance(accountSlot).getPeer(senderId);

                if ("photo".equals(entry.mediaType)) {
                    TLRPC.TL_messageMediaPhoto mediaPhoto = new TLRPC.TL_messageMediaPhoto();
                    mediaPhoto.flags |= 1;
                    mediaPhoto.photo = new TLRPC.TL_photo();
                    mediaPhoto.photo.id = entry.messageId;
                    TLRPC.TL_photoSize photoSize = new TLRPC.TL_photoSize();
                    photoSize.type = "x";
                    photoSize.w = entry.mediaWidth > 0 ? entry.mediaWidth : 800;
                    photoSize.h = entry.mediaHeight > 0 ? entry.mediaHeight : 800;
                    photoSize.size = (int) entry.mediaSize;
                    photoSize.location = new TLRPC.TL_fileLocationUnavailable();
                    mediaPhoto.photo.sizes.add(photoSize);
                    tlMsg.media = mediaPhoto;
                } else {
                    TLRPC.TL_messageMediaDocument mediaDoc = new TLRPC.TL_messageMediaDocument();
                    mediaDoc.flags |= 1;
                    TLRPC.TL_document doc = new TLRPC.TL_document();
                    doc.id = entry.messageId;
                    doc.size = entry.mediaSize;
                    doc.mime_type = !TextUtils.isEmpty(entry.mediaMimeType) ? entry.mediaMimeType : "application/octet-stream";
                    if (!TextUtils.isEmpty(entry.mediaFileName)) {
                        TLRPC.TL_documentAttributeFilename fn = new TLRPC.TL_documentAttributeFilename();
                        fn.file_name = entry.mediaFileName;
                        doc.attributes.add(fn);
                    }
                    if ("voice".equals(entry.mediaType) || "audio".equals(entry.mediaType)) {
                        TLRPC.TL_documentAttributeAudio audioAttr = new TLRPC.TL_documentAttributeAudio();
                        audioAttr.voice = "voice".equals(entry.mediaType);
                        audioAttr.duration = entry.mediaDuration;
                        if (!audioAttr.voice && !TextUtils.isEmpty(entry.mediaFileName)) {
                            audioAttr.title = entry.mediaFileName;
                        }
                        doc.attributes.add(audioAttr);
                    } else if ("video".equals(entry.mediaType) || "gif".equals(entry.mediaType)) {
                        TLRPC.TL_documentAttributeVideo videoAttr = new TLRPC.TL_documentAttributeVideo();
                        videoAttr.duration = entry.mediaDuration;
                        videoAttr.w = entry.mediaWidth > 0 ? entry.mediaWidth : 640;
                        videoAttr.h = entry.mediaHeight > 0 ? entry.mediaHeight : 480;
                        doc.attributes.add(videoAttr);
                        if ("gif".equals(entry.mediaType)) {
                            doc.attributes.add(new TLRPC.TL_documentAttributeAnimated());
                        }
                    } else if ("sticker".equals(entry.mediaType)) {
                        TLRPC.TL_documentAttributeSticker stickerAttr = new TLRPC.TL_documentAttributeSticker();
                        doc.attributes.add(stickerAttr);
                    }
                    mediaDoc.document = doc;
                    tlMsg.media = mediaDoc;
                }
            } else {
                if (tlMsg.id == 0) {
                    tlMsg.id = entry.messageId;
                }
                if (tlMsg.dialog_id == 0) {
                    tlMsg.dialog_id = entry.dialogId;
                }
            }
            if (entry.hasPreservedFile()) {
                tlMsg.attachPath = entry.mediaPath;
            }
            if (entry.topicId > 0 && tlMsg.reply_to == null) {
                tlMsg.reply_to = new TLRPC.TL_messageReplyHeader();
                tlMsg.reply_to.forum_topic = true;
                tlMsg.reply_to.reply_to_top_id = (int) entry.topicId;
                tlMsg.reply_to.reply_to_msg_id = (int) entry.topicId;
                tlMsg.flags |= 8;
            }
            tlMsg.grouped_id = 0;
            return new MessageObject(accountSlot, tlMsg, false, false);
        } catch (Throwable ignore) {
            return null;
        }
    }

    /**
     * Llamado desde MessagesStorage.putMessagesInternal cuando llegan o se sincronizan mensajes.
     */
    public void onMessagesReceived(int accountSlot, ArrayList<TLRPC.Message> messages) {
        if (!isCaptureActive() || messages == null || messages.isEmpty()) {
            return;
        }
        final long selfUserId = UserConfig.getInstance(accountSlot).getClientUserId();
        final int maxLimit = PatataConfig.getDeletedMessagesLimit();
        final List<DeletedMessageEntry> snapshots = new ArrayList<>();

        for (int i = 0; i < messages.size(); i++) {
            TLRPC.Message msg = messages.get(i);
            if (msg == null) {
                continue;
            }
            long did = msg.dialog_id;
            if (did == 0 && msg.peer_id != null) {
                did = MessageObject.getDialogId(msg);
            }
            if (did == 0 || !isMessageCompatibleForCapture(did, msg)) {
                continue;
            }
            long senderId = extractSenderId(did, msg, selfUserId);
            long topicId = extractTopicId(accountSlot, did, msg);
            ExtractedMediaInfo mediaInfo = extractAndPreserveMediaSync(accountSlot, did, msg, false);
            snapshots.add(new DeletedMessageEntry(
                    0L,
                    accountSlot,
                    selfUserId,
                    did,
                    topicId,
                    msg.id,
                    senderId,
                    msg.date,
                    System.currentTimeMillis(),
                    0L,
                    false,
                    msg.out,
                    msg.message,
                    mediaInfo.mediaType,
                    mediaInfo.mediaPath,
                    mediaInfo.mediaThumbPath,
                    mediaInfo.mediaFileName,
                    mediaInfo.mediaMimeType,
                    mediaInfo.mediaSize,
                    mediaInfo.mediaDuration,
                    mediaInfo.mediaWidth,
                    mediaInfo.mediaHeight,
                    mediaInfo.mediaBlob
            ));
        }

        if (snapshots.isEmpty()) {
            return;
        }

        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db == null) {
                return;
            }
            for (int i = 0; i < snapshots.size(); i++) {
                DeletedMessageEntry e = snapshots.get(i);
                db.upsertCapturedMessage(
                        e.accountSlot,
                        e.accountUserId,
                        e.dialogId,
                        e.topicId,
                        e.messageId,
                        e.senderId,
                        e.messageDate,
                        e.isOut,
                        e.textContent,
                        e.mediaType,
                        e.mediaPath,
                        e.mediaThumbPath,
                        e.mediaFileName,
                        e.mediaMimeType,
                        e.mediaSize,
                        e.mediaDuration,
                        e.mediaWidth,
                        e.mediaHeight,
                        e.mediaBlob,
                        false,
                        maxLimit
                );
            }
        });
    }

    /**
     * Llamado desde MessagesStorage.markMessagesAsDeletedInternal justo antes de eliminar filas de messages_v2.
     */
    public void onMessageBeingDeletedFromStorage(
            int accountSlot,
            long selfUserId,
            long dialogId,
            int messageId,
            TLRPC.Message deserializedMessage
    ) {
        if (!isCaptureActive()) {
            return;
        }
        final int maxLimit = PatataConfig.getDeletedMessagesLimit();
        if (deserializedMessage != null && isMessageCompatibleForCapture(dialogId, deserializedMessage)) {
            final long senderId = extractSenderId(dialogId, deserializedMessage, selfUserId);
            final long topicId = extractTopicId(accountSlot, dialogId, deserializedMessage);
            final int msgDate = deserializedMessage.date;
            final boolean isOut = deserializedMessage.out;
            final boolean isSelf = isDeletedBySelf(accountSlot, dialogId, messageId);
            final String text = deserializedMessage.message;
            // Copiar síncronamente el archivo local antes de que MessagesStorage limpie la caché
            final ExtractedMediaInfo mediaInfo = extractAndPreserveMediaSync(accountSlot, dialogId, deserializedMessage, true);
            long now = System.currentTimeMillis();
            DeletedMessageEntry entry = new DeletedMessageEntry(
                    0L,
                    accountSlot,
                    selfUserId,
                    dialogId,
                    topicId,
                    messageId,
                    senderId,
                    msgDate,
                    now,
                    now,
                    true,
                    isOut,
                    isSelf,
                    text,
                    mediaInfo.mediaType,
                    mediaInfo.mediaPath,
                    mediaInfo.mediaThumbPath,
                    mediaInfo.mediaFileName,
                    mediaInfo.mediaMimeType,
                    mediaInfo.mediaSize,
                    mediaInfo.mediaDuration,
                    mediaInfo.mediaWidth,
                    mediaInfo.mediaHeight,
                    mediaInfo.mediaBlob
            );
            cachedDeletedEntries.put(buildKey(accountSlot, dialogId, messageId), entry);
            dbExecutor.execute(() -> {
                PatataDeletedMessagesDatabase db = getDb();
                if (db != null) {
                    db.upsertCapturedMessage(
                            accountSlot,
                            selfUserId,
                            dialogId,
                            topicId,
                            messageId,
                            senderId,
                            msgDate,
                            isOut,
                            isSelf,
                            text,
                            mediaInfo.mediaType,
                            mediaInfo.mediaPath,
                            mediaInfo.mediaThumbPath,
                            mediaInfo.mediaFileName,
                            mediaInfo.mediaMimeType,
                            mediaInfo.mediaSize,
                            mediaInfo.mediaDuration,
                            mediaInfo.mediaWidth,
                            mediaInfo.mediaHeight,
                            mediaInfo.mediaBlob,
                            true,
                            maxLimit
                    );
                }
            });
        } else if (deserializedMessage == null) {
            final List<Integer> singleId = new ArrayList<>(1);
            singleId.add(messageId);
            dbExecutor.execute(() -> {
                PatataDeletedMessagesDatabase db = getDb();
                if (db != null) {
                    db.markMessageIdsDeleted(accountSlot, dialogId, singleId);
                    DeletedMessageEntry updated = db.queryEntry(accountSlot, dialogId, messageId);
                    if (updated != null && updated.isDeleted) {
                        preserveFromStoredEntryIfNeeded(updated);
                        DeletedMessageEntry refreshed = db.queryEntry(accountSlot, dialogId, messageId);
                        cachedDeletedEntries.put(buildKey(accountSlot, dialogId, messageId), refreshed != null ? refreshed : updated);
                    }
                }
            });
        }
    }

    /**
     * Llamado como respaldo adicional con los IDs agrupados por diálogo al procesar borrados.
     */
    public void onMessagesDeletedByDialogMap(
            int accountSlot,
            LongSparseArray<ArrayList<Integer>> messagesByDialogs
    ) {
        if (!isCaptureActive() || messagesByDialogs == null || messagesByDialogs.size() == 0) {
            return;
        }
        final int count = messagesByDialogs.size();
        final long[] dialogIds = new long[count];
        final List<List<Integer>> idLists = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            dialogIds[i] = messagesByDialogs.keyAt(i);
            ArrayList<Integer> src = messagesByDialogs.valueAt(i);
            idLists.add(src != null ? new ArrayList<>(src) : new ArrayList<>());
        }

        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db == null) {
                return;
            }
            for (int i = 0; i < count; i++) {
                long did = dialogIds[i];
                List<Integer> ids = idLists.get(i);
                if (!DialogObject.isEncryptedDialog(did) && !ids.isEmpty()) {
                    db.markMessageIdsDeleted(accountSlot, did, ids);
                    for (int j = 0; j < ids.size(); j++) {
                        Integer mid = ids.get(j);
                        if (mid != null && mid != 0) {
                            DeletedMessageEntry entry = db.queryEntry(accountSlot, did, mid);
                            if (entry != null && entry.isDeleted) {
                                preserveFromStoredEntryIfNeeded(entry);
                            }
                        }
                    }
                }
            }
        });
    }

    /**
     * Marca directamente por IDs de mensaje cualquier entrada previamente capturada por onMessagesReceived.
     */
    public void onRawMessageIdsDeleted(
            int accountSlot,
            long dialogId,
            List<Integer> messageIds
    ) {
        if (!isCaptureActive() || messageIds == null || messageIds.isEmpty()) {
            return;
        }
        if (dialogId != 0 && DialogObject.isEncryptedDialog(dialogId)) {
            return;
        }
        final List<Integer> copy = new ArrayList<>(messageIds);
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.markMessageIdsDeleted(accountSlot, dialogId, copy);
                for (int i = 0; i < copy.size(); i++) {
                    Integer mid = copy.get(i);
                    if (mid != null && mid != 0) {
                        DeletedMessageEntry entry = db.queryEntry(accountSlot, dialogId, mid);
                        if (entry != null && entry.isDeleted) {
                            preserveFromStoredEntryIfNeeded(entry);
                        }
                    }
                }
            }
        });
    }

    /**
     * Determina si un MessageObject que está a punto de ser eliminado en vivo en ChatActivity
     * debe conservarse como burbuja de mensaje eliminado en su posición original.
     */
    public boolean shouldPreserveInChatOnDelete(int accountSlot, long dialogId, MessageObject obj, boolean sent) {
        if (!PatataConfig.isShowDeletedMessagesInChatEnabled()) {
            return false;
        }
        if (sent || obj == null || obj.messageOwner == null) {
            return false;
        }
        if (obj.isSponsored() || obj.scheduled) {
            return false;
        }
        if (obj.isPatataDeletedMessage) {
            return true;
        }
        if (!isMessageCompatibleForCapture(dialogId, obj.messageOwner)) {
            return false;
        }

        // Capturar siempre el mensaje en caché y base de datos local antes de decidir visualización
        onMessageDeletedInChat(accountSlot, dialogId, obj);

        boolean isSelf = isDeletedBySelf(accountSlot, dialogId, obj.getId());
        if (isSelf) {
            return PatataConfig.isKeepSelfDeletedInChatEnabled();
        }
        return true;
    }

    /**
     * Registra en memoria y base de datos un mensaje eliminado mientras ChatActivity está abierto,
     * devolviendo su DeletedMessageEntry para transformarlo en burbuja eliminada en tiempo real.
     */
    public DeletedMessageEntry onMessageDeletedInChat(int accountSlot, long dialogId, MessageObject obj) {
        if (obj == null || obj.messageOwner == null) {
            return null;
        }
        String key = buildKey(accountSlot, dialogId, obj.getId());
        DeletedMessageEntry existing = cachedDeletedEntries.get(key);
        if (existing != null && existing.hasPreservedFile()) {
            return existing;
        }
        long selfUserId = UserConfig.getInstance(accountSlot).getClientUserId();
        long senderId = extractSenderId(dialogId, obj.messageOwner, selfUserId);
        long topicId = obj.getTopicId();
        if (topicId == 0 && obj.messageOwner != null) {
            topicId = extractTopicId(accountSlot, dialogId, obj.messageOwner);
        }
        int msgDate = obj.messageOwner.date;
        String text = obj.patataOriginalDeletedText != null
                ? obj.patataOriginalDeletedText
                : (obj.messageOwner.message != null ? obj.messageOwner.message : "");
        ExtractedMediaInfo mediaInfo = extractAndPreserveMediaSync(accountSlot, dialogId, obj.messageOwner, true);
        String media = obj.patataOriginalDeletedMediaType != null && !obj.patataOriginalDeletedMediaType.isEmpty()
                ? obj.patataOriginalDeletedMediaType
                : mediaInfo.mediaType;
        long now = System.currentTimeMillis();
        boolean isOut = obj.isOut() || obj.isOutOwner();
        boolean isSelf = isDeletedBySelf(accountSlot, dialogId, obj.getId());
        final DeletedMessageEntry entry = new DeletedMessageEntry(
                0L,
                accountSlot,
                selfUserId,
                dialogId,
                topicId,
                obj.getId(),
                senderId,
                msgDate,
                now,
                now,
                true,
                isOut,
                isSelf,
                text,
                media,
                mediaInfo.mediaPath,
                mediaInfo.mediaThumbPath,
                mediaInfo.mediaFileName,
                mediaInfo.mediaMimeType,
                mediaInfo.mediaSize,
                mediaInfo.mediaDuration,
                mediaInfo.mediaWidth,
                mediaInfo.mediaHeight,
                mediaInfo.mediaBlob
        );
        cachedDeletedEntries.put(key, entry);
        final int maxLimit = PatataConfig.getDeletedMessagesLimit();
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.upsertCapturedMessage(
                        accountSlot,
                        selfUserId,
                        dialogId,
                        entry.topicId,
                        entry.messageId,
                        entry.senderId,
                        entry.messageDate,
                        isOut,
                        isSelf,
                        entry.textContent,
                        entry.mediaType,
                        entry.mediaPath,
                        entry.mediaThumbPath,
                        entry.mediaFileName,
                        entry.mediaMimeType,
                        entry.mediaSize,
                        entry.mediaDuration,
                        entry.mediaWidth,
                        entry.mediaHeight,
                        entry.mediaBlob,
                        true,
                        maxLimit
                );
            }
        });
        return entry;
    }

    public boolean isMessageRevealed(MessageObject messageObject) {
        if (messageObject == null) {
            return false;
        }
        return revealedMessageKeys.contains(buildKey(messageObject));
    }

    public void revealMessage(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        revealedMessageKeys.add(buildKey(messageObject));
    }

    public void hideMessage(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        revealedMessageKeys.remove(buildKey(messageObject));
    }

    public void toggleMessageReveal(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        String key = buildKey(messageObject);
        if (revealedMessageKeys.contains(key)) {
            revealedMessageKeys.remove(key);
        } else {
            revealedMessageKeys.add(key);
        }
    }

    public void clearRevealedMessages() {
        revealedMessageKeys.clear();
    }

    public interface PermanentDeleteCallback {
        void onComplete(boolean success);
    }

    public boolean hasPreservedEntry(int accountSlot, long dialogId, int messageId) {
        if (dialogId == 0 || messageId == 0) {
            return false;
        }
        String key = buildKey(accountSlot, dialogId, messageId);
        if (cachedDeletedEntries.containsKey(key)) {
            return true;
        }
        PatataDeletedMessagesDatabase db = getDb();
        return db != null && db.queryEntry(accountSlot, dialogId, messageId) != null;
    }

    public void permanentlyDeleteMessages(
            int accountSlot,
            long dialogId,
            List<Integer> messageIds,
            PermanentDeleteCallback callback
    ) {
        if (dialogId == 0 || messageIds == null || messageIds.isEmpty()) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onComplete(false));
            }
            return;
        }
        final List<Integer> idsCopy = new ArrayList<>(messageIds);
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            boolean ok = db != null && db.deleteEntriesByMessageIds(accountSlot, dialogId, idsCopy);
            if (ok) {
                for (int i = 0; i < idsCopy.size(); i++) {
                    Integer mid = idsCopy.get(i);
                    if (mid != null && mid != 0) {
                        String key = buildKey(accountSlot, dialogId, mid);
                        cachedDeletedEntries.remove(key);
                        selfDeletedMessageKeys.remove(key);
                        revealedMessageKeys.remove(key);
                    }
                }
            }
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onComplete(ok));
            }
        });
    }

    public CharSequence buildDeletedMessageCharSequence(MessageObject messageObject) {
        String origText = messageObject != null && messageObject.patataOriginalDeletedText != null
                ? messageObject.patataOriginalDeletedText.trim()
                : "";
        String mediaBadge = "";
        if (messageObject != null && messageObject.shouldFallbackPatataDeletedMediaToText()) {
            mediaBadge = formatMediaBadge(messageObject.patataOriginalDeletedMediaType);
        }
        StringBuilder bodyBuilder = new StringBuilder();
        if (!TextUtils.isEmpty(mediaBadge)) {
            bodyBuilder.append(mediaBadge);
            if (!TextUtils.isEmpty(origText)) {
                bodyBuilder.append("\n");
            }
        }
        if (!TextUtils.isEmpty(origText)) {
            bodyBuilder.append(origText);
        }
        return bodyBuilder.toString();
    }

    /**
     * Consulta los mensajes eliminados guardados para un diálogo específico en la cuenta indicada.
     */
    public List<DeletedMessageEntry> getDeletedEntriesForDialogSync(int accountSlot, long dialogId) {
        return getDeletedEntriesForDialogSync(accountSlot, dialogId, 0L, false, 1, Integer.MAX_VALUE, PatataConfig.getDeletedMessagesLimit());
    }

    public List<DeletedMessageEntry> getDeletedEntriesForDialogSync(
            int accountSlot,
            long dialogId,
            int minMessageId,
            int maxMessageId,
            int limit
    ) {
        return getDeletedEntriesForDialogSync(accountSlot, dialogId, 0L, false, minMessageId, maxMessageId, limit);
    }

    public List<DeletedMessageEntry> getDeletedEntriesForDialogSync(
            int accountSlot,
            long dialogId,
            long topicId,
            int minMessageId,
            int maxMessageId,
            int limit
    ) {
        return getDeletedEntriesForDialogSync(accountSlot, dialogId, topicId, topicId != 0, minMessageId, maxMessageId, limit);
    }

    public List<DeletedMessageEntry> getDeletedEntriesForDialogSync(
            int accountSlot,
            long dialogId,
            long topicId,
            boolean isTopicFilterActive,
            int minMessageId,
            int maxMessageId,
            int limit
    ) {
        if (!PatataConfig.isShowDeletedMessagesInChatEnabled() || dialogId == 0 || DialogObject.isEncryptedDialog(dialogId)) {
            return Collections.emptyList();
        }
        PatataDeletedMessagesDatabase db = getDb();
        if (db == null) {
            return Collections.emptyList();
        }
        long selfUserId = UserConfig.getInstance(accountSlot).getClientUserId();
        int queryLimit = Math.max(limit, PatataConfig.getDeletedMessagesLimit());
        List<DeletedMessageEntry> list = db.queryDeletedEntriesForDialog(
                accountSlot,
                selfUserId,
                dialogId,
                topicId,
                isTopicFilterActive,
                queryLimit
        );
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<DeletedMessageEntry> filtered = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            DeletedMessageEntry e = list.get(i);
            if (e == null) {
                continue;
            }
            if (isTopicFilterActive && e.topicId != topicId) {
                continue;
            }
            cachedDeletedEntries.put(buildKey(accountSlot, dialogId, e.messageId), e);
            if (e.hasMediaAttachment() && !e.hasPreservedFile()) {
                final DeletedMessageEntry entryToPreserve = e;
                dbExecutor.execute(() -> preserveFromStoredEntryIfNeeded(entryToPreserve));
            }
            if (e.messageId >= minMessageId && e.messageId <= maxMessageId) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    /**
     * Construye un MessageObject seguro y autónomo a partir de un DeletedMessageEntry
     * para reinsertarlo visualmente en su posición original dentro de ChatActivity.
     */
    public MessageObject createDeletedMessageObject(int accountSlot, DeletedMessageEntry entry) {
        if (entry == null || entry.dialogId == 0 || entry.messageId == 0) {
            return null;
        }
        if (entry.isSelfDeleted && !PatataConfig.isKeepSelfDeletedInChatEnabled()) {
            return null;
        }
        if (entry.hasMediaAttachment() && !entry.hasPreservedFile()) {
            preserveFromStoredEntryIfNeeded(entry);
        }
        if (entry.hasMediaAttachment()) {
            MessageObject mediaObj = reconstructMediaMessageObject(accountSlot, entry);
            if (mediaObj != null) {
                mediaObj.applyPatataDeletedState(entry);
                return mediaObj;
            }
        }
        TLRPC.TL_message tlMsg = new TLRPC.TL_message();
        tlMsg.id = entry.messageId;
        tlMsg.dialog_id = entry.dialogId;
        tlMsg.date = entry.messageDate;
        tlMsg.out = entry.isOut;
        tlMsg.unread = false;
        tlMsg.flags = 256;
        tlMsg.peer_id = MessagesController.getInstance(accountSlot).getPeer(entry.dialogId);
        long senderId = entry.senderId != 0 ? entry.senderId : entry.dialogId;
        tlMsg.from_id = MessagesController.getInstance(accountSlot).getPeer(senderId);
        tlMsg.message = entry.textContent != null ? entry.textContent : "";
        tlMsg.media = new TLRPC.TL_messageMediaEmpty();

        if (entry.topicId > 0) {
            tlMsg.reply_to = new TLRPC.TL_messageReplyHeader();
            tlMsg.reply_to.forum_topic = true;
            tlMsg.reply_to.reply_to_top_id = (int) entry.topicId;
            tlMsg.reply_to.reply_to_msg_id = (int) entry.topicId;
            tlMsg.flags |= 8;
        }

        MessageObject msgObj = new MessageObject(accountSlot, tlMsg, false, false);
        msgObj.applyPatataDeletedState(entry);
        return msgObj;
    }

    public void pruneToCurrentLimit(int accountSlot, Runnable onComplete) {
        final int limit = PatataConfig.getDeletedMessagesLimit();
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.pruneAccountToLimit(accountSlot, limit);
            }
            if (onComplete != null) {
                AndroidUtilities.runOnUIThread(onComplete);
            }
        });
    }

    public void loadEntries(int accountSlot, boolean onlyConfirmedDeleted, EntriesCallback callback) {
        final int limit = PatataConfig.getDeletedMessagesLimit();
        final long selfUserId = UserConfig.getInstance(accountSlot).getClientUserId();
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            final List<DeletedMessageEntry> entries = db != null
                    ? db.queryEntries(accountSlot, selfUserId, onlyConfirmedDeleted, limit)
                    : new ArrayList<>();
            if (entries != null) {
                for (int i = 0; i < entries.size(); i++) {
                    DeletedMessageEntry e = entries.get(i);
                    if (e != null && e.hasMediaAttachment() && !e.hasPreservedFile()) {
                        preserveFromStoredEntryIfNeeded(e);
                    }
                }
            }
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onLoaded(entries));
            }
        });
    }

    public void getDeletedCount(int accountSlot, CountCallback callback) {
        final long selfUserId = UserConfig.getInstance(accountSlot).getClientUserId();
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            final int count = db != null ? db.getConfirmedDeletedCount(accountSlot, selfUserId) : 0;
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onCount(count));
            }
        });
    }

    public void deleteEntry(int accountSlot, long rowId, Runnable onComplete) {
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.deleteEntryById(accountSlot, rowId);
            }
            if (onComplete != null) {
                AndroidUtilities.runOnUIThread(onComplete);
            }
        });
    }

    public void clearAllHistory(int accountSlot, Runnable onComplete) {
        cachedDeletedEntries.clear();
        revealedMessageKeys.clear();
        dbExecutor.execute(() -> {
            PatataDeletedMessagesDatabase db = getDb();
            if (db != null) {
                db.clearAccountHistory(accountSlot);
            }
            if (onComplete != null) {
                AndroidUtilities.runOnUIThread(onComplete);
            }
        });
    }
}
