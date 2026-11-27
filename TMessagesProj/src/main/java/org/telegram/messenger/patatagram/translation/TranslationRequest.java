package org.telegram.messenger.patatagram.translation;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * Solicitud inmutable para el sistema de traducción integrado de PatataGram.
 */
public final class TranslationRequest {

    public final CharSequence originalText;
    public final String sourceLanguage;
    public final String targetLanguage;
    public final String providerId;
    public final int currentAccount;
    public final TLRPC.InputPeer peer;
    public final int messageId;
    public final ArrayList<TLRPC.MessageEntity> entities;
    public final boolean bypassCache;

    public TranslationRequest(
            CharSequence originalText,
            String sourceLanguage,
            String targetLanguage,
            String providerId,
            int currentAccount,
            TLRPC.InputPeer peer,
            int messageId,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean bypassCache
    ) {
        this.originalText = originalText != null ? originalText : "";
        this.sourceLanguage = (sourceLanguage == null || sourceLanguage.trim().isEmpty() || "und".equalsIgnoreCase(sourceLanguage))
                ? "auto"
                : sourceLanguage.trim();
        this.targetLanguage = targetLanguage != null ? targetLanguage.trim() : "es";
        this.providerId = providerId;
        this.currentAccount = currentAccount;
        this.peer = peer;
        this.messageId = messageId;
        this.entities = entities;
        this.bypassCache = bypassCache;
    }

    public String getPlainText() {
        return originalText.toString();
    }
}
