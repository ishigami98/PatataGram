package org.telegram.messenger.patatagram.translation;

/**
 * Contrato común para proveedores de traducción en PatataGram.
 * Permite añadir futuros proveedores (DeepL, LibreTranslate, modelos locales) sin acoplar la UI.
 */
public interface TranslationProvider {

    interface CancellableTask {
        void cancel();
    }

    interface Callback {
        void onSuccess(TranslationResult result);
        void onError(TranslationError error);
    }

    /**
     * Identificador único persistente del proveedor (ej. "google_web", "telegram_native").
     */
    String getId();

    /**
     * Indica si el texto se envía a un servicio externo a Telegram.
     */
    boolean isExternalService();

    /**
     * Ejecuta la traducción de forma asíncrona y devuelve un manejador de cancelación.
     */
    CancellableTask translate(TranslationRequest request, Callback callback);
}
