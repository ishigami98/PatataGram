package org.telegram.messenger.patatagram.deleted;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import org.telegram.messenger.patatagram.PatataConfig;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Base de datos SQLite aislada ("patata_deleted_messages.db") para el registro local
 * de mensajes eliminados en PatataGram.
 *
 * Diseño:
 * - No modifica ni interfiere con la base de datos interna de Telegram ("cache4.db").
 * - Migra automáticamente y de forma transaccional los registros previos de "yulex_deleted_messages.db".
 * - Migra de forma aditiva (ALTER TABLE) las columnas de metadatos y rutas de archivos multimedia (v3)
 *   conservando todos los registros previos sin pérdida de datos.
 * - Aísla los registros por cuenta (account_slot y account_user_id).
 * - Aísla los mensajes por diálogo (dialog_id) y tema de foro (topic_id).
 * - Evita duplicados mediante índice único (account_slot, dialog_id, message_id).
 * - Aplica poda automática según el límite máximo configurado en PatataConfig y limpia archivos
 *   huérfanos únicamente cuando ningún otro registro hace referencia a la misma ruta física.
 */
public final class PatataDeletedMessagesDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "patata_deleted_messages.db";
    private static final String LEGACY_DB_NAME = "yulex_deleted_messages.db";
    private static final int DB_VERSION = 3;

    private static final String TABLE_MESSAGES = "patata_deleted_messages";
    private static final String LEGACY_TABLE_MESSAGES = "yulex_deleted_messages";

    private static final String SELECT_COLUMNS =
            "id, account_slot, account_user_id, dialog_id, topic_id, message_id, sender_id, "
                    + "message_date, captured_at, deleted_at, is_deleted, is_out, text_content, media_type, "
                    + "media_path, media_thumb_path, media_file_name, media_mime_type, "
                    + "media_size, media_duration, media_width, media_height, media_blob, is_self_deleted";

    private final Context appContext;

    public PatataDeletedMessagesDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context != null ? context.getApplicationContext() : null;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_MESSAGES + " ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "account_slot INTEGER NOT NULL, "
                        + "account_user_id INTEGER NOT NULL, "
                        + "dialog_id INTEGER NOT NULL, "
                        + "topic_id INTEGER NOT NULL DEFAULT 0, "
                        + "message_id INTEGER NOT NULL, "
                        + "sender_id INTEGER NOT NULL, "
                        + "message_date INTEGER NOT NULL, "
                        + "captured_at INTEGER NOT NULL, "
                        + "deleted_at INTEGER NOT NULL DEFAULT 0, "
                        + "is_deleted INTEGER NOT NULL DEFAULT 0, "
                        + "is_out INTEGER NOT NULL DEFAULT 0, "
                        + "is_self_deleted INTEGER NOT NULL DEFAULT 0, "
                        + "text_content TEXT NOT NULL, "
                        + "media_type TEXT NOT NULL DEFAULT '', "
                        + "media_path TEXT NOT NULL DEFAULT '', "
                        + "media_thumb_path TEXT NOT NULL DEFAULT '', "
                        + "media_file_name TEXT NOT NULL DEFAULT '', "
                        + "media_mime_type TEXT NOT NULL DEFAULT '', "
                        + "media_size INTEGER NOT NULL DEFAULT 0, "
                        + "media_duration INTEGER NOT NULL DEFAULT 0, "
                        + "media_width INTEGER NOT NULL DEFAULT 0, "
                        + "media_height INTEGER NOT NULL DEFAULT 0, "
                        + "media_blob BLOB, "
                        + "UNIQUE(account_slot, dialog_id, message_id) ON CONFLICT IGNORE"
                        + ")"
        );
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_patata_del_acc_state ON "
                + TABLE_MESSAGES + "(account_slot, is_deleted, deleted_at DESC, captured_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_patata_del_acc_mid ON "
                + TABLE_MESSAGES + "(account_slot, message_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_patata_del_dialog_topic ON "
                + TABLE_MESSAGES + "(account_slot, dialog_id, topic_id, message_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        ensureSchema(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        ensureSchema(db);
        migrateFromLegacyDatabaseIfNeeded(db);
    }

    private void migrateFromLegacyDatabaseIfNeeded(SQLiteDatabase targetDb) {
        if (targetDb == null || targetDb.isReadOnly() || appContext == null) {
            return;
        }
        try {
            if (PatataConfig.isDeletedDatabaseMigrated()) {
                return;
            }
            File legacyDbFile = appContext.getDatabasePath(LEGACY_DB_NAME);
            if (legacyDbFile == null || !legacyDbFile.exists() || !legacyDbFile.isFile()) {
                PatataConfig.setDeletedDatabaseMigrated(true);
                return;
            }

            SQLiteDatabase legacyDb = null;
            Cursor pragmaCursor = null;
            Cursor rowCursor = null;
            try {
                legacyDb = SQLiteDatabase.openDatabase(
                        legacyDbFile.getAbsolutePath(),
                        null,
                        SQLiteDatabase.OPEN_READONLY
                );
                boolean hasLegacyTable = false;
                boolean legacyHasTopicId = false;
                pragmaCursor = legacyDb.rawQuery("PRAGMA table_info(" + LEGACY_TABLE_MESSAGES + ")", null);
                if (pragmaCursor != null) {
                    int nameIdx = pragmaCursor.getColumnIndex("name");
                    while (pragmaCursor.moveToNext()) {
                        hasLegacyTable = true;
                        String col = pragmaCursor.getString(nameIdx);
                        if ("topic_id".equalsIgnoreCase(col)) {
                            legacyHasTopicId = true;
                        }
                    }
                }
                if (!hasLegacyTable) {
                    PatataConfig.setDeletedDatabaseMigrated(true);
                    return;
                }

                String selectSql = legacyHasTopicId
                        ? "SELECT account_slot, account_user_id, dialog_id, topic_id, message_id, sender_id, "
                        + "message_date, captured_at, deleted_at, is_deleted, is_out, text_content, media_type "
                        + "FROM " + LEGACY_TABLE_MESSAGES + " ORDER BY id ASC"
                        : "SELECT account_slot, account_user_id, dialog_id, 0 AS topic_id, message_id, sender_id, "
                        + "message_date, captured_at, deleted_at, is_deleted, is_out, text_content, media_type "
                        + "FROM " + LEGACY_TABLE_MESSAGES + " ORDER BY id ASC";

                rowCursor = legacyDb.rawQuery(selectSql, null);
                targetDb.beginTransaction();
                try {
                    if (rowCursor != null) {
                        while (rowCursor.moveToNext()) {
                            ContentValues cv = new ContentValues();
                            cv.put("account_slot", rowCursor.getInt(0));
                            cv.put("account_user_id", rowCursor.getLong(1));
                            cv.put("dialog_id", rowCursor.getLong(2));
                            cv.put("topic_id", rowCursor.getLong(3));
                            cv.put("message_id", rowCursor.getInt(4));
                            cv.put("sender_id", rowCursor.getLong(5));
                            cv.put("message_date", rowCursor.getInt(6));
                            cv.put("captured_at", rowCursor.getLong(7));
                            cv.put("deleted_at", rowCursor.getLong(8));
                            cv.put("is_deleted", rowCursor.getInt(9));
                            cv.put("is_out", rowCursor.getInt(10));
                            String txt = rowCursor.getString(11);
                            String media = rowCursor.getString(12);
                            cv.put("text_content", txt != null ? txt : "");
                            cv.put("media_type", media != null ? media : "");
                            targetDb.insertWithOnConflict(TABLE_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                        }
                    }
                    targetDb.setTransactionSuccessful();
                } finally {
                    targetDb.endTransaction();
                }
                PatataConfig.setDeletedDatabaseMigrated(true);
            } finally {
                if (rowCursor != null) {
                    try {
                        rowCursor.close();
                    } catch (Throwable ignore) {
                    }
                }
                if (pragmaCursor != null) {
                    try {
                        pragmaCursor.close();
                    } catch (Throwable ignore) {
                    }
                }
                if (legacyDb != null) {
                    try {
                        legacyDb.close();
                    } catch (Throwable ignore) {
                    }
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private void ensureSchema(SQLiteDatabase db) {
        try {
            Set<String> existingCols = new HashSet<>();
            Cursor c = null;
            try {
                c = db.rawQuery("PRAGMA table_info(" + TABLE_MESSAGES + ")", null);
                if (c != null) {
                    int nameIndex = c.getColumnIndex("name");
                    while (c.moveToNext()) {
                        String colName = c.getString(nameIndex);
                        if (!TextUtils.isEmpty(colName)) {
                            existingCols.add(colName.toLowerCase(java.util.Locale.ROOT));
                        }
                    }
                }
            } finally {
                if (c != null) {
                    c.close();
                }
            }
            if (!existingCols.contains("topic_id")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN topic_id INTEGER NOT NULL DEFAULT 0");
            }
            if (!existingCols.contains("media_path")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_path TEXT NOT NULL DEFAULT ''");
            }
            if (!existingCols.contains("media_thumb_path")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_thumb_path TEXT NOT NULL DEFAULT ''");
            }
            if (!existingCols.contains("media_file_name")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_file_name TEXT NOT NULL DEFAULT ''");
            }
            if (!existingCols.contains("media_mime_type")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_mime_type TEXT NOT NULL DEFAULT ''");
            }
            if (!existingCols.contains("media_size")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_size INTEGER NOT NULL DEFAULT 0");
            }
            if (!existingCols.contains("media_duration")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_duration INTEGER NOT NULL DEFAULT 0");
            }
            if (!existingCols.contains("media_width")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_width INTEGER NOT NULL DEFAULT 0");
            }
            if (!existingCols.contains("media_height")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_height INTEGER NOT NULL DEFAULT 0");
            }
            if (!existingCols.contains("media_blob")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN media_blob BLOB");
            }
            if (!existingCols.contains("is_self_deleted")) {
                db.execSQL("ALTER TABLE " + TABLE_MESSAGES + " ADD COLUMN is_self_deleted INTEGER NOT NULL DEFAULT 0");
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_patata_del_dialog_topic ON "
                    + TABLE_MESSAGES + "(account_slot, dialog_id, topic_id, message_id)");
        } catch (Throwable ignore) {
        }
    }

    public synchronized void upsertCapturedMessage(
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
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
            byte[] mediaBlob,
            boolean markDeletedImmediately,
            int maxRetentionEntries
    ) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            long now = System.currentTimeMillis();

            Cursor c = null;
            boolean exists = false;
            boolean alreadyDeleted = false;
            try {
                c = db.rawQuery(
                        "SELECT is_deleted FROM " + TABLE_MESSAGES
                                + " WHERE account_slot = ? AND dialog_id = ? AND message_id = ? LIMIT 1",
                        new String[]{String.valueOf(accountSlot), String.valueOf(dialogId), String.valueOf(messageId)}
                );
                if (c.moveToFirst()) {
                    exists = true;
                    alreadyDeleted = c.getInt(0) == 1;
                }
            } finally {
                if (c != null) {
                    c.close();
                }
            }

            if (!exists) {
                ContentValues cv = new ContentValues();
                cv.put("account_slot", accountSlot);
                cv.put("account_user_id", accountUserId);
                cv.put("dialog_id", dialogId);
                cv.put("topic_id", topicId);
                cv.put("message_id", messageId);
                cv.put("sender_id", senderId);
                cv.put("message_date", messageDate);
                cv.put("captured_at", now);
                cv.put("deleted_at", markDeletedImmediately ? now : 0L);
                cv.put("is_deleted", markDeletedImmediately ? 1 : 0);
                cv.put("is_out", isOut ? 1 : 0);
                cv.put("is_self_deleted", isSelfDeleted ? 1 : 0);
                cv.put("text_content", textContent != null ? textContent : "");
                cv.put("media_type", mediaType != null ? mediaType : "");
                cv.put("media_path", mediaPath != null ? mediaPath : "");
                cv.put("media_thumb_path", mediaThumbPath != null ? mediaThumbPath : "");
                cv.put("media_file_name", mediaFileName != null ? mediaFileName : "");
                cv.put("media_mime_type", mediaMimeType != null ? mediaMimeType : "");
                cv.put("media_size", Math.max(0L, mediaSize));
                cv.put("media_duration", Math.max(0, mediaDuration));
                cv.put("media_width", Math.max(0, mediaWidth));
                cv.put("media_height", Math.max(0, mediaHeight));
                if (mediaBlob != null && mediaBlob.length > 0) {
                    cv.put("media_blob", mediaBlob);
                }
                db.insertWithOnConflict(TABLE_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            } else {
                ContentValues cv = new ContentValues();
                if (topicId != 0) {
                    cv.put("topic_id", topicId);
                }
                if (textContent != null && !textContent.isEmpty()) {
                    cv.put("text_content", textContent);
                }
                if (mediaType != null && !mediaType.isEmpty()) {
                    cv.put("media_type", mediaType);
                }
                if (mediaPath != null && !mediaPath.isEmpty()) {
                    cv.put("media_path", mediaPath);
                }
                if (mediaThumbPath != null && !mediaThumbPath.isEmpty()) {
                    cv.put("media_thumb_path", mediaThumbPath);
                }
                if (mediaFileName != null && !mediaFileName.isEmpty()) {
                    cv.put("media_file_name", mediaFileName);
                }
                if (mediaMimeType != null && !mediaMimeType.isEmpty()) {
                    cv.put("media_mime_type", mediaMimeType);
                }
                if (mediaSize > 0) {
                    cv.put("media_size", mediaSize);
                }
                if (mediaDuration > 0) {
                    cv.put("media_duration", mediaDuration);
                }
                if (mediaWidth > 0) {
                    cv.put("media_width", mediaWidth);
                }
                if (mediaHeight > 0) {
                    cv.put("media_height", mediaHeight);
                }
                if (mediaBlob != null && mediaBlob.length > 0) {
                    cv.put("media_blob", mediaBlob);
                }
                if (isSelfDeleted) {
                    cv.put("is_self_deleted", 1);
                }
                if (markDeletedImmediately && !alreadyDeleted) {
                    cv.put("is_deleted", 1);
                    cv.put("deleted_at", now);
                }
                if (cv.size() > 0) {
                    db.update(
                            TABLE_MESSAGES,
                            cv,
                            "account_slot = ? AND dialog_id = ? AND message_id = ?",
                            new String[]{String.valueOf(accountSlot), String.valueOf(dialogId), String.valueOf(messageId)}
                    );
                }
            }

            pruneExcessEntries(db, accountSlot, maxRetentionEntries);
        } catch (Throwable ignore) {
        }
    }

    public synchronized void upsertCapturedMessage(
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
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
            byte[] mediaBlob,
            boolean markDeletedImmediately,
            int maxRetentionEntries
    ) {
        upsertCapturedMessage(
                accountSlot,
                accountUserId,
                dialogId,
                topicId,
                messageId,
                senderId,
                messageDate,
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
                mediaBlob,
                markDeletedImmediately,
                maxRetentionEntries
        );
    }

    public synchronized void upsertCapturedMessage(
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            int messageId,
            long senderId,
            int messageDate,
            boolean isOut,
            String textContent,
            String mediaType,
            boolean markDeletedImmediately,
            int maxRetentionEntries
    ) {
        upsertCapturedMessage(
                accountSlot,
                accountUserId,
                dialogId,
                topicId,
                messageId,
                senderId,
                messageDate,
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
                null,
                markDeletedImmediately,
                maxRetentionEntries
        );
    }

    public synchronized void upsertCapturedMessage(
            int accountSlot,
            long accountUserId,
            long dialogId,
            int messageId,
            long senderId,
            int messageDate,
            boolean isOut,
            String textContent,
            String mediaType,
            boolean markDeletedImmediately,
            int maxRetentionEntries
    ) {
        upsertCapturedMessage(
                accountSlot,
                accountUserId,
                dialogId,
                0L,
                messageId,
                senderId,
                messageDate,
                isOut,
                textContent,
                mediaType,
                markDeletedImmediately,
                maxRetentionEntries
        );
    }

    public synchronized void updateMediaPaths(
            int accountSlot,
            long dialogId,
            int messageId,
            String mediaPath,
            String mediaThumbPath,
            long mediaSize
    ) {
        if (messageId == 0) {
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            if (!TextUtils.isEmpty(mediaPath)) {
                cv.put("media_path", mediaPath);
            }
            if (!TextUtils.isEmpty(mediaThumbPath)) {
                cv.put("media_thumb_path", mediaThumbPath);
            }
            if (mediaSize > 0) {
                cv.put("media_size", mediaSize);
            }
            if (cv.size() == 0) {
                return;
            }
            if (dialogId != 0) {
                db.update(
                        TABLE_MESSAGES,
                        cv,
                        "account_slot = ? AND dialog_id = ? AND message_id = ?",
                        new String[]{String.valueOf(accountSlot), String.valueOf(dialogId), String.valueOf(messageId)}
                );
            } else {
                db.update(
                        TABLE_MESSAGES,
                        cv,
                        "account_slot = ? AND message_id = ?",
                        new String[]{String.valueOf(accountSlot), String.valueOf(messageId)}
                );
            }
        } catch (Throwable ignore) {
        }
    }

    public synchronized void markMessageIdsDeleted(
            int accountSlot,
            long dialogId,
            List<Integer> messageIds
    ) {
        markMessageIdsDeleted(accountSlot, dialogId, messageIds, false);
    }

    public synchronized void markMessageIdsDeleted(
            int accountSlot,
            long dialogId,
            List<Integer> messageIds,
            boolean isSelfDeleted
    ) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            long now = System.currentTimeMillis();
            db.beginTransaction();
            try {
                for (int i = 0; i < messageIds.size(); i++) {
                    Integer mid = messageIds.get(i);
                    if (mid == null || mid == 0) {
                        continue;
                    }
                    ContentValues cv = new ContentValues();
                    cv.put("is_deleted", 1);
                    cv.put("deleted_at", now);
                    if (isSelfDeleted) {
                        cv.put("is_self_deleted", 1);
                    }
                    if (dialogId != 0) {
                        db.update(
                                TABLE_MESSAGES,
                                cv,
                                "account_slot = ? AND dialog_id = ? AND message_id = ?",
                                new String[]{String.valueOf(accountSlot), String.valueOf(dialogId), String.valueOf(mid)}
                        );
                    } else {
                        db.update(
                                TABLE_MESSAGES,
                                cv,
                                "account_slot = ? AND message_id = ?",
                                new String[]{String.valueOf(accountSlot), String.valueOf(mid)}
                        );
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Throwable ignore) {
        }
    }

    private void pruneExcessEntries(SQLiteDatabase db, int accountSlot, int maxEntries) {
        if (maxEntries <= 0) {
            return;
        }
        try {
            Set<String> candidateOrphanPaths = new HashSet<>();
            collectPathsForQuery(
                    db,
                    "SELECT media_path, media_thumb_path FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 1 AND id NOT IN ("
                            + "SELECT id FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 1"
                            + " ORDER BY deleted_at DESC, id DESC LIMIT ?"
                            + ")",
                    new String[]{String.valueOf(accountSlot), String.valueOf(accountSlot), String.valueOf(maxEntries)},
                    candidateOrphanPaths
            );

            // Priorizar conservar los mensajes confirmados como eliminados hasta maxEntries,
            // y un buffer de captura de mensajes vivos de hasta maxEntries * 2.
            db.execSQL(
                    "DELETE FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 1 AND id NOT IN ("
                            + "SELECT id FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 1"
                            + " ORDER BY deleted_at DESC, id DESC LIMIT ?"
                            + ")",
                    new Object[]{accountSlot, accountSlot, maxEntries}
            );
            int captureCap = maxEntries * 2;
            collectPathsForQuery(
                    db,
                    "SELECT media_path, media_thumb_path FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 0 AND id NOT IN ("
                            + "SELECT id FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 0"
                            + " ORDER BY captured_at DESC, id DESC LIMIT ?"
                            + ")",
                    new String[]{String.valueOf(accountSlot), String.valueOf(accountSlot), String.valueOf(captureCap)},
                    candidateOrphanPaths
            );
            db.execSQL(
                    "DELETE FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 0 AND id NOT IN ("
                            + "SELECT id FROM " + TABLE_MESSAGES
                            + " WHERE account_slot = ? AND is_deleted = 0"
                            + " ORDER BY captured_at DESC, id DESC LIMIT ?"
                            + ")",
                    new Object[]{accountSlot, accountSlot, captureCap}
            );
            deleteUnreferencedFiles(db, candidateOrphanPaths);
        } catch (Throwable ignore) {
        }
    }

    private void collectPathsForQuery(SQLiteDatabase db, String sql, String[] args, Set<String> outPaths) {
        Cursor c = null;
        try {
            c = db.rawQuery(sql, args);
            while (c != null && c.moveToNext()) {
                String p1 = c.getString(0);
                String p2 = c.getString(1);
                if (!TextUtils.isEmpty(p1)) {
                    outPaths.add(p1);
                }
                if (!TextUtils.isEmpty(p2)) {
                    outPaths.add(p2);
                }
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private boolean isFilePathReferenced(SQLiteDatabase db, String filePath) {
        if (TextUtils.isEmpty(filePath)) {
            return false;
        }
        Cursor c = null;
        try {
            c = db.rawQuery(
                    "SELECT 1 FROM " + TABLE_MESSAGES + " WHERE media_path = ? OR media_thumb_path = ? LIMIT 1",
                    new String[]{filePath, filePath}
            );
            return c != null && c.moveToFirst();
        } catch (Throwable ignore) {
            return false;
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private void deleteUnreferencedFiles(SQLiteDatabase db, Set<String> candidatePaths) {
        if (candidatePaths == null || candidatePaths.isEmpty()) {
            return;
        }
        for (String path : candidatePaths) {
            if (TextUtils.isEmpty(path)) {
                continue;
            }
            if (!isFilePathReferenced(db, path)) {
                try {
                    File f = new File(path);
                    if (f.exists() && f.isFile() && f.getAbsolutePath().contains("patata_deleted_media")) {
                        f.delete();
                    }
                } catch (Throwable ignore) {
                }
            }
        }
    }

    public synchronized void pruneAccountToLimit(int accountSlot, int maxEntries) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            pruneExcessEntries(db, accountSlot, maxEntries);
        } catch (Throwable ignore) {
        }
    }

    private static DeletedMessageEntry readEntryFromCursor(Cursor c) {
        boolean isSelfDeleted = c.getColumnCount() > 23 && !c.isNull(23) && c.getInt(23) == 1;
        return new DeletedMessageEntry(
                c.getLong(0),
                c.getInt(1),
                c.getLong(2),
                c.getLong(3),
                c.getLong(4),
                c.getInt(5),
                c.getLong(6),
                c.getInt(7),
                c.getLong(8),
                c.getLong(9),
                c.getInt(10) == 1,
                c.getInt(11) == 1,
                isSelfDeleted,
                c.getString(12),
                c.getString(13),
                c.getString(14),
                c.getString(15),
                c.getString(16),
                c.getString(17),
                c.getLong(18),
                c.getInt(19),
                c.getInt(20),
                c.getInt(21),
                c.isNull(22) ? null : c.getBlob(22)
        );
    }

    public synchronized List<DeletedMessageEntry> queryEntries(
            int accountSlot,
            long accountUserId,
            boolean onlyConfirmedDeleted,
            int limit
    ) {
        List<DeletedMessageEntry> list = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            String sql;
            String[] args;
            String accountFilter = accountUserId != 0
                    ? "account_slot = ? AND (account_user_id = 0 OR account_user_id = ?)"
                    : "account_slot = ?";
            if (onlyConfirmedDeleted) {
                sql = "SELECT " + SELECT_COLUMNS + " "
                        + "FROM " + TABLE_MESSAGES
                        + " WHERE " + accountFilter + " AND is_deleted = 1 "
                        + "ORDER BY deleted_at DESC, message_date DESC, id DESC LIMIT ?";
            } else {
                sql = "SELECT " + SELECT_COLUMNS + " "
                        + "FROM " + TABLE_MESSAGES
                        + " WHERE " + accountFilter + " "
                        + "ORDER BY is_deleted DESC, deleted_at DESC, captured_at DESC, id DESC LIMIT ?";
            }
            if (accountUserId != 0) {
                args = new String[]{String.valueOf(accountSlot), String.valueOf(accountUserId), String.valueOf(limit)};
            } else {
                args = new String[]{String.valueOf(accountSlot), String.valueOf(limit)};
            }
            c = db.rawQuery(sql, args);
            while (c.moveToNext()) {
                list.add(readEntryFromCursor(c));
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
        return list;
    }

    public synchronized int getConfirmedDeletedCount(int accountSlot, long accountUserId) {
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            if (accountUserId != 0) {
                c = db.rawQuery(
                        "SELECT COUNT(*) FROM " + TABLE_MESSAGES
                                + " WHERE account_slot = ? AND (account_user_id = 0 OR account_user_id = ?) AND is_deleted = 1",
                        new String[]{String.valueOf(accountSlot), String.valueOf(accountUserId)}
                );
            } else {
                c = db.rawQuery(
                        "SELECT COUNT(*) FROM " + TABLE_MESSAGES + " WHERE account_slot = ? AND is_deleted = 1",
                        new String[]{String.valueOf(accountSlot)}
                );
            }
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
        return 0;
    }

    public synchronized void deleteEntryById(int accountSlot, long rowId) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            Set<String> candidatePaths = new HashSet<>();
            collectPathsForQuery(
                    db,
                    "SELECT media_path, media_thumb_path FROM " + TABLE_MESSAGES + " WHERE account_slot = ? AND id = ?",
                    new String[]{String.valueOf(accountSlot), String.valueOf(rowId)},
                    candidatePaths
            );
            db.delete(
                    TABLE_MESSAGES,
                    "account_slot = ? AND id = ?",
                    new String[]{String.valueOf(accountSlot), String.valueOf(rowId)}
            );
            deleteUnreferencedFiles(db, candidatePaths);
        } catch (Throwable ignore) {
        }
    }

    public synchronized boolean deleteEntriesByMessageIds(int accountSlot, long dialogId, List<Integer> messageIds) {
        if (dialogId == 0 || messageIds == null || messageIds.isEmpty()) {
            return false;
        }
        List<Integer> validIds = new ArrayList<>();
        for (int i = 0; i < messageIds.size(); i++) {
            Integer mid = messageIds.get(i);
            if (mid != null && mid != 0) {
                validIds.add(mid);
            }
        }
        if (validIds.isEmpty()) {
            return false;
        }
        SQLiteDatabase db = null;
        boolean inTransaction = false;
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            inTransaction = true;

            StringBuilder placeholders = new StringBuilder();
            String[] args = new String[2 + validIds.size()];
            args[0] = String.valueOf(accountSlot);
            args[1] = String.valueOf(dialogId);
            for (int i = 0; i < validIds.size(); i++) {
                if (i > 0) {
                    placeholders.append(',');
                }
                placeholders.append('?');
                args[2 + i] = String.valueOf(validIds.get(i));
            }
            String where = "account_slot = ? AND dialog_id = ? AND message_id IN (" + placeholders + ")";

            Set<String> candidatePaths = new HashSet<>();
            collectPathsForQuery(
                    db,
                    "SELECT media_path, media_thumb_path FROM " + TABLE_MESSAGES + " WHERE " + where,
                    args,
                    candidatePaths
            );
            db.delete(TABLE_MESSAGES, where, args);
            db.setTransactionSuccessful();
            db.endTransaction();
            inTransaction = false;

            deleteUnreferencedFiles(db, candidatePaths);
            return true;
        } catch (Throwable ignore) {
            if (db != null && inTransaction) {
                try {
                    db.endTransaction();
                } catch (Throwable ignored) {
                }
            }
            return false;
        }
    }

    public synchronized void clearAccountHistory(int accountSlot) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            Set<String> candidatePaths = new HashSet<>();
            collectPathsForQuery(
                    db,
                    "SELECT media_path, media_thumb_path FROM " + TABLE_MESSAGES + " WHERE account_slot = ?",
                    new String[]{String.valueOf(accountSlot)},
                    candidatePaths
            );
            db.delete(
                    TABLE_MESSAGES,
                    "account_slot = ?",
                    new String[]{String.valueOf(accountSlot)}
            );
            deleteUnreferencedFiles(db, candidatePaths);
        } catch (Throwable ignore) {
        }
    }

    public synchronized List<DeletedMessageEntry> queryDeletedEntriesForDialog(
            int accountSlot,
            long accountUserId,
            long dialogId,
            long topicId,
            boolean isTopicFilterActive,
            int limit
    ) {
        List<DeletedMessageEntry> list = new ArrayList<>();
        if (dialogId == 0 || limit <= 0) {
            return list;
        }
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            String accountFilter = accountUserId != 0
                    ? "account_slot = ? AND (account_user_id = 0 OR account_user_id = ?)"
                    : "account_slot = ?";
            String topicFilter = isTopicFilterActive ? " AND topic_id = ? " : " ";
            boolean keepSelfInChat = org.telegram.messenger.patatagram.PatataConfig.isKeepSelfDeletedInChatEnabled();
            String selfFilter = keepSelfInChat ? " " : " AND is_self_deleted = 0 ";
            String sql = "SELECT " + SELECT_COLUMNS + " "
                    + "FROM " + TABLE_MESSAGES
                    + " WHERE " + accountFilter + " AND dialog_id = ?" + topicFilter + "AND is_deleted = 1" + selfFilter
                    + "ORDER BY message_date DESC, message_id DESC LIMIT ?";
            List<String> argsList = new ArrayList<>();
            argsList.add(String.valueOf(accountSlot));
            if (accountUserId != 0) {
                argsList.add(String.valueOf(accountUserId));
            }
            argsList.add(String.valueOf(dialogId));
            if (isTopicFilterActive) {
                argsList.add(String.valueOf(topicId));
            }
            argsList.add(String.valueOf(limit));
            String[] args = argsList.toArray(new String[0]);
            c = db.rawQuery(sql, args);
            while (c.moveToNext()) {
                list.add(readEntryFromCursor(c));
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
        return list;
    }

    public synchronized List<DeletedMessageEntry> queryDeletedEntriesForDialog(
            int accountSlot,
            long accountUserId,
            long dialogId,
            int limit
    ) {
        return queryDeletedEntriesForDialog(accountSlot, accountUserId, dialogId, 0L, false, limit);
    }

    public synchronized DeletedMessageEntry queryEntry(int accountSlot, long dialogId, int messageId) {
        if (messageId == 0) {
            return null;
        }
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            String sql;
            String[] args;
            if (dialogId != 0) {
                sql = "SELECT " + SELECT_COLUMNS + " "
                        + "FROM " + TABLE_MESSAGES
                        + " WHERE account_slot = ? AND dialog_id = ? AND message_id = ? LIMIT 1";
                args = new String[]{String.valueOf(accountSlot), String.valueOf(dialogId), String.valueOf(messageId)};
            } else {
                sql = "SELECT " + SELECT_COLUMNS + " "
                        + "FROM " + TABLE_MESSAGES
                        + " WHERE account_slot = ? AND message_id = ? LIMIT 1";
                args = new String[]{String.valueOf(accountSlot), String.valueOf(messageId)};
            }
            c = db.rawQuery(sql, args);
            if (c.moveToFirst()) {
                return readEntryFromCursor(c);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignore) {
                }
            }
        }
        return null;
    }
}
