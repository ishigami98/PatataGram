package org.telegram.messenger.patatagram.deleted;

import android.text.TextUtils;

import java.io.File;

/**
 * Modelo de datos inmutable para un registro local de mensaje capturado/eliminado en PatataGram.
 */
public final class DeletedMessageEntry {

    public final long rowId;
    public final int accountSlot;
    public final long accountUserId;
    public final long dialogId;
    public final long topicId;
    public final int messageId;
    public final long senderId;
    public final int messageDate;
    public final long capturedAtMs;
    public final long deletedAtMs;
    public final boolean isDeleted;
    public final boolean isOut;
    public final boolean isSelfDeleted;
    public final String textContent;
    public final String mediaType;
    public final String mediaPath;
    public final String mediaThumbPath;
    public final String mediaFileName;
    public final String mediaMimeType;
    public final long mediaSize;
    public final int mediaDuration;
    public final int mediaWidth;
    public final int mediaHeight;
    public final byte[] mediaBlob;

    public DeletedMessageEntry(
            long rowId,
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
            long capturedAtMs,
            long deletedAtMs,
            boolean isDeleted,
            boolean isOut,
            boolean isSelfDeleted,
            String textContent,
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
        this.rowId = rowId;
        this.accountSlot = accountSlot;
        this.accountUserId = accountUserId;
        this.dialogId = dialogId;
        this.topicId = topicId;
        this.messageId = messageId;
        this.senderId = senderId;
        this.messageDate = messageDate;
        this.capturedAtMs = capturedAtMs;
        this.deletedAtMs = deletedAtMs;
        this.isDeleted = isDeleted;
        this.isOut = isOut;
        this.isSelfDeleted = isSelfDeleted;
        this.textContent = textContent != null ? textContent : "";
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

    public DeletedMessageEntry(
            long rowId,
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
            long capturedAtMs,
            long deletedAtMs,
            boolean isDeleted,
            boolean isOut,
            String textContent,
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
        this(
                rowId,
                accountSlot,
                accountUserId,
                dialogId,
                topicId,
                messageId,
                senderId,
                messageDate,
                capturedAtMs,
                deletedAtMs,
                isDeleted,
                isOut,
                false,
                textContent,
                mediaType,
                mediaPath,
                mediaThumbPath,
                mediaFileName,
                mediaMimeType,
                mediaSize,
                mediaDuration,
                mediaWidth,
                mediaHeight,
                mediaBlob
        );
    }

    public DeletedMessageEntry(
            long rowId,
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
            long capturedAtMs,
            long deletedAtMs,
            boolean isDeleted,
            boolean isOut,
            String textContent,
            String mediaType
    ) {
        this(
                rowId,
                accountSlot,
                accountUserId,
                dialogId,
                topicId,
                messageId,
                senderId,
                messageDate,
                capturedAtMs,
                deletedAtMs,
                isDeleted,
                isOut,
                textContent,
                mediaType,
                "",
                "",
                "",
                "",
                0L,
                0,
                0,
                0,
                null
        );
    }

    public DeletedMessageEntry(
            long rowId,
            int accountSlot,
            long accountUserId,
            long dialogId,
            int messageId,
            long senderId,
            int messageDate,
            long capturedAtMs,
            long deletedAtMs,
            boolean isDeleted,
            boolean isOut,
            String textContent,
            String mediaType
    ) {
        this(
                rowId,
                accountSlot,
                accountUserId,
                dialogId,
                0L,
                messageId,
                senderId,
                messageDate,
                capturedAtMs,
                deletedAtMs,
                isDeleted,
                isOut,
                textContent,
                mediaType
        );
    }

    public boolean hasMediaAttachment() {
        return !TextUtils.isEmpty(mediaType)
                && !"webpage".equals(mediaType)
                && !"poll".equals(mediaType);
    }

    public boolean hasPreservedFile() {
        if (TextUtils.isEmpty(mediaPath)) {
            return false;
        }
        try {
            File f = new File(mediaPath);
            return f.exists() && f.isFile() && f.length() > 0;
        } catch (Throwable ignore) {
            return false;
        }
    }

    public boolean hasPreservedThumb() {
        if (TextUtils.isEmpty(mediaThumbPath)) {
            return false;
        }
        try {
            File f = new File(mediaThumbPath);
            return f.exists() && f.isFile() && f.length() > 0;
        } catch (Throwable ignore) {
            return false;
        }
    }

    public DeletedMessageEntry withPreservedMedia(String newMediaPath, String newThumbPath, long newSize) {
        return new DeletedMessageEntry(
                rowId,
                accountSlot,
                accountUserId,
                dialogId,
                topicId,
                messageId,
                senderId,
                messageDate,
                capturedAtMs,
                deletedAtMs,
                isDeleted,
                isOut,
                isSelfDeleted,
                textContent,
                mediaType,
                !TextUtils.isEmpty(newMediaPath) ? newMediaPath : mediaPath,
                !TextUtils.isEmpty(newThumbPath) ? newThumbPath : mediaThumbPath,
                mediaFileName,
                mediaMimeType,
                newSize > 0 ? newSize : mediaSize,
                mediaDuration,
                mediaWidth,
                mediaHeight,
                mediaBlob
        );
    }
}
