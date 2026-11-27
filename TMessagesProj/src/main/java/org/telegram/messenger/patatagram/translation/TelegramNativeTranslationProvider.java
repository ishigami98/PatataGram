package org.telegram.messenger.patatagram.translation;

import android.text.TextUtils;

import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Proveedor secundario de traducción basado en el método nativo MTProto de Telegram
 * ({@link TLRPC.TL_messages_translateText}).
 *
 * Permite aprovechar la infraestructura oficial de Telegram cuando la cuenta/servidor lo habilita,
 * gestionando de forma controlada las restricciones de cuota o desactivación del servidor.
 */
public final class TelegramNativeTranslationProvider implements TranslationProvider {

    @Override
    public String getId() {
        return PatataConfig.PROVIDER_TELEGRAM_NATIVE;
    }

    @Override
    public boolean isExternalService() {
        return false;
    }

    @Override
    public CancellableTask translate(TranslationRequest request, Callback callback) {
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AtomicInteger requestToken = new AtomicInteger(0);
        final int account = request.currentAccount;

        final String plainText = request.getPlainText();
        if (TextUtils.isEmpty(plainText) || TextUtils.isEmpty(plainText.trim())) {
            callback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_TEXT));
            return () -> {};
        }

        TLRPC.TL_messages_translateText req = new TLRPC.TL_messages_translateText();
        req.to_lang = PatataConfig.normalizeLanguageCode(request.targetLanguage);

        if (request.peer != null && request.messageId > 0) {
            req.flags |= 1;
            req.peer = request.peer;
            req.id.add(request.messageId);
        } else {
            req.flags |= 2;
            TLRPC.TL_textWithEntities textWithEntities = new TLRPC.TL_textWithEntities();
            textWithEntities.text = plainText;
            if (request.entities != null && !request.entities.isEmpty()) {
                textWithEntities.entities = request.entities;
            }
            req.text.add(textWithEntities);
        }

        int reqId = ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> {
            if (cancelled.get()) {
                return;
            }
            if (err != null) {
                callback.onError(mapTelegramError(err));
                return;
            }
            if (!(res instanceof TLRPC.TL_messages_translateResult)) {
                callback.onError(TranslationError.of(TranslationError.ErrorType.PARSE_ERROR));
                return;
            }
            TLRPC.TL_messages_translateResult translateResult = (TLRPC.TL_messages_translateResult) res;
            if (translateResult.result == null || translateResult.result.isEmpty()) {
                callback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
                return;
            }

            StringBuilder combined = new StringBuilder();
            for (int i = 0; i < translateResult.result.size(); i++) {
                TLRPC.TL_textWithEntities item = translateResult.result.get(i);
                if (item != null && !TextUtils.isEmpty(item.text)) {
                    if (combined.length() > 0) {
                        combined.append('\n');
                    }
                    combined.append(item.text);
                }
            }

            String finalTranslated = combined.toString().trim();
            if (finalTranslated.isEmpty()) {
                callback.onError(TranslationError.of(TranslationError.ErrorType.EMPTY_RESPONSE));
                return;
            }

            TranslationResult result = new TranslationResult(
                    plainText,
                    finalTranslated,
                    request.sourceLanguage,
                    request.targetLanguage,
                    getId(),
                    false,
                    System.currentTimeMillis()
            );
            callback.onSuccess(result);
        });

        requestToken.set(reqId);

        return () -> {
            if (cancelled.compareAndSet(false, true)) {
                int token = requestToken.get();
                if (token != 0) {
                    ConnectionsManager.getInstance(account).cancelRequest(token, true);
                }
            }
        };
    }

    private static TranslationError mapTelegramError(TLRPC.TL_error error) {
        if (error == null) {
            return TranslationError.of(TranslationError.ErrorType.UNKNOWN);
        }
        String text = error.text != null ? error.text : "";
        if (text.contains("TRANSLATIONS_DISABLED")
                || text.contains("TRANSLATE_DISABLED")
                || text.contains("PEER_ID_INVALID")
                || text.contains("MSG_ID_INVALID")) {
            return TranslationError.ofRpc(TranslationError.ErrorType.SERVER_RESTRICTED, error.code, text);
        }
        if (text.contains("FLOOD_WAIT")
                || text.contains("QUOTA_EXCEEDED")
                || error.code == 420
                || error.code == 429) {
            return TranslationError.ofRpc(TranslationError.ErrorType.RATE_LIMITED, error.code, text);
        }
        if (text.contains("TIMEOUT") || error.code == -1000) {
            return TranslationError.ofRpc(TranslationError.ErrorType.TIMEOUT, error.code, text);
        }
        return TranslationError.ofRpc(TranslationError.ErrorType.SERVER_RESTRICTED, error.code, text);
    }
}
