package org.telegram.messenger.patatagram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/**
 * Gestión centralizada de metadatos, paletas de color y preferencias exclusivas de PatataGram.
 * Mantiene el almacenamiento propio en "patatagram_config" y coordina los modos de apariencia
 * (Seguir el sistema, Twilight y Cotton Candy) con el motor nativo de temas de Telegram.
 */
public final class PatataConfig {

    public static final String PREFS_NAME = "patatagram_config";
    public static final String LEGACY_PREFS_NAME = "yulexgram_config";
    private static final String KEY_MIGRATED_FROM_LEGACY = "patata_migrated_from_yulex_v1";
    private static final String KEY_DELETED_DB_MIGRATED = "patata_deleted_db_migrated_v1";

    public static final String PROJECT_NAME = "PatataGram";
    public static final String PATATA_VERSION_NAME = "1.2.2";
    public static final int PATATA_VERSION_CODE = 4;
    public static final String CREATOR_NAME = "Ishigami";
    public static final String CREATOR_USERNAME = "ishigami98";
    public static final String VISUAL_IDENTITY_NAME = "Twilight & Cotton Candy";

    public static final String BASE_TELEGRAM_VERSION = "13.0.2";
    public static final int BASE_TELEGRAM_CODE = 7175;
    public static final String BASE_TELEGRAM_COMMIT = "68c6775";

    // Identificadores y archivos de temas propios de PatataGram (Subfase 2.1)
    public static final String THEME_KEY_TWILIGHT = "Twilight";
    public static final String THEME_KEY_COTTON_CANDY = "Cotton Candy";
    public static final String ASSET_TWILIGHT = "twilight.attheme";
    public static final String ASSET_COTTON_CANDY = "cotton_candy.attheme";

    // Modos del selector de apariencia de PatataGram
    public static final String KEY_THEME_MODE = "patata_theme_mode";
    public static final String KEY_THEME_INITIALIZED = "patata_theme_v21_initialized";
    public static final int THEME_MODE_SYSTEM = 0;
    public static final int THEME_MODE_TWILIGHT = 1;
    public static final int THEME_MODE_COTTON_CANDY = 2;
    public static final int THEME_MODE_MATERIAL_YOU = 3;

    // Configuración del sistema de traducción integrado de PatataGram
    public static final String KEY_TRANSLATE_ENABLED = "patata_translate_enabled";
    public static final String KEY_TRANSLATE_PROVIDER = "patata_translate_provider";
    public static final String KEY_TRANSLATE_TARGET_LANG = "patata_translate_target_lang";
    public static final String KEY_CONTINUOUS_TRANSLATE_BAR = "patata_continuous_translate_bar";
    public static final String KEY_TRANSLATE_DISPLAY_MODE = "patata_translate_display_mode";

    public static final int TRANSLATE_DISPLAY_ONLY_TRANSLATION = 0;
    public static final int TRANSLATE_DISPLAY_BOTH = 1;

    public static final String PROVIDER_GOOGLE_WEB = "google_web";
    public static final String PROVIDER_TELEGRAM_NATIVE = "telegram_native";
    public static final String TARGET_LANG_AUTO = "";

    // Configuración del historial local de mensajes eliminados
    public static final String KEY_DELETED_MESSAGES_ENABLED = "patata_deleted_messages_enabled";
    public static final String KEY_SHOW_DELETED_IN_CHAT = "patata_show_deleted_in_chat";
    public static final String KEY_KEEP_SELF_DELETED_IN_CHAT = "patata_keep_self_deleted_in_chat";
    public static final String KEY_DELETED_MESSAGES_LIMIT = "patata_deleted_messages_limit";
    public static final int DEFAULT_DELETED_MESSAGES_LIMIT = 500;
    public static final int[] DELETED_MESSAGES_LIMIT_OPTIONS = new int[]{200, 500, 1000, 2000};

    // Configuración del modo "Suspensión profunda" (desactivado por defecto = false)
    public static final String KEY_DEEP_SLEEP_ENABLED = "patata_deep_sleep_enabled";
    public static final String KEY_ALLOW_BACKGROUND_ACTIVITY = "patata_allow_background_activity";

    // Configuración de aceleración/optimización de transferencias de red (descarga y subida)
    public static final String KEY_TRANSFER_OPTIMIZER_ENABLED = "patata_transfer_optimizer_enabled";

    // Configuración de Transcripción de mensajes de voz (estilo WhatsApp)
    public static final String KEY_VOICE_TRANSCRIPTION_ENABLED = "patata_voice_transcription_enabled";
    public static final String KEY_VOICE_TRANSCRIPTION_PROVIDER = "patata_voice_transcription_provider";
    public static final String KEY_VOICE_TRANSCRIPTION_LANG = "patata_voice_transcription_lang";
    public static final String KEY_VOICE_TRANSCRIPTION_TRANSLATE = "patata_voice_transcription_translate";

    public static final String VOICE_PROVIDER_AUTO = "auto";
    public static final String VOICE_PROVIDER_TELEGRAM = "telegram_native";
    public static final String VOICE_PROVIDER_ANDROID_LOCAL = "android_local";

    // Configuración de Ocultar mensajes de usuarios bloqueados en grupos (estilo Discord)
    public static final String KEY_HIDE_BLOCKED_IN_GROUPS = "patata_hide_blocked_in_groups";

    // Configuración de Liquid Glass acelerado por GPU (Android 12+ / API 31+)
    public static final String KEY_LIQUID_GLASS_ENABLED = "patata_liquid_glass_enabled";

    // Funciones nativas integradas (auditoría TeleVIP)
    public static final String KEY_VOICE_TO_MUSIC_ENABLED = "patata_voice_to_music_enabled";
    public static final String KEY_ALLOW_COPY_AND_FORWARD = "patata_allow_copy_and_forward";
    public static final String KEY_ALLOW_SCREENSHOTS = "patata_allow_screenshots";
    public static final String KEY_GHOST_HIDE_TYPING = "patata_ghost_hide_typing";
    public static final String KEY_GHOST_HIDE_STORY_VIEWS = "patata_ghost_hide_story_views";
    public static final String KEY_GHOST_HIDE_ONLINE = "patata_ghost_hide_online";

    // Configuración del efecto global de nieve navideña
    public static final String KEY_SNOW_EFFECT_MODE = "patata_snow_effect_mode";
    public static final int SNOW_MODE_AUTO = 0;
    public static final int SNOW_MODE_ALWAYS_ON = 1;
    public static final int SNOW_MODE_OFF = 2;

    // Paleta Twilight — Modo Oscuro (Inspirada en Discord Nitro, verificada WCAG 2.1)
    public static final int COLOR_TWILIGHT_BG_PRIMARY = 0xFF141122;
    public static final int COLOR_TWILIGHT_BG_SECONDARY = 0xFF0E0B18;
    public static final int COLOR_TWILIGHT_SURFACE_ELEVATED = 0xFF1D1930;
    public static final int COLOR_TWILIGHT_ACTION_BAR = 0xFF19152B;
    public static final int COLOR_TWILIGHT_ACCENT_PRIMARY = 0xFF9D86FF;
    public static final int COLOR_TWILIGHT_ACCENT_SECONDARY = 0xFFB79CFF;
    public static final int COLOR_TWILIGHT_BUBBLE_OUT = 0xFF342966;
    public static final int COLOR_TWILIGHT_BUBBLE_IN = 0xFF1E1A32;
    public static final int COLOR_TWILIGHT_TEXT_PRIMARY = 0xFFF3EFFB;
    public static final int COLOR_TWILIGHT_TEXT_SECONDARY = 0xFFA69EC2;
    public static final int COLOR_TWILIGHT_DIVIDER = 0xFF26213D;

    // Paleta Cotton Candy — Modo Claro (Inspirada en Discord Nitro, verificada WCAG 2.1)
    public static final int COLOR_COTTON_BG_PRIMARY = 0xFFFFF9FC;
    public static final int COLOR_COTTON_BG_SECONDARY = 0xFFF6EAF3;
    public static final int COLOR_COTTON_ACTION_BAR = 0xFFFFF2F9;
    public static final int COLOR_COTTON_ACCENT_PRIMARY = 0xFFC83E8B;
    public static final int COLOR_COTTON_ACCENT_SECONDARY = 0xFF7E4AE8;
    public static final int COLOR_COTTON_BUBBLE_OUT = 0xFFF5D6EC;
    public static final int COLOR_COTTON_BUBBLE_IN = 0xFFFFFFFF;
    public static final int COLOR_COTTON_TEXT_PRIMARY = 0xFF261830;
    public static final int COLOR_COTTON_TEXT_SECONDARY = 0xFF6E567F;
    public static final int COLOR_COTTON_DIVIDER = 0xFFE6D5E4;

    // Constantes heredadas de Fase 1 conservadas por compatibilidad
    public static final int COLOR_BG_ABYSSAL_NAVY = 0xFF09131C;
    public static final int COLOR_SURFACE_DEEP_SLATE = 0xFF10202E;
    public static final int COLOR_SURFACE_SUBZERO = 0xFF162B3D;
    public static final int COLOR_PRIMARY_ARCTIC_CYAN = 0xFF00E5FF;
    public static final int COLOR_ACCENT_GLACIER_CYAN = 0xFF04BEDA;
    public static final int COLOR_SECONDARY_ICE_BLUE = 0xFF7CE8FF;
    public static final int COLOR_TEXT_POLAR_WHITE = 0xFFEAF6FF;
    public static final int COLOR_TEXT_FROSTED_STEEL = 0xFF94B0C2;

    private static volatile SharedPreferences preferences;
    private static volatile boolean cachedDeletedMessagesEnabled;
    private static volatile boolean deletedMessagesEnabledLoaded;
    private static volatile boolean cachedDeepSleepEnabled = false;
    private static volatile boolean deepSleepEnabledLoaded;
    private static volatile boolean cachedVoiceTranscriptionEnabled = true;
    private static volatile boolean voiceTranscriptionEnabledLoaded;
    private static volatile boolean cachedHideBlockedInGroups = true;
    private static volatile boolean hideBlockedInGroupsLoaded;
    private static volatile boolean cachedShowDeletedInChat = true;
    private static volatile boolean showDeletedInChatLoaded;
    private static volatile boolean cachedKeepSelfDeletedInChat = false;
    private static volatile boolean keepSelfDeletedInChatLoaded;
    private static volatile boolean cachedTransferOptimizerEnabled = true;
    private static volatile boolean transferOptimizerEnabledLoaded;
    private static volatile boolean cachedLiquidGlassEnabled = false;
    private static volatile boolean liquidGlassEnabledLoaded;
    private static volatile boolean cachedVoiceToMusicEnabled = false;
    private static volatile boolean voiceToMusicEnabledLoaded;
    private static volatile boolean cachedAllowCopyAndForward = false;
    private static volatile boolean allowCopyAndForwardLoaded;
    private static volatile boolean cachedAllowScreenshots = false;
    private static volatile boolean allowScreenshotsLoaded;
    private static volatile boolean cachedGhostHideTyping = false;
    private static volatile boolean ghostHideTypingLoaded;
    private static volatile boolean cachedGhostHideStoryViews = false;
    private static volatile boolean ghostHideStoryViewsLoaded;
    private static volatile boolean cachedGhostHideOnline = false;
    private static volatile boolean ghostHideOnlineLoaded;
    private static volatile int cachedTranslateDisplayMode = TRANSLATE_DISPLAY_BOTH;
    private static volatile boolean translateDisplayModeLoaded;

    private PatataConfig() {
    }

    public static SharedPreferences getPreferences() {
        if (preferences == null) {
            synchronized (PatataConfig.class) {
                if (preferences == null && ApplicationLoader.applicationContext != null) {
                    SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(
                            PREFS_NAME,
                            Context.MODE_PRIVATE
                    );
                    migrateFromLegacyPreferencesIfNeeded(ApplicationLoader.applicationContext, prefs);
                    preferences = prefs;
                }
            }
        }
        return preferences;
    }

    @SuppressWarnings("unchecked")
    private static void migrateFromLegacyPreferencesIfNeeded(Context context, SharedPreferences targetPrefs) {
        if (context == null || targetPrefs == null) {
            return;
        }
        try {
            if (targetPrefs.getBoolean(KEY_MIGRATED_FROM_LEGACY, false)) {
                return;
            }
            SharedPreferences legacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE);
            java.util.Map<String, ?> legacyEntries = legacyPrefs != null ? legacyPrefs.getAll() : null;
            SharedPreferences.Editor editor = targetPrefs.edit();
            if (legacyEntries != null && !legacyEntries.isEmpty()) {
                for (java.util.Map.Entry<String, ?> entry : legacyEntries.entrySet()) {
                    String oldKey = entry.getKey();
                    Object val = entry.getValue();
                    if (oldKey == null || val == null) {
                        continue;
                    }
                    String newKey = oldKey.startsWith("yulex_")
                            ? "patata_" + oldKey.substring("yulex_".length())
                            : oldKey;
                    if (targetPrefs.contains(newKey)) {
                        continue;
                    }
                    if (val instanceof Boolean) {
                        editor.putBoolean(newKey, (Boolean) val);
                    } else if (val instanceof Integer) {
                        editor.putInt(newKey, (Integer) val);
                    } else if (val instanceof Long) {
                        editor.putLong(newKey, (Long) val);
                    } else if (val instanceof Float) {
                        editor.putFloat(newKey, (Float) val);
                    } else if (val instanceof String) {
                        editor.putString(newKey, (String) val);
                    } else if (val instanceof java.util.Set) {
                        editor.putStringSet(newKey, (java.util.Set<String>) val);
                    }
                }
            }
            editor.putBoolean(KEY_MIGRATED_FROM_LEGACY, true);
            editor.commit();
        } catch (Throwable ignore) {
        }
    }

    public static boolean isDeletedDatabaseMigrated() {
        SharedPreferences prefs = getPreferences();
        return prefs != null && prefs.getBoolean(KEY_DELETED_DB_MIGRATED, false);
    }

    public static void setDeletedDatabaseMigrated(boolean migrated) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_DELETED_DB_MIGRATED, migrated).commit();
        }
    }

    public static boolean isThemeInitialized() {
        SharedPreferences prefs = getPreferences();
        return prefs != null && prefs.getBoolean(KEY_THEME_INITIALIZED, false);
    }

    public static void setThemeInitialized(boolean initialized) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_THEME_INITIALIZED, initialized).commit();
        }
    }

    public static int getThemeMode() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return THEME_MODE_SYSTEM;
        }
        int mode = prefs.getInt(KEY_THEME_MODE, THEME_MODE_SYSTEM);
        if (mode < THEME_MODE_SYSTEM || mode > THEME_MODE_MATERIAL_YOU) {
            return THEME_MODE_SYSTEM;
        }
        return mode;
    }

    public static void setThemeMode(int mode) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putInt(KEY_THEME_MODE, mode).commit();
        }
    }

    public static boolean isTranslationEnabled() {
        SharedPreferences prefs = getPreferences();
        return prefs == null || prefs.getBoolean(KEY_TRANSLATE_ENABLED, true);
    }

    public static void setTranslationEnabled(boolean enabled) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_TRANSLATE_ENABLED, enabled).apply();
        }
    }

    public static boolean isContinuousTranslateBarEnabled() {
        SharedPreferences prefs = getPreferences();
        return prefs == null || prefs.getBoolean(KEY_CONTINUOUS_TRANSLATE_BAR, true);
    }

    public static void setContinuousTranslateBarEnabled(boolean enabled) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_CONTINUOUS_TRANSLATE_BAR, enabled).apply();
        }
    }

    public static boolean isDeletedMessagesLogEnabled() {
        if (deletedMessagesEnabledLoaded) {
            return cachedDeletedMessagesEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedDeletedMessagesEnabled = prefs.getBoolean(KEY_DELETED_MESSAGES_ENABLED, false);
        deletedMessagesEnabledLoaded = true;
        return cachedDeletedMessagesEnabled;
    }

    public static void setDeletedMessagesLogEnabled(boolean enabled) {
        cachedDeletedMessagesEnabled = enabled;
        deletedMessagesEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_DELETED_MESSAGES_ENABLED, enabled).apply();
        }
    }

    public static int getDeletedMessagesLimit() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return DEFAULT_DELETED_MESSAGES_LIMIT;
        }
        int limit = prefs.getInt(KEY_DELETED_MESSAGES_LIMIT, DEFAULT_DELETED_MESSAGES_LIMIT);
        for (int opt : DELETED_MESSAGES_LIMIT_OPTIONS) {
            if (opt == limit) {
                return limit;
            }
        }
        return DEFAULT_DELETED_MESSAGES_LIMIT;
    }

    public static void setDeletedMessagesLimit(int limit) {
        int valid = DEFAULT_DELETED_MESSAGES_LIMIT;
        for (int opt : DELETED_MESSAGES_LIMIT_OPTIONS) {
            if (opt == limit) {
                valid = limit;
                break;
            }
        }
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putInt(KEY_DELETED_MESSAGES_LIMIT, valid).apply();
        }
    }

    /**
     * Indica si el modo "Suspensión profunda" está activado.
     * Por defecto es {@code false} (desactivado).
     */
    public static boolean isDeepSleepEnabled() {
        if (deepSleepEnabledLoaded) {
            return cachedDeepSleepEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        if (prefs.contains(KEY_DEEP_SLEEP_ENABLED)) {
            cachedDeepSleepEnabled = prefs.getBoolean(KEY_DEEP_SLEEP_ENABLED, false);
        } else if (prefs.contains(KEY_ALLOW_BACKGROUND_ACTIVITY)) {
            cachedDeepSleepEnabled = !prefs.getBoolean(KEY_ALLOW_BACKGROUND_ACTIVITY, true);
        } else {
            cachedDeepSleepEnabled = false;
        }
        deepSleepEnabledLoaded = true;
        return cachedDeepSleepEnabled;
    }

    public static void setDeepSleepEnabled(boolean enabled) {
        cachedDeepSleepEnabled = enabled;
        deepSleepEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit()
                    .putBoolean(KEY_DEEP_SLEEP_ENABLED, enabled)
                    .putBoolean(KEY_ALLOW_BACKGROUND_ACTIVITY, !enabled)
                    .apply();
        }
    }

    public static boolean isAllowBackgroundActivity() {
        return !isDeepSleepEnabled();
    }

    public static void setAllowBackgroundActivity(boolean allow) {
        setDeepSleepEnabled(!allow);
    }

    public static boolean isBackgroundBatterySaverActive() {
        return isDeepSleepEnabled();
    }

    public static String getTranslationProvider() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return PROVIDER_GOOGLE_WEB;
        }
        String provider = prefs.getString(KEY_TRANSLATE_PROVIDER, PROVIDER_GOOGLE_WEB);
        if (PROVIDER_TELEGRAM_NATIVE.equals(provider)) {
            return PROVIDER_TELEGRAM_NATIVE;
        }
        return PROVIDER_GOOGLE_WEB;
    }

    public static void setTranslationProvider(String providerId) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            String normalized = PROVIDER_TELEGRAM_NATIVE.equals(providerId)
                    ? PROVIDER_TELEGRAM_NATIVE
                    : PROVIDER_GOOGLE_WEB;
            prefs.edit().putString(KEY_TRANSLATE_PROVIDER, normalized).apply();
        }
    }

    public static String getConfiguredTargetLanguage() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return TARGET_LANG_AUTO;
        }
        String lang = prefs.getString(KEY_TRANSLATE_TARGET_LANG, TARGET_LANG_AUTO);
        return lang != null ? lang.trim() : TARGET_LANG_AUTO;
    }

    public static void setConfiguredTargetLanguage(String languageCode) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putString(
                    KEY_TRANSLATE_TARGET_LANG,
                    languageCode != null ? languageCode.trim() : TARGET_LANG_AUTO
            ).apply();
        }
    }

    public static String getEffectiveTargetLanguage() {
        String configured = getConfiguredTargetLanguage();
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return getSystemOrAppLanguageCode();
    }

    public static String getSystemOrAppLanguageCode() {
        try {
            java.util.Locale locale = org.telegram.messenger.LocaleController.getInstance().getCurrentLocale();
            if (locale != null && locale.getLanguage() != null && !locale.getLanguage().isEmpty()) {
                return normalizeLanguageCode(locale.getLanguage());
            }
        } catch (Throwable ignore) {
        }
        java.util.Locale def = java.util.Locale.getDefault();
        if (def != null && def.getLanguage() != null && !def.getLanguage().isEmpty()) {
            return normalizeLanguageCode(def.getLanguage());
        }
        return "es";
    }

    public static String normalizeLanguageCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return "es";
        }
        String lower = code.trim().toLowerCase(java.util.Locale.ROOT);
        int dash = lower.indexOf('-');
        int underscore = lower.indexOf('_');
        int sep = dash > 0 ? dash : underscore;
        if (sep > 0) {
            lower = lower.substring(0, sep);
        }
        if ("in".equals(lower)) {
            return "id";
        } else if ("iw".equals(lower)) {
            return "he";
        } else if ("ji".equals(lower)) {
            return "yi";
        }
        return lower;
    }

    public static int getTranslationDisplayMode() {
        if (translateDisplayModeLoaded) {
            return cachedTranslateDisplayMode;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return TRANSLATE_DISPLAY_BOTH;
        }
        int mode = prefs.getInt(KEY_TRANSLATE_DISPLAY_MODE, TRANSLATE_DISPLAY_BOTH);
        if (mode != TRANSLATE_DISPLAY_ONLY_TRANSLATION && mode != TRANSLATE_DISPLAY_BOTH) {
            mode = TRANSLATE_DISPLAY_BOTH;
        }
        cachedTranslateDisplayMode = mode;
        translateDisplayModeLoaded = true;
        return cachedTranslateDisplayMode;
    }

    public static void setTranslationDisplayMode(int mode) {
        int valid = (mode == TRANSLATE_DISPLAY_ONLY_TRANSLATION)
                ? TRANSLATE_DISPLAY_ONLY_TRANSLATION
                : TRANSLATE_DISPLAY_BOTH;
        cachedTranslateDisplayMode = valid;
        translateDisplayModeLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putInt(KEY_TRANSLATE_DISPLAY_MODE, valid).apply();
        }
    }

    public static boolean isTranslateShowOriginalText() {
        return getTranslationDisplayMode() == TRANSLATE_DISPLAY_BOTH;
    }

    public static void resetTranslationSettings() {
        cachedTranslateDisplayMode = TRANSLATE_DISPLAY_BOTH;
        translateDisplayModeLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit()
                    .putBoolean(KEY_TRANSLATE_ENABLED, true)
                    .putBoolean(KEY_CONTINUOUS_TRANSLATE_BAR, true)
                    .putString(KEY_TRANSLATE_PROVIDER, PROVIDER_GOOGLE_WEB)
                    .putInt(KEY_TRANSLATE_DISPLAY_MODE, TRANSLATE_DISPLAY_BOTH)
                    .remove(KEY_TRANSLATE_TARGET_LANG)
                    .apply();
        }
    }

    public static boolean isVoiceTranscriptionEnabled() {
        if (voiceTranscriptionEnabledLoaded) {
            return cachedVoiceTranscriptionEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return true;
        }
        cachedVoiceTranscriptionEnabled = prefs.getBoolean(KEY_VOICE_TRANSCRIPTION_ENABLED, true);
        voiceTranscriptionEnabledLoaded = true;
        return cachedVoiceTranscriptionEnabled;
    }

    public static void setVoiceTranscriptionEnabled(boolean enabled) {
        cachedVoiceTranscriptionEnabled = enabled;
        voiceTranscriptionEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_VOICE_TRANSCRIPTION_ENABLED, enabled).apply();
        }
    }

    public static String getVoiceTranscriptionProvider() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return VOICE_PROVIDER_AUTO;
        }
        String provider = prefs.getString(KEY_VOICE_TRANSCRIPTION_PROVIDER, VOICE_PROVIDER_AUTO);
        if (VOICE_PROVIDER_TELEGRAM.equals(provider) || VOICE_PROVIDER_ANDROID_LOCAL.equals(provider)) {
            return provider;
        }
        return VOICE_PROVIDER_AUTO;
    }

    public static void setVoiceTranscriptionProvider(String provider) {
        String valid = VOICE_PROVIDER_AUTO;
        if (VOICE_PROVIDER_TELEGRAM.equals(provider) || VOICE_PROVIDER_ANDROID_LOCAL.equals(provider)) {
            valid = provider;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putString(KEY_VOICE_TRANSCRIPTION_PROVIDER, valid).apply();
        }
    }

    public static String getVoiceTranscriptionLanguage() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return TARGET_LANG_AUTO;
        }
        String lang = prefs.getString(KEY_VOICE_TRANSCRIPTION_LANG, TARGET_LANG_AUTO);
        return lang != null ? lang.trim() : TARGET_LANG_AUTO;
    }

    public static void setVoiceTranscriptionLanguage(String langCode) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putString(
                    KEY_VOICE_TRANSCRIPTION_LANG,
                    langCode != null ? langCode.trim() : TARGET_LANG_AUTO
            ).apply();
        }
    }

    public static boolean isVoiceTranscriptionTranslateEnabled() {
        SharedPreferences prefs = getPreferences();
        return prefs != null && prefs.getBoolean(KEY_VOICE_TRANSCRIPTION_TRANSLATE, false);
    }

    public static void setVoiceTranscriptionTranslateEnabled(boolean enabled) {
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_VOICE_TRANSCRIPTION_TRANSLATE, enabled).apply();
        }
    }

    public static boolean isHideBlockedUsersInGroupsEnabled() {
        if (hideBlockedInGroupsLoaded) {
            return cachedHideBlockedInGroups;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return true;
        }
        cachedHideBlockedInGroups = prefs.getBoolean(KEY_HIDE_BLOCKED_IN_GROUPS, true);
        hideBlockedInGroupsLoaded = true;
        return cachedHideBlockedInGroups;
    }

    public static void setHideBlockedUsersInGroupsEnabled(boolean enabled) {
        cachedHideBlockedInGroups = enabled;
        hideBlockedInGroupsLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_HIDE_BLOCKED_IN_GROUPS, enabled).apply();
        }
    }

    public static boolean isShowDeletedMessagesInChatEnabled() {
        if (showDeletedInChatLoaded) {
            return cachedShowDeletedInChat;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return true;
        }
        cachedShowDeletedInChat = prefs.getBoolean(KEY_SHOW_DELETED_IN_CHAT, true);
        showDeletedInChatLoaded = true;
        return cachedShowDeletedInChat;
    }

    public static void setShowDeletedMessagesInChatEnabled(boolean enabled) {
        cachedShowDeletedInChat = enabled;
        showDeletedInChatLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_SHOW_DELETED_IN_CHAT, enabled).apply();
        }
    }

    public static boolean isKeepSelfDeletedInChatEnabled() {
        if (keepSelfDeletedInChatLoaded) {
            return cachedKeepSelfDeletedInChat;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedKeepSelfDeletedInChat = prefs.getBoolean(KEY_KEEP_SELF_DELETED_IN_CHAT, false);
        keepSelfDeletedInChatLoaded = true;
        return cachedKeepSelfDeletedInChat;
    }

    public static void setKeepSelfDeletedInChatEnabled(boolean enabled) {
        cachedKeepSelfDeletedInChat = enabled;
        keepSelfDeletedInChatLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_KEEP_SELF_DELETED_IN_CHAT, enabled).apply();
        }
    }

    public static boolean isTransferOptimizerEnabled() {
        if (transferOptimizerEnabledLoaded) {
            return cachedTransferOptimizerEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return true;
        }
        cachedTransferOptimizerEnabled = prefs.getBoolean(KEY_TRANSFER_OPTIMIZER_ENABLED, true);
        transferOptimizerEnabledLoaded = true;
        return cachedTransferOptimizerEnabled;
    }

    public static void setTransferOptimizerEnabled(boolean enabled) {
        cachedTransferOptimizerEnabled = enabled;
        transferOptimizerEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_TRANSFER_OPTIMIZER_ENABLED, enabled).apply();
        }
    }

    public static boolean isLiquidGlassSupported() {
        return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S;
    }

    public static boolean isLiquidGlassEnabled() {
        if (!isLiquidGlassSupported()) {
            return false;
        }
        if (liquidGlassEnabledLoaded) {
            return cachedLiquidGlassEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedLiquidGlassEnabled = prefs.getBoolean(KEY_LIQUID_GLASS_ENABLED, false);
        liquidGlassEnabledLoaded = true;
        return cachedLiquidGlassEnabled;
    }

    public static void setLiquidGlassEnabled(boolean enabled) {
        if (!isLiquidGlassSupported()) {
            return;
        }
        cachedLiquidGlassEnabled = enabled;
        liquidGlassEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_LIQUID_GLASS_ENABLED, enabled).commit();
        }
        org.telegram.messenger.LiteMode.toggleFlag(org.telegram.messenger.LiteMode.FLAG_LIQUID_GLASS, enabled);
        if (enabled) {
            org.telegram.messenger.LiteMode.toggleFlag(org.telegram.messenger.LiteMode.FLAG_CHAT_BLUR, true);
        }
    }

    public static void syncLiquidGlassFromLiteMode(boolean enabled) {
        if (!isLiquidGlassSupported()) {
            return;
        }
        cachedLiquidGlassEnabled = enabled;
        liquidGlassEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_LIQUID_GLASS_ENABLED, enabled).apply();
        }
    }

    public static boolean isVoiceToMusicEnabled() {
        if (voiceToMusicEnabledLoaded) {
            return cachedVoiceToMusicEnabled;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedVoiceToMusicEnabled = prefs.getBoolean(KEY_VOICE_TO_MUSIC_ENABLED, false);
        voiceToMusicEnabledLoaded = true;
        return cachedVoiceToMusicEnabled;
    }

    public static void setVoiceToMusicEnabled(boolean enabled) {
        cachedVoiceToMusicEnabled = enabled;
        voiceToMusicEnabledLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_VOICE_TO_MUSIC_ENABLED, enabled).apply();
        }
    }

    public static boolean isAllowCopyAndForwardEnabled() {
        if (allowCopyAndForwardLoaded) {
            return cachedAllowCopyAndForward;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedAllowCopyAndForward = prefs.getBoolean(KEY_ALLOW_COPY_AND_FORWARD, false);
        allowCopyAndForwardLoaded = true;
        return cachedAllowCopyAndForward;
    }

    public static void setAllowCopyAndForwardEnabled(boolean enabled) {
        cachedAllowCopyAndForward = enabled;
        allowCopyAndForwardLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_ALLOW_COPY_AND_FORWARD, enabled).apply();
        }
    }

    public static boolean isAllowScreenshotsEnabled() {
        if (allowScreenshotsLoaded) {
            return cachedAllowScreenshots;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedAllowScreenshots = prefs.getBoolean(KEY_ALLOW_SCREENSHOTS, false);
        allowScreenshotsLoaded = true;
        return cachedAllowScreenshots;
    }

    public static void setAllowScreenshotsEnabled(boolean enabled) {
        cachedAllowScreenshots = enabled;
        allowScreenshotsLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_ALLOW_SCREENSHOTS, enabled).apply();
        }
    }

    public static boolean isGhostHideTypingEnabled() {
        if (ghostHideTypingLoaded) {
            return cachedGhostHideTyping;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedGhostHideTyping = prefs.getBoolean(KEY_GHOST_HIDE_TYPING, false);
        ghostHideTypingLoaded = true;
        return cachedGhostHideTyping;
    }

    public static void setGhostHideTypingEnabled(boolean enabled) {
        cachedGhostHideTyping = enabled;
        ghostHideTypingLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_GHOST_HIDE_TYPING, enabled).apply();
        }
    }

    public static boolean isGhostHideStoryViewsEnabled() {
        if (ghostHideStoryViewsLoaded) {
            return cachedGhostHideStoryViews;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedGhostHideStoryViews = prefs.getBoolean(KEY_GHOST_HIDE_STORY_VIEWS, false);
        ghostHideStoryViewsLoaded = true;
        return cachedGhostHideStoryViews;
    }

    public static void setGhostHideStoryViewsEnabled(boolean enabled) {
        cachedGhostHideStoryViews = enabled;
        ghostHideStoryViewsLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_GHOST_HIDE_STORY_VIEWS, enabled).apply();
        }
    }

    public static boolean isGhostHideOnlineEnabled() {
        if (ghostHideOnlineLoaded) {
            return cachedGhostHideOnline;
        }
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return false;
        }
        cachedGhostHideOnline = prefs.getBoolean(KEY_GHOST_HIDE_ONLINE, false);
        ghostHideOnlineLoaded = true;
        return cachedGhostHideOnline;
    }

    public static void setGhostHideOnlineEnabled(boolean enabled) {
        cachedGhostHideOnline = enabled;
        ghostHideOnlineLoaded = true;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_GHOST_HIDE_ONLINE, enabled).apply();
        }
    }

    public static String getFullVersionSummary() {
        return PROJECT_NAME + " v" + PATATA_VERSION_NAME + " (build " + PATATA_VERSION_CODE + ")";
    }

    public static String getBaseTelegramSummary() {
        return "Telegram for Android v" + BASE_TELEGRAM_VERSION + " (" + BASE_TELEGRAM_CODE + ") • " + BASE_TELEGRAM_COMMIT;
    }

    public static int getSnowEffectMode() {
        SharedPreferences prefs = getPreferences();
        if (prefs == null) {
            return SNOW_MODE_AUTO;
        }
        int mode = prefs.getInt(KEY_SNOW_EFFECT_MODE, SNOW_MODE_AUTO);
        if (mode < SNOW_MODE_AUTO || mode > SNOW_MODE_OFF) {
            return SNOW_MODE_AUTO;
        }
        return mode;
    }

    public static void setSnowEffectMode(int mode) {
        int normalized = (mode < SNOW_MODE_AUTO || mode > SNOW_MODE_OFF) ? SNOW_MODE_AUTO : mode;
        SharedPreferences prefs = getPreferences();
        if (prefs != null) {
            prefs.edit().putInt(KEY_SNOW_EFFECT_MODE, normalized).apply();
        }
    }

    public static boolean isWithinHolidaySnowWindow() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int year = cal.get(java.util.Calendar.YEAR);
        int month = cal.get(java.util.Calendar.MONTH);
        int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
        if (year == 2026 && month == java.util.Calendar.DECEMBER && day >= 8) {
            return true;
        }
        return year == 2027 && month == java.util.Calendar.JANUARY && day <= 2;
    }

    public static boolean isSnowEffectEnabledForCurrentState() {
        int mode = getSnowEffectMode();
        if (mode == SNOW_MODE_ALWAYS_ON) {
            return true;
        }
        if (mode == SNOW_MODE_OFF) {
            return false;
        }
        return isWithinHolidaySnowWindow();
    }
}
