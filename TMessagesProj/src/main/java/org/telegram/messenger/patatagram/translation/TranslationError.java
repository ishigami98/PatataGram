package org.telegram.messenger.patatagram.translation;

/**
 * Clasificación estructurada de errores de traducción.
 * Por privacidad, nunca almacena ni incluye el texto del mensaje original.
 */
public final class TranslationError {

    public enum ErrorType {
        EMPTY_TEXT,
        NETWORK_ERROR,
        TIMEOUT,
        RATE_LIMITED,
        SERVER_RESTRICTED,
        PARSE_ERROR,
        EMPTY_RESPONSE,
        CANCELLED,
        UNKNOWN
    }

    public final ErrorType type;
    public final int statusCode;
    public final String technicalCode;

    public TranslationError(ErrorType type, int statusCode, String technicalCode) {
        this.type = type != null ? type : ErrorType.UNKNOWN;
        this.statusCode = statusCode;
        this.technicalCode = technicalCode;
    }

    public static TranslationError of(ErrorType type) {
        return new TranslationError(type, 0, null);
    }

    public static TranslationError ofHttp(ErrorType type, int httpCode) {
        return new TranslationError(type, httpCode, "HTTP_" + httpCode);
    }

    public static TranslationError ofRpc(ErrorType type, int rpcCode, String rpcText) {
        return new TranslationError(type, rpcCode, rpcText);
    }
}
