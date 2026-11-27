package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.webkit.MimeTypeMap;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.deleted.DeletedMessageEntry;
import org.telegram.messenger.patatagram.deleted.PatataDeletedMessagesManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedFileDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.PatataTranslateAlert;
import org.telegram.ui.Components.RLottieDrawable;
import org.telegram.ui.Components.RecyclerListView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Visor dedicado del historial local de mensajes eliminados en PatataGram.
 *
 * Permite consultar los mensajes eliminados capturados localmente en la cuenta actual,
 * visualizar miniaturas de fotos/vídeos/GIFs/stickers, reproducir notas de voz y audios,
 * abrir documentos adjuntos, guardar copias en el almacenamiento del dispositivo,
 * compartir archivos mediante el selector nativo de Android, copiar o traducir el texto
 * y abrir la conversación de origen.
 */
public class PatataDeletedMessagesActivity extends BaseFragment implements
        NotificationCenter.NotificationCenterDelegate,
        PatataDeletedMessagesManager.MediaPreservedListener {

    private static final int MENU_CLEAR_ALL = 1;

    private static final int ACTION_OPEN_MEDIA = 10;
    private static final int ACTION_SAVE_MEDIA = 11;
    private static final int ACTION_SHARE_MEDIA = 12;
    private static final int ACTION_MEDIA_INFO = 13;
    private static final int ACTION_COPY_TEXT = 1;
    private static final int ACTION_TRANSLATE = 2;
    private static final int ACTION_OPEN_CHAT = 3;
    private static final int ACTION_DELETE_ENTRY = 4;

    private RecyclerListView listView;
    private ListAdapter adapter;
    private LinearLayout emptyContainer;
    private TextView emptyTitleView;
    private TextView emptySubtitleView;
    private ActionBarMenuItem clearMenuItem;

    private final ArrayList<DeletedMessageEntry> entries = new ArrayList<>();
    private final LruCache<String, Bitmap> previewBitmapCache = new LruCache<>(36);

    private MediaPlayer fallbackAudioPlayer;
    private String fallbackPlayingPath;
    private boolean fallbackAudioPaused;

    private final PhotoViewer.PhotoViewerProvider emptyPhotoViewerProvider = new PhotoViewer.EmptyPhotoViewerProvider() {
        @Override
        public boolean canScrollAway() {
            return true;
        }
    };

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        NotificationCenter nc = getNotificationCenter();
        nc.addObserver(this, NotificationCenter.messagePlayingDidStart);
        nc.addObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
        nc.addObserver(this, NotificationCenter.messagePlayingDidReset);
        nc.addObserver(this, NotificationCenter.messagePlayingProgressDidChanged);
        PatataDeletedMessagesManager.getInstance().addMediaPreservedListener(this);
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter nc = getNotificationCenter();
        nc.removeObserver(this, NotificationCenter.messagePlayingDidStart);
        nc.removeObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
        nc.removeObserver(this, NotificationCenter.messagePlayingDidReset);
        nc.removeObserver(this, NotificationCenter.messagePlayingProgressDidChanged);
        PatataDeletedMessagesManager.getInstance().removeMediaPreservedListener(this);
        releaseFallbackAudioPlayer();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.PatataDeletedMessagesViewerTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_CLEAR_ALL) {
                    confirmClearAllHistory();
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        clearMenuItem = menu.addItem(MENU_CLEAR_ALL, R.drawable.msg_delete);
        clearMenuItem.setContentDescription(getString(R.string.PatataDeletedMessagesClearAll));
        clearMenuItem.setVisibility(View.GONE);

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        emptyContainer = new LinearLayout(context);
        emptyContainer.setOrientation(LinearLayout.VERTICAL);
        emptyContainer.setGravity(Gravity.CENTER);
        emptyContainer.setPadding(dp(32), dp(32), dp(32), dp(32));
        emptyContainer.setVisibility(View.GONE);

        ImageView emptyIcon = new ImageView(context);
        emptyIcon.setImageResource(R.drawable.msg_delete);
        emptyIcon.setColorFilter(new PorterDuffColorFilter(
                Theme.getColor(Theme.key_windowBackgroundWhiteGrayText4),
                PorterDuff.Mode.SRC_IN
        ));
        emptyContainer.addView(emptyIcon, LayoutHelper.createLinear(56, 56, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 14));

        emptyTitleView = new TextView(context);
        emptyTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        emptyTitleView.setTypeface(AndroidUtilities.bold());
        emptyTitleView.setGravity(Gravity.CENTER);
        emptyTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        emptyTitleView.setText(getString(R.string.PatataDeletedMessagesEmptyTitle));
        emptyContainer.addView(emptyTitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 8));

        emptySubtitleView = new TextView(context);
        emptySubtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        emptySubtitleView.setGravity(Gravity.CENTER);
        emptySubtitleView.setLineSpacing(dp(2), 1.0f);
        emptySubtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        emptyContainer.addView(emptySubtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        root.addView(emptyContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER));

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(true);
        listView.setClipToPadding(false);
        listView.setPadding(dp(12), dp(10), dp(12), dp(20));
        adapter = new ListAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < entries.size()) {
                showEntryActionsDialog(entries.get(position));
            }
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        loadData();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    @Override
    public void onPause() {
        super.onPause();
        releaseFallbackAudioPlayer();
    }

    @Override
    public void onDeletedMediaUpdated(int accountSlot, long dialogId, int messageId) {
        if (accountSlot == currentAccount) {
            loadData();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.messagePlayingDidStart
                || id == NotificationCenter.messagePlayingPlayStateChanged
                || id == NotificationCenter.messagePlayingDidReset
                || id == NotificationCenter.messagePlayingProgressDidChanged) {
            updateVisiblePlaybackStates();
        }
    }

    private void updateVisiblePlaybackStates() {
        if (listView == null) {
            return;
        }
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (child instanceof DeletedEntryCell) {
                ((DeletedEntryCell) child).refreshPlaybackUi();
            }
        }
    }

    private void loadData() {
        PatataDeletedMessagesManager.getInstance().loadEntries(currentAccount, true, loaded -> {
            entries.clear();
            if (loaded != null) {
                entries.addAll(loaded);
            }
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            updateEmptyState();
        });
    }

    private void updateEmptyState() {
        boolean isEmpty = entries.isEmpty();
        if (emptyContainer != null) {
            emptyContainer.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            if (emptySubtitleView != null) {
                emptySubtitleView.setText(getString(
                        PatataConfig.isDeletedMessagesLogEnabled()
                                ? R.string.PatataDeletedMessagesEmptySubtitle
                                : R.string.PatataDeletedMessagesEmptyDisabledSubtitle
                ));
            }
        }
        if (listView != null) {
            listView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
        if (clearMenuItem != null) {
            clearMenuItem.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
    }

    private void showEntryActionsDialog(DeletedMessageEntry entry) {
        if (getParentActivity() == null || entry == null) {
            return;
        }
        final boolean hasText = !TextUtils.isEmpty(entry.textContent);
        final boolean hasMedia = entry.hasMediaAttachment();
        final boolean hasFile = entry.hasPreservedFile();
        final boolean isAudioOrVoice = "voice".equals(entry.mediaType) || "audio".equals(entry.mediaType);

        final ArrayList<CharSequence> items = new ArrayList<>();
        final ArrayList<Integer> actions = new ArrayList<>();

        if (hasFile) {
            items.add(getString(isAudioOrVoice
                    ? R.string.PatataDeletedMessagesActionPlayMedia
                    : R.string.PatataDeletedMessagesActionOpenMedia));
            actions.add(ACTION_OPEN_MEDIA);

            items.add(getString(R.string.PatataDeletedMessagesActionSaveMedia));
            actions.add(ACTION_SAVE_MEDIA);

            items.add(getString(R.string.PatataDeletedMessagesActionShareMedia));
            actions.add(ACTION_SHARE_MEDIA);
        }
        if (hasMedia) {
            items.add(getString(R.string.PatataDeletedMessagesActionMediaInfo));
            actions.add(ACTION_MEDIA_INFO);
        }
        if (hasText) {
            items.add(getString(R.string.PatataDeletedMessagesActionCopy));
            actions.add(ACTION_COPY_TEXT);
            if (PatataConfig.isTranslationEnabled()) {
                items.add(getString(R.string.PatataDeletedMessagesActionTranslate));
                actions.add(ACTION_TRANSLATE);
            }
        }
        if (entry.dialogId != 0) {
            items.add(getString(R.string.PatataDeletedMessagesActionOpenChat));
            actions.add(ACTION_OPEN_CHAT);
        }
        items.add(getString(R.string.PatataDeletedMessagesActionDeleteEntry));
        actions.add(ACTION_DELETE_ENTRY);

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(resolveDialogTitle(entry.dialogId));
        builder.setItems(items.toArray(new CharSequence[0]), (dialog, which) -> {
            if (which < 0 || which >= actions.size()) {
                return;
            }
            int action = actions.get(which);
            switch (action) {
                case ACTION_OPEN_MEDIA:
                    handlePrimaryMediaAction(entry);
                    break;
                case ACTION_SAVE_MEDIA:
                    savePreservedMediaToDevice(entry);
                    break;
                case ACTION_SHARE_MEDIA:
                    sharePreservedMedia(entry);
                    break;
                case ACTION_MEDIA_INFO:
                    showMediaInfoDialog(entry);
                    break;
                case ACTION_COPY_TEXT:
                    if (AndroidUtilities.addToClipboard(entry.textContent)) {
                        BulletinFactory.of(this).createCopyBulletin(
                                getString(R.string.PatataDeletedMessagesCopied)
                        ).show();
                    }
                    break;
                case ACTION_TRANSLATE:
                    PatataTranslateAlert.showAlert(
                            getParentActivity(),
                            this,
                            currentAccount,
                            null,
                            entry.messageId,
                            "auto",
                            entry.textContent,
                            null,
                            false,
                            null
                    );
                    break;
                case ACTION_OPEN_CHAT:
                    if (DialogObject.isChatDialog(entry.dialogId) && entry.topicId > 0) {
                        TLRPC.TL_forumTopic topic = getMessagesController().getTopicsController().findTopic(-entry.dialogId, entry.topicId);
                        if (topic != null) {
                            org.telegram.ui.Components.Forum.ForumUtilities.openTopic(this, -entry.dialogId, topic, entry.messageId);
                            return;
                        }
                    }
                    openConversation(entry.dialogId);
                    break;
                case ACTION_DELETE_ENTRY:
                    PatataDeletedMessagesManager.getInstance().deleteEntry(currentAccount, entry.rowId, () -> {
                        loadData();
                        BulletinFactory.of(this).createSimpleBulletin(
                                R.raw.ic_delete,
                                getString(R.string.PatataDeletedMessagesEntryDeleted)
                        ).show();
                    });
                    break;
            }
        });
        showDialog(builder.create());
    }

    private void handlePrimaryMediaAction(DeletedMessageEntry entry) {
        if (entry == null || !entry.hasPreservedFile()) {
            if (entry != null && entry.hasMediaAttachment()) {
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.info,
                        getString(R.string.PatataDeletedMessagesMediaUnavailable)
                ).show();
            }
            return;
        }
        if ("voice".equals(entry.mediaType) || "audio".equals(entry.mediaType)) {
            toggleAudioPlayback(entry);
            return;
        }
        if ("photo".equals(entry.mediaType) || "video".equals(entry.mediaType) || "gif".equals(entry.mediaType)) {
            if (openInNativePhotoViewer(entry)) {
                return;
            }
        }
        openPreservedFileExternally(entry);
    }

    private boolean openInNativePhotoViewer(DeletedMessageEntry entry) {
        Activity activity = getParentActivity();
        if (activity == null || entry == null || !entry.hasPreservedFile()) {
            return false;
        }
        try {
            MessageObject msgObj = PatataDeletedMessagesManager.getInstance()
                    .reconstructMediaMessageObject(currentAccount, entry);
            if (msgObj != null) {
                PhotoViewer.getInstance().setParentActivity(this);
                return PhotoViewer.getInstance().openPhoto(msgObj, null, 0, 0, 0, emptyPhotoViewerProvider);
            }
        } catch (Throwable ignore) {
        }
        return false;
    }

    private boolean isEntryPlayingAudio(DeletedMessageEntry entry) {
        if (entry == null || !entry.hasPreservedFile()) {
            return false;
        }
        MessageObject playing = MediaController.getInstance().getPlayingMessageObject();
        if (playing != null
                && playing.getId() == entry.messageId
                && playing.getDialogId() == entry.dialogId
                && !MediaController.getInstance().isMessagePaused()) {
            return true;
        }
        return fallbackAudioPlayer != null
                && TextUtils.equals(fallbackPlayingPath, entry.mediaPath)
                && !fallbackAudioPaused
                && fallbackAudioPlayer.isPlaying();
    }

    private void toggleAudioPlayback(DeletedMessageEntry entry) {
        if (entry == null || !entry.hasPreservedFile()) {
            return;
        }
        MessageObject currentPlaying = MediaController.getInstance().getPlayingMessageObject();
        if (currentPlaying != null
                && currentPlaying.getId() == entry.messageId
                && currentPlaying.getDialogId() == entry.dialogId) {
            if (MediaController.getInstance().isMessagePaused()) {
                MediaController.getInstance().playMessage(currentPlaying);
            } else {
                MediaController.getInstance().pauseMessage(currentPlaying);
            }
            updateVisiblePlaybackStates();
            return;
        }

        MessageObject reconstructed = PatataDeletedMessagesManager.getInstance()
                .reconstructMediaMessageObject(currentAccount, entry);
        if (reconstructed != null) {
            releaseFallbackAudioPlayer();
            if (MediaController.getInstance().playMessage(reconstructed)) {
                updateVisiblePlaybackStates();
                return;
            }
        }

        // Respaldo con MediaPlayer de Android si MediaController rechaza el formato
        try {
            if (fallbackAudioPlayer != null && TextUtils.equals(fallbackPlayingPath, entry.mediaPath)) {
                if (fallbackAudioPlayer.isPlaying()) {
                    fallbackAudioPlayer.pause();
                    fallbackAudioPaused = true;
                } else {
                    fallbackAudioPlayer.start();
                    fallbackAudioPaused = false;
                }
                updateVisiblePlaybackStates();
                return;
            }
            releaseFallbackAudioPlayer();
            fallbackAudioPlayer = new MediaPlayer();
            fallbackPlayingPath = entry.mediaPath;
            fallbackAudioPaused = false;
            fallbackAudioPlayer.setDataSource(entry.mediaPath);
            fallbackAudioPlayer.setOnCompletionListener(mp -> {
                releaseFallbackAudioPlayer();
                updateVisiblePlaybackStates();
            });
            fallbackAudioPlayer.prepare();
            fallbackAudioPlayer.start();
            updateVisiblePlaybackStates();
        } catch (Throwable e) {
            releaseFallbackAudioPlayer();
            openPreservedFileExternally(entry);
        }
    }

    private void releaseFallbackAudioPlayer() {
        if (fallbackAudioPlayer != null) {
            try {
                if (fallbackAudioPlayer.isPlaying()) {
                    fallbackAudioPlayer.stop();
                }
            } catch (Throwable ignore) {
            }
            try {
                fallbackAudioPlayer.release();
            } catch (Throwable ignore) {
            }
            fallbackAudioPlayer = null;
        }
        fallbackPlayingPath = null;
        fallbackAudioPaused = false;
    }

    private void openPreservedFileExternally(DeletedMessageEntry entry) {
        Activity activity = getParentActivity();
        if (activity == null || entry == null || !entry.hasPreservedFile()) {
            return;
        }
        try {
            File file = new File(entry.mediaPath);
            Uri uri = getSafeUriForFile(activity, file);
            if (uri == null) {
                return;
            }
            String mime = resolveEffectiveMimeType(entry, file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setDataAndType(uri, mime);
            try {
                activity.startActivity(intent);
            } catch (Exception e) {
                intent.setDataAndType(uri, "*/*");
                activity.startActivity(Intent.createChooser(intent, resolveAttachmentDisplayName(entry)));
            }
        } catch (Throwable ignore) {
        }
    }

    private void savePreservedMediaToDevice(DeletedMessageEntry entry) {
        Activity activity = getParentActivity();
        if (activity == null || entry == null || !entry.hasPreservedFile()) {
            return;
        }
        File file = new File(entry.mediaPath);
        int saveType;
        switch (entry.mediaType) {
            case "photo":
            case "sticker":
                saveType = 0;
                break;
            case "video":
            case "gif":
                saveType = 1;
                break;
            case "voice":
            case "audio":
                saveType = 3;
                break;
            default:
                saveType = 2;
                break;
        }
        String fileName = resolveAttachmentDisplayName(entry);
        String mime = resolveEffectiveMimeType(entry, file);
        MediaController.saveFile(
                file.getAbsolutePath(),
                activity,
                saveType,
                fileName,
                mime,
                savedUri -> {
                    if (savedUri != null) {
                        BulletinFactory.of(this).createSimpleBulletin(
                                R.raw.ic_download,
                                getString(R.string.PatataDeletedMessagesMediaSavedToast)
                        ).show();
                    }
                }
        );
    }

    private void sharePreservedMedia(DeletedMessageEntry entry) {
        Activity activity = getParentActivity();
        if (activity == null || entry == null || !entry.hasPreservedFile()) {
            return;
        }
        try {
            File file = new File(entry.mediaPath);
            Uri uri = getSafeUriForFile(activity, file);
            if (uri == null) {
                return;
            }
            String mime = resolveEffectiveMimeType(entry, file);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType(mime);
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            if (!TextUtils.isEmpty(entry.textContent)) {
                shareIntent.putExtra(Intent.EXTRA_TEXT, entry.textContent);
            }
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(shareIntent, getString(R.string.PatataDeletedMessagesActionShareMedia)));
        } catch (Throwable ignore) {
        }
    }

    private void showMediaInfoDialog(DeletedMessageEntry entry) {
        if (getParentActivity() == null || entry == null) {
            return;
        }
        File file = entry.hasPreservedFile() ? new File(entry.mediaPath) : null;
        String name = resolveAttachmentDisplayName(entry);
        String mime = resolveEffectiveMimeType(entry, file);
        long sizeBytes = file != null && file.length() > 0 ? file.length() : entry.mediaSize;
        String sizeStr = sizeBytes > 0 ? AndroidUtilities.formatFileSize(sizeBytes) : "—";

        StringBuilder msg = new StringBuilder(formatString(
                R.string.PatataDeletedMessagesMediaInfoFormat,
                name,
                mime,
                sizeStr
        ));
        if (entry.mediaWidth > 0 && entry.mediaHeight > 0) {
            msg.append("\n").append(entry.mediaWidth).append(" × ").append(entry.mediaHeight).append(" px");
        }
        if (entry.mediaDuration > 0) {
            msg.append("\n").append(AndroidUtilities.formatShortDuration(entry.mediaDuration));
        }
        if (!entry.hasPreservedFile()) {
            msg.append("\n\n").append(getString(R.string.PatataDeletedMessagesMediaUnavailable));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataDeletedMessagesActionMediaInfo));
        builder.setMessage(msg.toString());
        builder.setPositiveButton(getString(R.string.OK), null);
        showDialog(builder.create());
    }

    private static Uri getSafeUriForFile(Context context, File file) {
        if (context == null || file == null || !file.exists()) {
            return null;
        }
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                return FileProvider.getUriForFile(
                        context,
                        ApplicationLoader.getApplicationId() + ".provider",
                        file
                );
            } else {
                return Uri.fromFile(file);
            }
        } catch (Throwable ignore) {
            return null;
        }
    }

    private String resolveAttachmentDisplayName(DeletedMessageEntry entry) {
        if (entry == null) {
            return "attachment";
        }
        if (!TextUtils.isEmpty(entry.mediaFileName)) {
            return entry.mediaFileName;
        }
        switch (entry.mediaType) {
            case "photo":
                return "IMG_" + entry.messageId + ".jpg";
            case "video":
                return "VID_" + entry.messageId + ".mp4";
            case "gif":
                return "GIF_" + entry.messageId + ".mp4";
            case "voice":
                return "VOICE_" + entry.messageId + ".ogg";
            case "audio":
                return "AUDIO_" + entry.messageId + ".mp3";
            case "sticker":
                return "STICKER_" + entry.messageId + ".webp";
            default:
                return "FILE_" + entry.messageId;
        }
    }

    private static String resolveEffectiveMimeType(DeletedMessageEntry entry, File file) {
        if (entry != null && !TextUtils.isEmpty(entry.mediaMimeType)) {
            return entry.mediaMimeType;
        }
        String name = file != null ? file.getName() : (entry != null ? entry.mediaFileName : "");
        if (!TextUtils.isEmpty(name)) {
            int dot = name.lastIndexOf('.');
            if (dot >= 0 && dot < name.length() - 1) {
                String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
                String mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
                if (!TextUtils.isEmpty(mapped)) {
                    return mapped;
                }
            }
        }
        if (entry != null) {
            switch (entry.mediaType) {
                case "photo":
                    return "image/jpeg";
                case "video":
                case "gif":
                    return "video/mp4";
                case "voice":
                    return "audio/ogg";
                case "audio":
                    return "audio/mpeg";
                case "sticker":
                    return "image/webp";
            }
        }
        return "application/octet-stream";
    }

    private static String resolveFileFormatBadge(DeletedMessageEntry entry) {
        if (entry == null) {
            return "";
        }
        String name = !TextUtils.isEmpty(entry.mediaFileName) ? entry.mediaFileName : entry.mediaPath;
        if (!TextUtils.isEmpty(name)) {
            int dot = name.lastIndexOf('.');
            if (dot >= 0 && dot < name.length() - 1) {
                String ext = name.substring(dot + 1).toUpperCase(Locale.ROOT);
                if (ext.length() <= 6) {
                    return ext;
                }
            }
        }
        if (!TextUtils.isEmpty(entry.mediaMimeType)) {
            int slash = entry.mediaMimeType.indexOf('/');
            if (slash >= 0 && slash < entry.mediaMimeType.length() - 1) {
                return entry.mediaMimeType.substring(slash + 1).toUpperCase(Locale.ROOT);
            }
        }
        return entry.mediaType.toUpperCase(Locale.ROOT);
    }

    private void openConversation(long dialogId) {
        if (dialogId == 0) {
            return;
        }
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(dialogId)) {
            args.putLong("user_id", dialogId);
        } else if (DialogObject.isChatDialog(dialogId)) {
            args.putLong("chat_id", -dialogId);
        } else {
            return;
        }
        presentFragment(new ChatActivity(args));
    }

    private void confirmClearAllHistory() {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataDeletedMessagesClearConfirmTitle));
        builder.setMessage(getString(R.string.PatataDeletedMessagesClearConfirmText));
        builder.setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
            releaseFallbackAudioPlayer();
            PatataDeletedMessagesManager.getInstance().clearAllHistory(currentAccount, () -> {
                previewBitmapCache.evictAll();
                loadData();
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.ic_delete,
                        getString(R.string.PatataDeletedMessagesClearedToast)
                ).show();
            });
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog alertDialog = builder.create();
        showDialog(alertDialog);
        TextView button = (TextView) alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (button != null) {
            button.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        }
    }

    private String resolveDialogTitle(long dialogId) {
        MessagesController mc = MessagesController.getInstance(currentAccount);
        if (DialogObject.isUserDialog(dialogId)) {
            TLRPC.User user = mc.getUser(dialogId);
            if (user != null) {
                String name = UserObject.getUserName(user);
                if (!TextUtils.isEmpty(name)) {
                    return name;
                }
            }
            return "ID " + dialogId;
        } else if (DialogObject.isChatDialog(dialogId)) {
            TLRPC.Chat chat = mc.getChat(-dialogId);
            if (chat != null && !TextUtils.isEmpty(chat.title)) {
                return chat.title;
            }
            return "Chat " + (-dialogId);
        }
        return "Dialog " + dialogId;
    }

    private String resolveSenderName(DeletedMessageEntry entry) {
        if (entry.isOut) {
            return getString(R.string.PatataDeletedMessagesSenderYou);
        }
        long senderId = entry.senderId;
        if (senderId == 0) {
            senderId = entry.dialogId;
        }
        return resolveDialogTitle(senderId);
    }

    private String formatMediaBadge(String mediaType) {
        if (TextUtils.isEmpty(mediaType)) {
            return "";
        }
        switch (mediaType) {
            case "photo":
                return getString(R.string.PatataDeletedMessagesMediaPhoto);
            case "video":
                return getString(R.string.PatataDeletedMessagesMediaVideo);
            case "gif":
                return getString(R.string.PatataDeletedMessagesMediaGif);
            case "voice":
                return getString(R.string.PatataDeletedMessagesMediaVoice);
            case "audio":
                return getString(R.string.PatataDeletedMessagesMediaAudio);
            case "sticker":
                return getString(R.string.PatataDeletedMessagesMediaSticker);
            case "document":
                return getString(R.string.PatataDeletedMessagesMediaDocument);
            case "webpage":
                return getString(R.string.PatataDeletedMessagesMediaWebpage);
            case "poll":
                return getString(R.string.PatataDeletedMessagesMediaPoll);
            default:
                return getString(R.string.PatataDeletedMessagesMediaOther);
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context context;

        ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            DeletedEntryCell cell = new DeletedEntryCell(context);
            cell.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (position >= 0 && position < entries.size()) {
                DeletedEntryCell cell = (DeletedEntryCell) holder.itemView;
                cell.bind(entries.get(position));
            }
        }

        @Override
        public int getItemCount() {
            return entries.size();
        }
    }

    private class DeletedEntryCell extends LinearLayout {

        private final TextView dialogTitleView;
        private final TextView senderView;
        private final TextView mediaBadgeView;
        private final FrameLayout visualPreviewContainer;
        private final ImageView visualPreviewImageView;
        private final BackupImageView visualBackupImageView;
        private final FrameLayout playOverlayView;
        private final TextView visualMetaPillView;
        private final LinearLayout attachmentControlCard;
        private final FrameLayout attachmentActionCircle;
        private final ImageView attachmentActionIcon;
        private final TextView attachmentTitleView;
        private final TextView attachmentSubView;
        private final ImageView saveActionBtn;
        private final ImageView shareActionBtn;
        private final TextView unavailableNoticeView;
        private final TextView bodyTextView;
        private final TextView datesFooterView;

        private DeletedMessageEntry boundEntry;
        private RLottieDrawable currentLottieDrawable;
        private AnimatedFileDrawable currentAnimatedFileDrawable;

        DeletedEntryCell(Context context) {
            super(context);
            setOrientation(VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            setLayoutParams(lp);
            setPadding(dp(14), dp(12), dp(14), dp(12));

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setCornerRadius(dp(12));
            cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            int strokeColor = ColorUtils.setAlphaComponent(
                    Theme.getColor(Theme.key_divider),
                    110
            );
            cardBg.setStroke(dp(1), strokeColor);
            setBackground(cardBg);

            LinearLayout headerRow = new LinearLayout(context);
            headerRow.setOrientation(HORIZONTAL);
            headerRow.setGravity(Gravity.CENTER_VERTICAL);

            dialogTitleView = new TextView(context);
            dialogTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            dialogTitleView.setTypeface(AndroidUtilities.bold());
            dialogTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            dialogTitleView.setSingleLine(true);
            dialogTitleView.setEllipsize(TextUtils.TruncateAt.END);
            headerRow.addView(dialogTitleView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1.0f));

            mediaBadgeView = new TextView(context);
            mediaBadgeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            mediaBadgeView.setTypeface(AndroidUtilities.bold());
            mediaBadgeView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
            mediaBadgeView.setPadding(dp(8), 0, 0, 0);
            headerRow.addView(mediaBadgeView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

            senderView = new TextView(context);
            senderView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            senderView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            senderView.setSingleLine(true);
            senderView.setEllipsize(TextUtils.TruncateAt.END);
            addView(senderView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            // Contenedor de vista previa visual (fotos, vídeos, GIF, stickers)
            visualPreviewContainer = new FrameLayout(context);
            visualPreviewContainer.setVisibility(GONE);
            GradientDrawable previewBg = new GradientDrawable();
            previewBg.setCornerRadius(dp(10));
            previewBg.setColor(ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_windowBackgroundGray), 180));
            visualPreviewContainer.setBackground(previewBg);
            if (Build.VERSION.SDK_INT >= 21) {
                visualPreviewContainer.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(10));
                    }
                });
                visualPreviewContainer.setClipToOutline(true);
            }

            visualPreviewImageView = new ImageView(context);
            visualPreviewImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            visualPreviewContainer.addView(visualPreviewImageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            visualBackupImageView = new BackupImageView(context);
            visualBackupImageView.setRoundRadius(dp(8));
            visualBackupImageView.setVisibility(GONE);
            visualPreviewContainer.addView(visualBackupImageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            playOverlayView = new FrameLayout(context);
            GradientDrawable playCircleBg = new GradientDrawable();
            playCircleBg.setShape(GradientDrawable.OVAL);
            playCircleBg.setColor(0x88000000);
            playOverlayView.setBackground(playCircleBg);
            ImageView playOverlayIcon = new ImageView(context);
            playOverlayIcon.setImageResource(R.drawable.ic_action_play);
            playOverlayIcon.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            playOverlayView.addView(playOverlayIcon, LayoutHelper.createFrame(24, 24, Gravity.CENTER));
            visualPreviewContainer.addView(playOverlayView, LayoutHelper.createFrame(48, 48, Gravity.CENTER));

            visualMetaPillView = new TextView(context);
            visualMetaPillView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            visualMetaPillView.setTypeface(AndroidUtilities.bold());
            visualMetaPillView.setTextColor(0xFFFFFFFF);
            visualMetaPillView.setPadding(dp(8), dp(3), dp(8), dp(3));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setCornerRadius(dp(6));
            pillBg.setColor(0x99000000);
            visualMetaPillView.setBackground(pillBg);
            visualPreviewContainer.addView(visualMetaPillView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START, 8, 8, 8, 8));

            visualPreviewContainer.setOnClickListener(v -> {
                if (boundEntry != null) {
                    handlePrimaryMediaAction(boundEntry);
                }
            });
            addView(visualPreviewContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 190, 0, 0, 0, 8));

            // Barra de archivo adjunto / reproductor de audio y voz / acciones rápidas
            attachmentControlCard = new LinearLayout(context);
            attachmentControlCard.setOrientation(HORIZONTAL);
            attachmentControlCard.setGravity(Gravity.CENTER_VERTICAL);
            attachmentControlCard.setPadding(dp(10), dp(8), dp(8), dp(8));
            attachmentControlCard.setVisibility(GONE);
            GradientDrawable attachBg = new GradientDrawable();
            attachBg.setCornerRadius(dp(10));
            attachBg.setColor(ColorUtils.setAlphaComponent(
                    Theme.getColor(Theme.key_windowBackgroundWhiteValueText),
                    20
            ));
            attachmentControlCard.setBackground(attachBg);

            attachmentActionCircle = new FrameLayout(context);
            GradientDrawable circleDrawable = new GradientDrawable();
            circleDrawable.setShape(GradientDrawable.OVAL);
            circleDrawable.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
            attachmentActionCircle.setBackground(circleDrawable);

            attachmentActionIcon = new ImageView(context);
            attachmentActionIcon.setScaleType(ImageView.ScaleType.CENTER);
            attachmentActionIcon.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            attachmentActionCircle.addView(attachmentActionIcon, LayoutHelper.createFrame(22, 22, Gravity.CENTER));
            attachmentControlCard.addView(attachmentActionCircle, LayoutHelper.createLinear(40, 40, 0, 0, 10, 0));

            LinearLayout attachMetaCol = new LinearLayout(context);
            attachMetaCol.setOrientation(VERTICAL);

            attachmentTitleView = new TextView(context);
            attachmentTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            attachmentTitleView.setTypeface(AndroidUtilities.bold());
            attachmentTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            attachmentTitleView.setSingleLine(true);
            attachmentTitleView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            attachMetaCol.addView(attachmentTitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            attachmentSubView = new TextView(context);
            attachmentSubView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            attachmentSubView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            attachmentSubView.setSingleLine(true);
            attachmentSubView.setEllipsize(TextUtils.TruncateAt.END);
            attachMetaCol.addView(attachmentSubView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            attachmentControlCard.addView(attachMetaCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1.0f, 0, 0, 6, 0));

            int iconTint = Theme.getColor(Theme.key_windowBackgroundWhiteValueText);

            saveActionBtn = new ImageView(context);
            saveActionBtn.setScaleType(ImageView.ScaleType.CENTER);
            saveActionBtn.setImageResource(R.drawable.msg_download);
            saveActionBtn.setColorFilter(new PorterDuffColorFilter(iconTint, PorterDuff.Mode.SRC_IN));
            saveActionBtn.setContentDescription(getString(R.string.PatataDeletedMessagesActionSaveMedia));
            saveActionBtn.setBackground(Theme.createSelectorDrawable(ColorUtils.setAlphaComponent(iconTint, 40), 1));
            saveActionBtn.setOnClickListener(v -> {
                if (boundEntry != null) {
                    savePreservedMediaToDevice(boundEntry);
                }
            });
            attachmentControlCard.addView(saveActionBtn, LayoutHelper.createLinear(36, 36, 0, 0, 2, 0));

            shareActionBtn = new ImageView(context);
            shareActionBtn.setScaleType(ImageView.ScaleType.CENTER);
            shareActionBtn.setImageResource(R.drawable.media_share);
            shareActionBtn.setColorFilter(new PorterDuffColorFilter(iconTint, PorterDuff.Mode.SRC_IN));
            shareActionBtn.setContentDescription(getString(R.string.PatataDeletedMessagesActionShareMedia));
            shareActionBtn.setBackground(Theme.createSelectorDrawable(ColorUtils.setAlphaComponent(iconTint, 40), 1));
            shareActionBtn.setOnClickListener(v -> {
                if (boundEntry != null) {
                    sharePreservedMedia(boundEntry);
                }
            });
            attachmentControlCard.addView(shareActionBtn, LayoutHelper.createLinear(36, 36));

            attachmentControlCard.setOnClickListener(v -> {
                if (boundEntry != null) {
                    handlePrimaryMediaAction(boundEntry);
                }
            });
            addView(attachmentControlCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            // Indicador cuando el archivo multimedia no pudo conservarse o ya no existe
            unavailableNoticeView = new TextView(context);
            unavailableNoticeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            unavailableNoticeView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            unavailableNoticeView.setPadding(dp(10), dp(8), dp(10), dp(8));
            unavailableNoticeView.setVisibility(GONE);
            GradientDrawable unavailBg = new GradientDrawable();
            unavailBg.setCornerRadius(dp(8));
            unavailBg.setColor(ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_windowBackgroundGray), 200));
            unavailableNoticeView.setBackground(unavailBg);
            addView(unavailableNoticeView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            bodyTextView = new TextView(context);
            bodyTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            bodyTextView.setLineSpacing(dp(2), 1.0f);
            bodyTextView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(bodyTextView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            datesFooterView = new TextView(context);
            datesFooterView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            datesFooterView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText4));
            addView(datesFooterView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            recycleVisualDrawables();
        }

        private void recycleVisualDrawables() {
            if (currentLottieDrawable != null) {
                currentLottieDrawable.stop();
                currentLottieDrawable.recycle(true);
                currentLottieDrawable = null;
            }
            if (currentAnimatedFileDrawable != null) {
                currentAnimatedFileDrawable.stop();
                currentAnimatedFileDrawable.recycle();
                currentAnimatedFileDrawable = null;
            }
            if (visualBackupImageView != null) {
                visualBackupImageView.getImageReceiver().clearImage();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            RecyclerView.LayoutParams params = (RecyclerView.LayoutParams) getLayoutParams();
            if (params != null) {
                params.bottomMargin = dp(10);
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }

        void bind(DeletedMessageEntry entry) {
            this.boundEntry = entry;
            String chatTitle = resolveDialogTitle(entry.dialogId);
            dialogTitleView.setText(chatTitle + "  #" + entry.messageId);

            String senderName = resolveSenderName(entry);
            senderView.setText(formatString(R.string.PatataDeletedMessagesSenderPrefix, senderName));

            boolean hasMediaVisualOrControl = entry.hasPreservedFile() || entry.hasPreservedThumb()
                    || "photo".equals(entry.mediaType)
                    || "sticker".equals(entry.mediaType)
                    || "video".equals(entry.mediaType)
                    || "gif".equals(entry.mediaType)
                    || "voice".equals(entry.mediaType)
                    || "audio".equals(entry.mediaType)
                    || "document".equals(entry.mediaType);
            String badge = formatMediaBadge(entry.mediaType);
            if (!TextUtils.isEmpty(badge) && !hasMediaVisualOrControl) {
                mediaBadgeView.setText(badge);
                mediaBadgeView.setVisibility(VISIBLE);
            } else {
                mediaBadgeView.setVisibility(GONE);
            }

            bindMediaSection(entry);

            if (!TextUtils.isEmpty(entry.textContent)) {
                bodyTextView.setText(entry.textContent);
                bodyTextView.setVisibility(VISIBLE);
            } else {
                bodyTextView.setText("");
                bodyTextView.setVisibility(GONE);
            }

            long deletedSec = entry.deletedAtMs > 0
                    ? (entry.deletedAtMs / 1000L)
                    : (entry.capturedAtMs / 1000L);
            String deletedFormatted = LocaleController.formatDateTime(deletedSec, true);
            String sentFormatted = entry.messageDate > 0
                    ? LocaleController.formatDateTime(entry.messageDate, true)
                    : deletedFormatted;

            String footer = formatString(R.string.PatataDeletedMessagesOriginalDate, sentFormatted)
                    + "  •  "
                    + formatString(R.string.PatataDeletedMessagesDeletedAt, deletedFormatted);
            datesFooterView.setText(footer);
        }

        private void bindMediaSection(DeletedMessageEntry entry) {
            visualPreviewContainer.setVisibility(GONE);
            attachmentControlCard.setVisibility(GONE);
            unavailableNoticeView.setVisibility(GONE);

            if (entry == null || !entry.hasMediaAttachment()) {
                return;
            }

            boolean hasFile = entry.hasPreservedFile();
            boolean hasThumb = entry.hasPreservedThumb();
            boolean isVisualType = "photo".equals(entry.mediaType)
                    || "video".equals(entry.mediaType)
                    || "gif".equals(entry.mediaType)
                    || "sticker".equals(entry.mediaType);

            if (isVisualType && (hasFile || hasThumb)) {
                bindVisualPreview(entry, hasFile);
            }

            if (hasFile) {
                attachmentControlCard.setVisibility(VISIBLE);
                attachmentTitleView.setText(resolveAttachmentDisplayName(entry));
                refreshPlaybackUi();
            } else {
                unavailableNoticeView.setVisibility(VISIBLE);
                StringBuilder sb = new StringBuilder("⚠ ")
                        .append(getString(R.string.PatataDeletedMessagesMediaUnavailable));
                if (!TextUtils.isEmpty(entry.mediaFileName)) {
                    sb.append(" (").append(entry.mediaFileName);
                    if (entry.mediaSize > 0) {
                        sb.append(" • ").append(AndroidUtilities.formatFileSize(entry.mediaSize));
                    }
                    sb.append(")");
                }
                unavailableNoticeView.setText(sb.toString());
            }
        }

        void refreshPlaybackUi() {
            if (boundEntry == null || !boundEntry.hasPreservedFile()) {
                return;
            }
            boolean isAudioOrVoice = "voice".equals(boundEntry.mediaType) || "audio".equals(boundEntry.mediaType);
            if (isAudioOrVoice) {
                boolean playing = isEntryPlayingAudio(boundEntry);
                attachmentActionIcon.setImageResource(playing ? R.drawable.ic_action_pause : R.drawable.ic_action_play);
            } else {
                attachmentActionIcon.setImageResource(R.drawable.msg_openin);
            }
            attachmentSubView.setText(buildAttachmentSubtitle(boundEntry));
        }

        private String buildAttachmentSubtitle(DeletedMessageEntry entry) {
            ArrayList<String> parts = new ArrayList<>(3);
            String formatBadge = resolveFileFormatBadge(entry);
            if (!TextUtils.isEmpty(formatBadge)) {
                parts.add(formatBadge);
            }
            if (entry.mediaDuration > 0) {
                MessageObject playing = MediaController.getInstance().getPlayingMessageObject();
                if (playing != null && playing.getId() == entry.messageId && playing.getDialogId() == entry.dialogId) {
                    parts.add(AndroidUtilities.formatShortDuration(playing.audioProgressSec)
                            + " / " + AndroidUtilities.formatShortDuration(entry.mediaDuration));
                } else {
                    parts.add(AndroidUtilities.formatShortDuration(entry.mediaDuration));
                }
            }
            if (entry.mediaWidth > 0 && entry.mediaHeight > 0 && !"sticker".equals(entry.mediaType)) {
                parts.add(entry.mediaWidth + "×" + entry.mediaHeight);
            }
            long sizeBytes = entry.mediaSize;
            if (sizeBytes <= 0 && !TextUtils.isEmpty(entry.mediaPath)) {
                try {
                    sizeBytes = new File(entry.mediaPath).length();
                } catch (Throwable ignore) {
                }
            }
            if (sizeBytes > 0) {
                parts.add(AndroidUtilities.formatFileSize(sizeBytes));
            }
            return TextUtils.join(" • ", parts);
        }

        private void bindVisualPreview(DeletedMessageEntry entry, boolean hasMainFile) {
            recycleVisualDrawables();
            final String cacheKey = (hasMainFile ? entry.mediaPath : entry.mediaThumbPath) + "_" + entry.mediaType;
            boolean isSticker = "sticker".equals(entry.mediaType);
            boolean isVideoOrGif = "video".equals(entry.mediaType) || "gif".equals(entry.mediaType);

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) visualPreviewContainer.getLayoutParams();
            if (lp != null) {
                lp.height = dp(isSticker ? 150 : 190);
                visualPreviewContainer.setLayoutParams(lp);
            }
            playOverlayView.setVisibility(isVideoOrGif && hasMainFile ? VISIBLE : GONE);

            String pillText = buildAttachmentSubtitle(entry);
            if (!TextUtils.isEmpty(pillText)) {
                visualMetaPillView.setText(pillText);
                visualMetaPillView.setVisibility(VISIBLE);
            } else {
                visualMetaPillView.setVisibility(GONE);
            }

            visualPreviewContainer.setVisibility(VISIBLE);

            if (isSticker && hasMainFile && !TextUtils.isEmpty(entry.mediaPath)) {
                String lower = entry.mediaPath.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".tgs")) {
                    try {
                        currentLottieDrawable = new RLottieDrawable(new File(entry.mediaPath), null, dp(140), dp(140), null, false, null, 0, false);
                        visualBackupImageView.setImageDrawable(currentLottieDrawable);
                        currentLottieDrawable.start();
                        visualBackupImageView.setVisibility(VISIBLE);
                        visualPreviewImageView.setVisibility(GONE);
                        return;
                    } catch (Throwable ignore) {
                    }
                } else if (lower.endsWith(".webm")) {
                    try {
                        currentAnimatedFileDrawable = new AnimatedFileDrawable(new File(entry.mediaPath), true, 0L, 0, null, null, null, 0L, currentAccount, true, null);
                        currentAnimatedFileDrawable.setIsWebmSticker(true);
                        visualBackupImageView.setImageDrawable(currentAnimatedFileDrawable);
                        currentAnimatedFileDrawable.start();
                        visualBackupImageView.setVisibility(VISIBLE);
                        visualPreviewImageView.setVisibility(GONE);
                        return;
                    } catch (Throwable ignore) {
                    }
                } else {
                    visualBackupImageView.setVisibility(VISIBLE);
                    visualPreviewImageView.setVisibility(GONE);
                    visualBackupImageView.setImage(ImageLocation.getForPath(entry.mediaPath), "140_140", (android.graphics.drawable.Drawable) null, null);
                    return;
                }
            }

            visualBackupImageView.setVisibility(GONE);
            visualPreviewImageView.setVisibility(VISIBLE);
            visualPreviewImageView.setScaleType(isSticker ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);

            Bitmap cached = previewBitmapCache.get(cacheKey);
            if (cached != null && !cached.isRecycled()) {
                visualPreviewImageView.setImageBitmap(cached);
                return;
            }

            visualPreviewImageView.setImageDrawable(null);
            final long expectedRowId = entry.rowId;
            Utilities.globalQueue.postRunnable(() -> {
                Bitmap loaded = decodePreviewBitmapSync(entry);
                if (loaded != null) {
                    previewBitmapCache.put(cacheKey, loaded);
                    AndroidUtilities.runOnUIThread(() -> {
                        if (boundEntry != null && boundEntry.rowId == expectedRowId) {
                            visualPreviewImageView.setImageBitmap(loaded);
                        }
                    });
                }
            });
        }

        private Bitmap decodePreviewBitmapSync(DeletedMessageEntry entry) {
            try {
                if (entry.hasPreservedFile()) {
                    if ("video".equals(entry.mediaType)
                            || "gif".equals(entry.mediaType)
                            || entry.mediaPath.toLowerCase(Locale.ROOT).endsWith(".mp4")
                            || entry.mediaPath.toLowerCase(Locale.ROOT).endsWith(".webm")) {
                        Bitmap vb = SendMessagesHelper.createVideoThumbnail(
                                entry.mediaPath,
                                MediaStore.Video.Thumbnails.MINI_KIND
                        );
                        if (vb != null) {
                            return vb;
                        }
                    }
                    Bitmap ib = ImageLoader.loadBitmap(entry.mediaPath, null, 800, 800, false);
                    if (ib != null) {
                        return ib;
                    }
                    Bitmap df = BitmapFactory.decodeFile(entry.mediaPath);
                    if (df != null) {
                        return df;
                    }
                }
                if (entry.hasPreservedThumb()) {
                    Bitmap b = ImageLoader.loadBitmap(entry.mediaThumbPath, null, 640, 640, false);
                    if (b != null) {
                        return b;
                    }
                    return BitmapFactory.decodeFile(entry.mediaThumbPath);
                }
            } catch (Throwable ignore) {
            }
            return null;
        }
    }
}
