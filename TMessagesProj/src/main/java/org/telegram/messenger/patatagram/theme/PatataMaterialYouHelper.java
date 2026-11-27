package org.telegram.messenger.patatagram.theme;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.util.SparseIntArray;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

/**
 * Motor de extracción y mapeo dinámico de la paleta Material You (Monet) de Android 12+ (API 31+).
 *
 * Lee los colores del sistema operativo (system_accent1_*, system_neutral1_*, system_neutral2_*)
 * y los mapea a las claves internas de Theme.key_* de Telegram para ofrecer una experiencia
 * armónica con los colores dinámicos del fondo de pantalla sin alterar la arquitectura
 * ni las paletas existentes de Twilight ni Cotton Candy.
 */
public final class PatataMaterialYouHelper {

    private PatataMaterialYouHelper() {
    }

    /**
     * Comprueba si el dispositivo actual soporta la paleta dinámica Material You (Android 12 / API 31 o superior).
     */
    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    /**
     * Obtiene un color dinámico del sistema Android por su nombre interno de recurso de Monet.
     */
    @TargetApi(Build.VERSION_CODES.S)
    public static int getSystemColor(Context context, String name, int fallback) {
        if (context == null || !isSupported()) {
            return fallback;
        }
        try {
            int resId = context.getResources().getIdentifier(name, "color", "android");
            if (resId != 0) {
                return context.getColor(resId);
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    /**
     * Construye y devuelve un SparseIntArray con las claves Theme.key_* mapeadas a los colores
     * dinámicos del sistema para el modo claro u oscuro.
     */
    public static SparseIntArray getMaterialYouColors(Context context, boolean isDark) {
        SparseIntArray colors = new SparseIntArray();
        if (context == null || !isSupported()) {
            return colors;
        }

        if (isDark) {
            // MODO OSCURO (Monet Dark)
            int bgDefault = getSystemColor(context, "system_neutral1_900", 0xFF141218);
            int bgSurface = getSystemColor(context, "system_neutral1_800", 0xFF211F26);
            int bgDarkest = getSystemColor(context, "system_neutral1_1000", 0xFF000000);

            int textPrimary = getSystemColor(context, "system_neutral1_50", 0xFFE6E1E5);
            int textSecondary = getSystemColor(context, "system_neutral2_300", 0xFFCAC4D0);
            int textHint = getSystemColor(context, "system_neutral2_500", 0xFF938F99);

            int accentPrimary = getSystemColor(context, "system_accent1_200", 0xFFD0BCFF);
            int accentSecondary = getSystemColor(context, "system_accent1_300", 0xFFCCC2DC);
            int accentContainer = getSystemColor(context, "system_accent1_700", 0xFF4F378B);
            int accentContainerDark = getSystemColor(context, "system_accent1_800", 0xFF381E72);

            int dividerColor = getSystemColor(context, "system_neutral2_700", 0xFF49454F);

            // Ventanas, diálogos y fondos
            colors.put(Theme.key_windowBackgroundWhite, bgDefault);
            colors.put(Theme.key_windowBackgroundGray, bgDarkest);
            colors.put(Theme.key_dialogBackground, bgSurface);
            colors.put(Theme.key_dialogBackgroundGray, bgDarkest);

            // Barra de acción superior (ActionBar)
            colors.put(Theme.key_actionBarDefault, bgDefault);
            colors.put(Theme.key_actionBarDefaultTitle, textPrimary);
            colors.put(Theme.key_actionBarDefaultIcon, textPrimary);
            colors.put(Theme.key_actionBarDefaultSelector, accentContainerDark);
            colors.put(Theme.key_actionBarDefaultSubmenuBackground, bgSurface);
            colors.put(Theme.key_actionBarDefaultSubmenuItem, textPrimary);
            colors.put(Theme.key_actionBarDefaultSubmenuItemIcon, textSecondary);
            colors.put(Theme.key_actionBarDefaultSubmenuSeparator, dividerColor);

            // Textos en listas y opciones
            colors.put(Theme.key_windowBackgroundWhiteBlackText, textPrimary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText, textSecondary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText2, textSecondary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText3, textHint);
            colors.put(Theme.key_windowBackgroundWhiteGrayText4, textHint);
            colors.put(Theme.key_windowBackgroundWhiteHintText, textHint);
            colors.put(Theme.key_windowBackgroundWhiteValueText, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueHeader, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText2, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText3, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText4, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueButton, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueIcon, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteGrayIcon, textSecondary);

            // Burbujas de chat
            colors.put(Theme.key_chat_outBubble, accentContainer);
            colors.put(Theme.key_chat_outBubbleSelected, accentContainerDark);
            colors.put(Theme.key_chat_inBubble, bgSurface);
            colors.put(Theme.key_chat_inBubbleSelected, dividerColor);
            colors.put(Theme.key_chat_messageTextIn, textPrimary);
            colors.put(Theme.key_chat_messageTextOut, textPrimary);

            // Botones de acción flotantes (FAB) y controles
            colors.put(Theme.key_chats_actionBackground, accentPrimary);
            colors.put(Theme.key_chats_actionIcon, bgDarkest);
            colors.put(Theme.key_switchTrack, dividerColor);
            colors.put(Theme.key_switchTrackChecked, accentPrimary);
            colors.put(Theme.key_switch2Track, dividerColor);
            colors.put(Theme.key_switch2TrackChecked, accentPrimary);

            // Separadores y bordes
            colors.put(Theme.key_divider, dividerColor);
        } else {
            // MODO CLARO (Monet Light)
            int bgDefault = getSystemColor(context, "system_neutral1_10", 0xFFFEF7FF);
            int bgSurface = getSystemColor(context, "system_neutral1_50", 0xFFF7F2FA);
            int bgGray = getSystemColor(context, "system_neutral1_100", 0xFFECE6F0);

            int textPrimary = getSystemColor(context, "system_neutral1_900", 0xFF1D1B20);
            int textSecondary = getSystemColor(context, "system_neutral2_700", 0xFF49454F);
            int textHint = getSystemColor(context, "system_neutral2_500", 0xFF79747E);

            int accentPrimary = getSystemColor(context, "system_accent1_600", 0xFF6750A4);
            int accentSecondary = getSystemColor(context, "system_accent1_500", 0xFF7F67BE);
            int accentContainer = getSystemColor(context, "system_accent1_100", 0xFFEADDFF);
            int accentContainerLight = getSystemColor(context, "system_accent1_50", 0xFFF3EDF7);

            int dividerColor = getSystemColor(context, "system_neutral2_200", 0xFFCAC4D0);

            // Ventanas, diálogos y fondos
            colors.put(Theme.key_windowBackgroundWhite, bgDefault);
            colors.put(Theme.key_windowBackgroundGray, bgGray);
            colors.put(Theme.key_dialogBackground, bgSurface);
            colors.put(Theme.key_dialogBackgroundGray, bgGray);

            // Barra de acción superior (ActionBar)
            colors.put(Theme.key_actionBarDefault, bgDefault);
            colors.put(Theme.key_actionBarDefaultTitle, textPrimary);
            colors.put(Theme.key_actionBarDefaultIcon, textPrimary);
            colors.put(Theme.key_actionBarDefaultSelector, accentContainer);
            colors.put(Theme.key_actionBarDefaultSubmenuBackground, bgSurface);
            colors.put(Theme.key_actionBarDefaultSubmenuItem, textPrimary);
            colors.put(Theme.key_actionBarDefaultSubmenuItemIcon, textSecondary);
            colors.put(Theme.key_actionBarDefaultSubmenuSeparator, dividerColor);

            // Textos en listas y opciones
            colors.put(Theme.key_windowBackgroundWhiteBlackText, textPrimary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText, textSecondary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText2, textSecondary);
            colors.put(Theme.key_windowBackgroundWhiteGrayText3, textHint);
            colors.put(Theme.key_windowBackgroundWhiteGrayText4, textHint);
            colors.put(Theme.key_windowBackgroundWhiteHintText, textHint);
            colors.put(Theme.key_windowBackgroundWhiteValueText, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueHeader, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText2, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText3, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueText4, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueButton, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteBlueIcon, accentPrimary);
            colors.put(Theme.key_windowBackgroundWhiteGrayIcon, textSecondary);

            // Burbujas de chat
            colors.put(Theme.key_chat_outBubble, accentContainer);
            colors.put(Theme.key_chat_outBubbleSelected, accentContainerLight);
            colors.put(Theme.key_chat_inBubble, bgSurface);
            colors.put(Theme.key_chat_inBubbleSelected, dividerColor);
            colors.put(Theme.key_chat_messageTextIn, textPrimary);
            colors.put(Theme.key_chat_messageTextOut, textPrimary);

            // Botones de acción flotantes (FAB) y controles
            colors.put(Theme.key_chats_actionBackground, accentPrimary);
            colors.put(Theme.key_chats_actionIcon, Color.WHITE);
            colors.put(Theme.key_switchTrack, dividerColor);
            colors.put(Theme.key_switchTrackChecked, accentPrimary);
            colors.put(Theme.key_switch2Track, dividerColor);
            colors.put(Theme.key_switch2TrackChecked, accentPrimary);

            // Separadores y bordes
            colors.put(Theme.key_divider, dividerColor);
        }

        return colors;
    }

    /**
     * Aplica la paleta dinámica Material You sobre el mapa activo de colores en tiempo de ejecución.
     */
    public static void applyThemeColors(SparseIntArray currentColors, boolean isDark) {
        if (currentColors == null || !isSupported()) {
            return;
        }
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        SparseIntArray monetColors = getMaterialYouColors(context, isDark);
        for (int i = 0; i < monetColors.size(); i++) {
            currentColors.put(monetColors.keyAt(i), monetColors.valueAt(i));
        }
    }
}
