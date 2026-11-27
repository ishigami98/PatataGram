package org.telegram.messenger.patatagram;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.URLSpanNoUnderline;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controlador de presentación para ocultar visualmente mensajes de usuarios bloqueados
 * en grupos y supergrupos (estilo Discord).
 *
 * Características:
 * - Opera exclusivamente en la capa de presentación (MessageObject / ChatMessageCell).
 * - Nunca elimina ni modifica el mensaje original en SQLite (MessagesStorage) ni en el servidor.
 * - Muestra el aviso discreto «Mensaje de usuario bloqueado» con enlace directo «Mostrar mensaje»
 *   y opción en el menú contextual para revelar u ocultar mensajes individuales bajo demanda.
 * - Si un usuario es desbloqueado (NotificationCenter.blockedUsersDidLoad), sus mensajes vuelven
 *   automáticamente a su estado normal.
 */
public final class PatataBlockedUsersController {

    public static final String REVEAL_URL_SCHEME = "patata://reveal_blocked_msg";
    public static final String LEGACY_REVEAL_URL_SCHEME = "yulex://reveal_blocked_msg";
    private static final String PREF_BLOCKED_CACHE_PREFIX = "patata_blocked_peers_cache_";

    public static boolean isRevealBlockedUrl(String url) {
        return REVEAL_URL_SCHEME.equals(url) || LEGACY_REVEAL_URL_SCHEME.equals(url);
    }

    private static final PatataBlockedUsersController INSTANCE = new PatataBlockedUsersController();

    private final Set<String> revealedMessageKeys = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ConcurrentHashMap<Integer, Set<Long>> cachedBlockedByAccount = new ConcurrentHashMap<>();
    private final Set<Integer> requestedInitialSyncAccounts = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private PatataBlockedUsersController() {
    }

    public static PatataBlockedUsersController getInstance() {
        return INSTANCE;
    }

    /**
     * Solicita una sincronización inicial de usuarios bloqueados para la cuenta indicada
     * si aún no se ha cargado en la sesión actual y no estamos en suspensión profunda.
     */
    public void ensureBlockedPeersLoaded(final int account) {
        if (!PatataConfig.isHideBlockedUsersInGroupsEnabled()) {
            return;
        }
        getOrLoadCachedSet(account);
        if (requestedInitialSyncAccounts.add(account)) {
            AndroidUtilities.runOnUIThread(() -> {
                if (PatataBackgroundManager.getInstance().isCurrentlyRestrictedInBackground()) {
                    requestedInitialSyncAccounts.remove(account);
                    return;
                }
                MessagesController mc = MessagesController.getInstance(account);
                if (mc != null && mc.blockePeers.size() == 0) {
                    mc.getBlockedPeers(true);
                } else {
                    onBlockedPeersUpdated(account);
                }
            });
        }
    }

    /**
     * Sincroniza la caché en memoria y preferencias cuando Telegram notifica blockedUsersDidLoad.
     */
    public void onBlockedPeersUpdated(final int account) {
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null || mc.blockePeers == null) {
            return;
        }
        LongSparseIntArray blockePeers = mc.blockePeers;
        Set<Long> updated = Collections.newSetFromMap(new ConcurrentHashMap<>());
        StringBuilder sb = new StringBuilder();
        for (int i = 0, n = blockePeers.size(); i < n; i++) {
            long peerId = blockePeers.keyAt(i);
            int value = blockePeers.valueAt(i);
            if (value == 1 && peerId > 0) {
                updated.add(peerId);
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(peerId);
            }
        }
        cachedBlockedByAccount.put(account, updated);
        SharedPreferences prefs = PatataConfig.getPreferences();
        if (prefs != null) {
            prefs.edit().putString(PREF_BLOCKED_CACHE_PREFIX + account, sb.toString()).apply();
        }
    }

    public boolean isUserBlocked(int account, long userId) {
        if (userId <= 0) {
            return false;
        }
        MessagesController mc = MessagesController.getInstance(account);
        if (mc != null && mc.blockePeers != null && mc.blockePeers.size() > 0) {
            int idx = mc.blockePeers.indexOfKey(userId);
            return idx >= 0 && mc.blockePeers.valueAt(idx) == 1;
        }
        Set<Long> cached = getOrLoadCachedSet(account);
        return cached != null && cached.contains(userId);
    }

    public boolean isGroupOrSupergroupMessageFromBlockedUser(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        if (messageObject.messageOwner instanceof TLRPC.TL_messageService) {
            return false;
        }
        if (messageObject.isOut() || messageObject.isOutOwner() || messageObject.isSponsored()) {
            return false;
        }
        long dialogId = messageObject.getDialogId();
        if (!DialogObject.isChatDialog(dialogId)) {
            return false;
        }
        int account = messageObject.currentAccount;
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
        if (chat != null && ChatObject.isChannelAndNotMegaGroup(chat)) {
            return false;
        }
        long senderId = messageObject.getSenderId();
        if (senderId <= 0 || senderId == UserConfig.getInstance(account).getClientUserId()) {
            return false;
        }
        return isUserBlocked(account, senderId);
    }

    public boolean shouldMaskMessage(MessageObject messageObject) {
        if (!PatataConfig.isHideBlockedUsersInGroupsEnabled()) {
            return false;
        }
        if (!isGroupOrSupergroupMessageFromBlockedUser(messageObject)) {
            return false;
        }
        return !isMessageRevealed(messageObject);
    }

    public boolean isMessageRevealed(MessageObject messageObject) {
        if (messageObject == null) {
            return false;
        }
        return revealedMessageKeys.contains(buildMessageKey(messageObject));
    }

    public void revealMessage(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        revealedMessageKeys.add(buildMessageKey(messageObject));
    }

    public void hideMessage(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        revealedMessageKeys.remove(buildMessageKey(messageObject));
    }

    public void toggleMessageReveal(MessageObject messageObject) {
        if (messageObject == null) {
            return;
        }
        String key = buildMessageKey(messageObject);
        if (revealedMessageKeys.contains(key)) {
            revealedMessageKeys.remove(key);
        } else {
            revealedMessageKeys.add(key);
        }
    }

    public void clearRevealedMessages() {
        revealedMessageKeys.clear();
    }

    public CharSequence buildMaskedMessageCharSequence(boolean includeActionLink) {
        String notice = "🚫 " + LocaleController.getString(R.string.PatataBlockedUserMaskedNotice);
        SpannableStringBuilder ssb = new SpannableStringBuilder(notice);
        ssb.setSpan(new StyleSpan(Typeface.ITALIC), 0, notice.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        if (includeActionLink) {
            String separator = "  •  ";
            String action = LocaleController.getString(R.string.PatataBlockedUserShowMessage);
            int linkStart = ssb.length() + separator.length();
            ssb.append(separator).append(action);
            ssb.setSpan(
                    new URLSpanNoUnderline(REVEAL_URL_SCHEME),
                    linkStart,
                    ssb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            ssb.setSpan(
                    new StyleSpan(Typeface.BOLD),
                    linkStart,
                    ssb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
        return ssb;
    }

    private Set<Long> getOrLoadCachedSet(int account) {
        Set<Long> existing = cachedBlockedByAccount.get(account);
        if (existing != null) {
            return existing;
        }
        Set<Long> loaded = Collections.newSetFromMap(new ConcurrentHashMap<>());
        SharedPreferences prefs = PatataConfig.getPreferences();
        if (prefs != null) {
            String csv = prefs.getString(PREF_BLOCKED_CACHE_PREFIX + account, "");
            if (!TextUtils.isEmpty(csv)) {
                String[] parts = csv.split(",");
                for (String p : parts) {
                    try {
                        long id = Long.parseLong(p.trim());
                        if (id > 0) {
                            loaded.add(id);
                        }
                    } catch (NumberFormatException ignore) {
                    }
                }
            }
        }
        cachedBlockedByAccount.put(account, loaded);
        return loaded;
    }

    private static String buildMessageKey(MessageObject messageObject) {
        return messageObject.currentAccount + "_" + messageObject.getDialogId() + "_" + messageObject.getId();
    }
}
