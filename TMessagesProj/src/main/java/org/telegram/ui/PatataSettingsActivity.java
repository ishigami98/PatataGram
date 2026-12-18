package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.PatataBackgroundManager;
import org.telegram.messenger.patatagram.PatataBlockedUsersController;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.PatataHomeWallpaperManager;
import org.telegram.messenger.patatagram.deleted.PatataDeletedMessagesManager;
import org.telegram.messenger.patatagram.glass.PatataGlassConfig;
import org.telegram.messenger.patatagram.glass.PatataGlassProfile;
import org.telegram.messenger.patatagram.theme.PatataMaterialYouHelper;
import org.telegram.messenger.patatagram.transcription.PatataVoiceTranscriptionController;
import org.telegram.messenger.patatagram.translation.PatataContinuousTranslateController;
import org.telegram.messenger.patatagram.translation.PatataTranslationManager;
import org.telegram.messenger.patatagram.updater.PatataUpdateInfo;
import org.telegram.messenger.patatagram.updater.PatataUpdateManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de ajustes de PatataGram organizada por categorías al estilo de los ajustes oficiales de Telegram.
 *
 * - Pantalla principal (SCREEN_MAIN): muestra las categorías agrupadas visualmente en 3 bloques de tarjetas
 *   con icono degradado, título, descripción secundaria, estado resumido y flecha de navegación.
 * - Pantallas secundarias: cada categoría abre su propio sub-fragmento con animación nativa de Telegram,
 *   barra superior con título y botón Atrás, manteniendo intactas todas las opciones y preferencias.
 */
public class PatataSettingsActivity extends UniversalFragment implements NotificationCenter.NotificationCenterDelegate, PatataUpdateManager.Listener {

    public static final int SCREEN_MAIN = 0;
    public static final int SCREEN_APPEARANCE = 1;
    public static final int SCREEN_TRANSLATION = 2;
    public static final int SCREEN_VOICE_TRANSCRIPTION = 3;
    public static final int SCREEN_PRIVACY = 4;
    public static final int SCREEN_BATTERY = 5;
    public static final int SCREEN_ABOUT = 6;
    public static final int SCREEN_CHATS_MESSAGES = 7;
    public static final int SCREEN_UPDATES = 8;

    // Identificadores de categorías en la pantalla principal
    private static final int ITEM_CATEGORY_APPEARANCE = 1001;
    private static final int ITEM_CATEGORY_TRANSLATION = 1002;
    private static final int ITEM_CATEGORY_VOICE = 1003;
    private static final int ITEM_CATEGORY_PRIVACY = 1004;
    private static final int ITEM_CATEGORY_BATTERY = 1005;
    private static final int ITEM_CATEGORY_ABOUT = 1006;
    private static final int ITEM_CATEGORY_CHATS = 1007;
    private static final int ITEM_CATEGORY_UPDATES = 1008;

    // Identificadores de opciones existentes conservados íntegramente
    private static final int ITEM_APPEARANCE_PALETTE = 1;
    private static final int ITEM_APPEARANCE_THEMES = 2;
    private static final int ITEM_INTERFACE_STATUS = 3;
    private static final int ITEM_EXPERIMENTS_PREFS = 4;
    private static final int ITEM_ABOUT_PROJECT = 5;
    private static final int ITEM_ABOUT_VERSION = 6;
    private static final int ITEM_ABOUT_BASE = 7;
    private static final int ITEM_ABOUT_ARCH = 8;
    private static final int ITEM_ABOUT_DEVICE = 9;
    private static final int ITEM_ABOUT_CREDITS = 13;
    private static final int ITEM_ABOUT_CREATOR = 15;
    private static final int ITEM_ABOUT_CREATOR_USERNAME = 16;

    private static final int ITEM_MODE_SYSTEM = 10;
    private static final int ITEM_MODE_TWILIGHT = 11;
    private static final int ITEM_MODE_COTTON_CANDY = 12;
    private static final int ITEM_MODE_MATERIAL_YOU = 14;

    private static final int ITEM_TRANSLATE_ENABLED = 20;
    private static final int ITEM_TRANSLATE_PROVIDER = 21;
    private static final int ITEM_TRANSLATE_TARGET_LANG = 22;
    private static final int ITEM_TRANSLATE_CLEAR_CACHE = 23;
    private static final int ITEM_TRANSLATE_RESET = 24;
    private static final int ITEM_TRANSLATE_CONTINUOUS_BAR = 25;
    private static final int ITEM_TRANSLATE_DISPLAY_MODE = 26;

    private static final int ITEM_DELETED_ENABLED = 30;
    private static final int ITEM_DELETED_LIMIT = 31;
    private static final int ITEM_DELETED_VIEW_HISTORY = 32;
    private static final int ITEM_DELETED_CLEAR_HISTORY = 33;
    private static final int ITEM_DELETED_SHOW_IN_CHAT = 34;
    private static final int ITEM_DELETED_KEEP_SELF_DELETED_IN_CHAT = 35;

    private static final int ITEM_BATTERY_ALLOW_BG = 40;
    private static final int ITEM_BATTERY_STATUS = 41;
    private static final int ITEM_TRANSFER_OPTIMIZER = 42;

    private static final int ITEM_VOICE_TRANSCRIBE_ENABLED = 50;
    private static final int ITEM_VOICE_TRANSCRIBE_PROVIDER = 51;
    private static final int ITEM_VOICE_TRANSCRIBE_LANG = 52;
    private static final int ITEM_VOICE_TRANSCRIBE_TRANSLATE = 53;
    private static final int ITEM_VOICE_TRANSCRIBE_CLEAR_CACHE = 54;
    private static final int ITEM_VOICE_TO_MUSIC = 55;

    private static final int ITEM_BLOCKED_HIDE_IN_GROUPS = 60;
    private static final int ITEM_ALLOW_COPY_FORWARD = 61;
    private static final int ITEM_ALLOW_SCREENSHOTS = 62;
    private static final int ITEM_GHOST_HIDE_TYPING = 63;
    private static final int ITEM_GHOST_HIDE_STORY_VIEWS = 64;
    private static final int ITEM_GHOST_HIDE_ONLINE = 65;

    private static final int ITEM_DESIGN_STYLE = 70;
    private static final int ITEM_SNOW_MODE = 71;
    private static final int ITEM_HIDE_STORIES = 72;
    private static final int ITEM_HIDE_ARCHIVED = 73;

    private static final int ITEM_UPDATE_INSTALLED = 80;
    private static final int ITEM_UPDATE_AVAILABLE = 81;
    private static final int ITEM_UPDATE_STATUS = 82;
    private static final int ITEM_UPDATE_CHECK = 83;
    private static final int ITEM_UPDATE_ACTION = 84;
    private static final int ITEM_UPDATE_CANCEL = 85;
    private static final int ITEM_HOME_WALLPAPER_CHOOSE = 86;
    private static final int ITEM_HOME_WALLPAPER_MODE = 87;
    private static final int ITEM_HOME_WALLPAPER_RESET = 89;
    private static final int ITEM_HOME_WALLPAPER_EDIT = 90;

    private static final int REQ_CODE_HOME_WALLPAPER = 9012;

    private final int screenType;
    private boolean isApplyingThemeManually;
    private int deletedMessagesCountCached = 0;

    public PatataSettingsActivity() {
        this(SCREEN_MAIN);
    }

    public PatataSettingsActivity(int screenType) {
        super();
        this.screenType = screenType;
    }

    @Override
    public boolean onFragmentCreate() {
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        if (screenType == SCREEN_UPDATES || screenType == SCREEN_MAIN) {
            PatataUpdateManager.getInstance().addListener(this);
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        PatataUpdateManager.getInstance().removeListener(this);
        if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
            activeUpdateDialog.dismiss();
        }
        activeUpdateDialog = null;
        super.onFragmentDestroy();
    }

    @androidx.annotation.Nullable
    private org.telegram.messenger.patatagram.ui.PatataUpdateDialog activeUpdateDialog;
    @androidx.annotation.Nullable
    private PatataUpdateManager.State lastNotifiedUpdateState;
    private boolean pendingOpenModalAfterCheck = false;

    private void showUpdateModalIfPossible() {
        if (getParentActivity() == null) {
            return;
        }
        if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
            return;
        }
        activeUpdateDialog = new org.telegram.messenger.patatagram.ui.PatataUpdateDialog(getParentActivity());
        activeUpdateDialog.setOnDismissListener(dialog -> {
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        activeUpdateDialog.show();
    }

    @Override
    public void onUpdateStateChanged(@androidx.annotation.NonNull PatataUpdateManager.State state) {
        final boolean dialogShowing = activeUpdateDialog != null && activeUpdateDialog.isShowing();
        final boolean stateChanged = lastNotifiedUpdateState != state;
        lastNotifiedUpdateState = state;
        if (!dialogShowing || (stateChanged && state != PatataUpdateManager.State.DOWNLOADING)) {
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        }
        if (state != PatataUpdateManager.State.CHECKING && pendingOpenModalAfterCheck) {
            pendingOpenModalAfterCheck = false;
            if (screenType == SCREEN_UPDATES && (state == PatataUpdateManager.State.UPDATE_AVAILABLE
                    || state == PatataUpdateManager.State.READY_TO_INSTALL
                    || state == PatataUpdateManager.State.ERROR)) {
                showUpdateModalIfPossible();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (screenType == SCREEN_MAIN || screenType == SCREEN_CHATS_MESSAGES) {
            refreshDeletedMessagesCount();
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void refreshDeletedMessagesCount() {
        PatataDeletedMessagesManager.getInstance().getDeletedCount(currentAccount, count -> {
            if (deletedMessagesCountCached != count) {
                deletedMessagesCountCached = count;
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        });
    }

    @Override
    protected CharSequence getTitle() {
        switch (screenType) {
            case SCREEN_APPEARANCE:
                return getString(R.string.PatataCategoryAppearanceTitle);
            case SCREEN_CHATS_MESSAGES:
                return getString(R.string.PatataCategoryChatsTitle);
            case SCREEN_TRANSLATION:
                return getString(R.string.PatataCategoryTranslationTitle);
            case SCREEN_VOICE_TRANSCRIPTION:
                return getString(R.string.PatataCategoryVoiceTitle);
            case SCREEN_PRIVACY:
                return getString(R.string.PatataCategoryPrivacyTitle);
            case SCREEN_BATTERY:
                return getString(R.string.PatataCategoryBatteryTitle);
            case SCREEN_ABOUT:
                return getString(R.string.PatataCategoryAboutTitle);
            case SCREEN_UPDATES:
                return getString(R.string.PatataUpdatesTitle);
            case SCREEN_MAIN:
            default:
                return getString(R.string.PatataSettingsTitle);
        }
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        applyPatataGlassSections();
        listView.setClipToPadding(false);
        if (screenType == SCREEN_MAIN && parentLayout != null && parentLayout.isRightLayout()) {
            actionBar.setBackButtonImage(R.drawable.ic_ab_close);
        } else {
            actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        }
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        if (screenType == SCREEN_MAIN || screenType == SCREEN_CHATS_MESSAGES) {
            refreshDeletedMessagesCount();
        }
        return fragmentView;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        switch (screenType) {
            case SCREEN_APPEARANCE:
                fillAppearanceItems(items);
                break;
            case SCREEN_CHATS_MESSAGES:
                fillChatsMessagesItems(items);
                break;
            case SCREEN_TRANSLATION:
                fillTranslationItems(items);
                break;
            case SCREEN_VOICE_TRANSCRIPTION:
                fillVoiceTranscriptionItems(items);
                break;
            case SCREEN_PRIVACY:
                fillPrivacyItems(items);
                break;
            case SCREEN_BATTERY:
                fillBatteryItems(items);
                break;
            case SCREEN_ABOUT:
                fillAboutItems(items);
                break;
            case SCREEN_UPDATES:
                fillUpdatesItems(items);
                break;
            case SCREEN_MAIN:
            default:
                fillMainCategoryItems(items);
                break;
        }
    }

    private void fillMainCategoryItems(ArrayList<UItem> items) {
        final boolean isDark = Theme.isCurrentThemeDark();
        final IconBackgroundColors identityIconColors = isDark
                ? IconBackgroundColors.PATATA_TWILIGHT
                : IconBackgroundColors.PATATA_COTTON_CANDY;
        final String activeDesignLabel = getDesignStyleLabel();
        final boolean deepSleepEnabled = PatataConfig.isDeepSleepEnabled();
        final IconBackgroundColors batteryColors = deepSleepEnabled
                ? IconBackgroundColors.GREEN
                : IconBackgroundColors.ORANGE_DEEP;

        // Bloque 1: Personalización y funciones
        items.add(UItem.asHeader(getString(R.string.PatataCategoriesSectionGeneral)));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_APPEARANCE,
                identityIconColors.top,
                identityIconColors.bottom,
                R.drawable.settings_chat,
                getString(R.string.PatataCategoryAppearanceTitle),
                getString(R.string.PatataCategoryAppearanceSub),
                activeDesignLabel
        ));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_CHATS,
                IconBackgroundColors.BLUE_LIGHT.top,
                IconBackgroundColors.BLUE_LIGHT.bottom,
                R.drawable.settings_folders,
                getString(R.string.PatataCategoryChatsTitle),
                getString(R.string.PatataCategoryChatsSub),
                deletedMessagesCountCached > 0 ? String.valueOf(deletedMessagesCountCached) : null
        ));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_TRANSLATION,
                IconBackgroundColors.BLUE.top,
                IconBackgroundColors.BLUE.bottom,
                R.drawable.settings_language,
                getString(R.string.PatataCategoryTranslationTitle),
                getString(R.string.PatataCategoryTranslationSub),
                null
        ));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_VOICE,
                IconBackgroundColors.PURPLE.top,
                IconBackgroundColors.PURPLE.bottom,
                R.drawable.settings_sounds,
                getString(R.string.PatataCategoryVoiceTitle),
                getString(R.string.PatataCategoryVoiceSub),
                null
        ));
        items.add(UItem.asShadow(null));

        // Bloque 2: Privacidad y rendimiento
        items.add(UItem.asHeader(getString(R.string.PatataCategoriesSectionSecurity)));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_PRIVACY,
                IconBackgroundColors.GREEN.top,
                IconBackgroundColors.GREEN.bottom,
                R.drawable.settings_privacy,
                getString(R.string.PatataCategoryPrivacyTitle),
                getString(R.string.PatataCategoryPrivacySub),
                null
        ));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_BATTERY,
                batteryColors.top,
                batteryColors.bottom,
                R.drawable.settings_power,
                getString(R.string.PatataCategoryBatteryTitle),
                getString(R.string.PatataCategoryBatterySub),
                getString(deepSleepEnabled ? R.string.PatataBatteryStatusRestricted : R.string.PatataBatteryStatusNormal)
        ));
        items.add(UItem.asShadow(null));

        // Bloque 3: Información y Actualizaciones
        items.add(UItem.asHeader(getString(R.string.PatataCategoriesSectionInfo)));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_UPDATES,
                IconBackgroundColors.BLUE_DEEP.top,
                IconBackgroundColors.BLUE_DEEP.bottom,
                R.drawable.msg_download,
                getString(R.string.PatataUpdatesTitle),
                getString(R.string.PatataUpdatesSub),
                getUpdatesSummaryBadge()
        ));
        items.add(PatataCategoryCell.Factory.of(
                ITEM_CATEGORY_ABOUT,
                IconBackgroundColors.CYAN.top,
                IconBackgroundColors.CYAN.bottom,
                R.drawable.settings_features,
                getString(R.string.PatataCategoryAboutTitle),
                getString(R.string.PatataCategoryAboutSub),
                "v" + PatataConfig.PATATA_VERSION_NAME
        ));
    }

    private void fillAppearanceItems(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PatataDesignStyleTitle)));
        items.add(SettingsActivity.SettingCell.Factory.of(
                ITEM_DESIGN_STYLE,
                IconBackgroundColors.PURPLE.top,
                IconBackgroundColors.PURPLE.bottom,
                R.drawable.settings_chat,
                getString(R.string.PatataDesignStyleTitle),
                getDesignStyleLabel()
        ));
        items.add(UItem.asShadow(getString(R.string.PatataDesignStyleFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataSnowTitle)));
        items.add(SettingsActivity.SettingCell.Factory.of(
                ITEM_SNOW_MODE,
                IconBackgroundColors.BLUE_LIGHT.top,
                IconBackgroundColors.BLUE_LIGHT.bottom,
                R.drawable.settings_chat,
                getString(R.string.PatataSnowTitle),
                getSnowModeLabel(PatataConfig.getSnowEffectMode())
        ));
        items.add(UItem.asShadow(getString(R.string.PatataSnowDesc)));

        items.add(UItem.asHeader(getString(R.string.PatataHomeWallpaperSection)));
        final boolean hwActive = PatataHomeWallpaperManager.getInstance().isWallpaperActive();
        items.add(SettingsActivity.SettingCell.Factory.of(
                ITEM_HOME_WALLPAPER_CHOOSE,
                IconBackgroundColors.PURPLE.top,
                IconBackgroundColors.PURPLE.bottom,
                R.drawable.msg_photos,
                getString(R.string.PatataHomeWallpaperChoose),
                getString(hwActive ? R.string.PatataHomeWallpaperActive : R.string.PatataHomeWallpaperDefault)
        ));
        if (hwActive) {
            items.add(UItem.asButton(
                    ITEM_HOME_WALLPAPER_EDIT,
                    getString(R.string.PatataHomeWallpaperEdit)
            ));
            final int scaleMode = PatataConfig.getHomeWallpaperScaleMode();
            items.add(UItem.asButton(
                    ITEM_HOME_WALLPAPER_MODE,
                    getString(R.string.PatataHomeWallpaperModeTitle),
                    getString(scaleMode == PatataConfig.HOME_WALLPAPER_MODE_FIT
                            ? R.string.PatataHomeWallpaperModeFit
                            : R.string.PatataHomeWallpaperModeFill)
            ));
            items.add(UItem.asButton(
                    ITEM_HOME_WALLPAPER_RESET,
                    getString(R.string.PatataHomeWallpaperReset)
            ));
        }
        items.add(UItem.asShadow(getString(R.string.PatataHomeWallpaperFooter)));
    }

    private void fillChatsMessagesItems(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PatataSectionChatList)));
        items.add(UItem.asCheck(
                ITEM_HIDE_STORIES,
                getString(R.string.PatataHideStoriesTitle)
        ).setChecked(PatataConfig.isHideStoriesEnabled()));
        items.add(UItem.asCheck(
                ITEM_HIDE_ARCHIVED,
                getString(R.string.PatataHideArchivedTitle)
        ).setChecked(PatataConfig.isHideArchivedChatsEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataChatListFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataDeletedMessagesSectionHeader)));
        items.add(UItem.asCheck(
                ITEM_DELETED_ENABLED,
                getString(R.string.PatataDeletedMessagesEnable)
        ).setChecked(PatataConfig.isDeletedMessagesLogEnabled()));
        items.add(UItem.asCheck(
                ITEM_DELETED_SHOW_IN_CHAT,
                getString(R.string.PatataShowDeletedInChatTitle)
        ).setChecked(PatataConfig.isShowDeletedMessagesInChatEnabled()));
        items.add(UItem.asCheck(
                ITEM_DELETED_KEEP_SELF_DELETED_IN_CHAT,
                getString(R.string.PatataKeepSelfDeletedInChatTitle)
        ).setChecked(PatataConfig.isKeepSelfDeletedInChatEnabled()));
        items.add(UItem.asButton(
                ITEM_DELETED_LIMIT,
                getString(R.string.PatataDeletedMessagesLimit),
                LocaleController.formatString(R.string.PatataDeletedMessagesLimitFormat, PatataConfig.getDeletedMessagesLimit())
        ));
        items.add(SettingsActivity.SettingCell.Factory.of(
                ITEM_DELETED_VIEW_HISTORY,
                IconBackgroundColors.PURPLE.top,
                IconBackgroundColors.PURPLE.bottom,
                R.drawable.msg_delete,
                getString(R.string.PatataDeletedMessagesViewHistory),
                getString(R.string.PatataDeletedMessagesViewHistorySub),
                String.valueOf(deletedMessagesCountCached)
        ));
        items.add(UItem.asButton(
                ITEM_DELETED_CLEAR_HISTORY,
                getString(R.string.PatataDeletedMessagesClearAll)
        ).red());
        items.add(UItem.asShadow(getString(R.string.PatataDeletedMessagesPrivacyInfo)));
    }

    private void fillTranslationItems(ArrayList<UItem> items) {
        final PatataTranslationManager translationManager = PatataTranslationManager.getInstance();
        items.add(UItem.asHeader(getString(R.string.PatataSectionTranslation)));
        items.add(UItem.asCheck(
                ITEM_TRANSLATE_ENABLED,
                getString(R.string.PatataTranslateEnableMenu)
        ).setChecked(PatataConfig.isTranslationEnabled()));
        items.add(UItem.asCheck(
                ITEM_TRANSLATE_CONTINUOUS_BAR,
                getString(R.string.PatataContinuousTranslateBar)
        ).setChecked(PatataConfig.isContinuousTranslateBarEnabled()));
        items.add(UItem.asButton(
                ITEM_TRANSLATE_PROVIDER,
                getString(R.string.PatataTranslateProviderTitle),
                translationManager.getProviderDisplayName(PatataConfig.getTranslationProvider())
        ));
        items.add(UItem.asButton(
                ITEM_TRANSLATE_TARGET_LANG,
                getString(R.string.PatataTranslateTargetLangTitle),
                translationManager.getLanguageDisplayName(PatataConfig.getConfiguredTargetLanguage())
        ));
        items.add(UItem.asButton(
                ITEM_TRANSLATE_DISPLAY_MODE,
                getString(R.string.PatataTranslateDisplayModeTitle),
                translationManager.getDisplayModeName(PatataConfig.getTranslationDisplayMode())
        ));
        items.add(UItem.asShadow(getString(R.string.PatataTranslateSettingsFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataTranslateManageSection)));
        items.add(UItem.asButton(
                ITEM_TRANSLATE_CLEAR_CACHE,
                getString(R.string.PatataTranslateClearCache),
                String.valueOf(translationManager.getCacheSize())
        ));
        items.add(UItem.asButton(
                ITEM_TRANSLATE_RESET,
                getString(R.string.PatataTranslateResetDefaults)
        ));
        items.add(UItem.asShadow(null));
    }

    private void fillVoiceTranscriptionItems(ArrayList<UItem> items) {
        final PatataTranslationManager translationManager = PatataTranslationManager.getInstance();
        final PatataVoiceTranscriptionController voiceController = PatataVoiceTranscriptionController.getInstance();

        items.add(UItem.asHeader(getString(R.string.PatataSectionVoiceTranscription)));
        items.add(UItem.asCheck(
                ITEM_VOICE_TRANSCRIBE_ENABLED,
                getString(R.string.PatataVoiceTranscriptionEnable)
        ).setChecked(PatataConfig.isVoiceTranscriptionEnabled()));
        items.add(UItem.asButton(
                ITEM_VOICE_TRANSCRIBE_PROVIDER,
                getString(R.string.PatataVoiceTranscriptionProviderTitle),
                voiceController.getProviderDisplayName(PatataConfig.getVoiceTranscriptionProvider())
        ));
        items.add(UItem.asButton(
                ITEM_VOICE_TRANSCRIBE_LANG,
                getString(R.string.PatataVoiceTranscriptionLangTitle),
                translationManager.getLanguageDisplayName(PatataConfig.getVoiceTranscriptionLanguage())
        ));
        items.add(UItem.asCheck(
                ITEM_VOICE_TRANSCRIBE_TRANSLATE,
                getString(R.string.PatataVoiceTranscriptionTranslateToggle)
        ).setChecked(PatataConfig.isVoiceTranscriptionTranslateEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataVoiceTranscriptionPrivacyFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataVoiceToMusicTitle)));
        items.add(UItem.asCheck(
                ITEM_VOICE_TO_MUSIC,
                getString(R.string.PatataVoiceToMusicTitle)
        ).setChecked(PatataConfig.isVoiceToMusicEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataVoiceToMusicDesc)));

        items.add(UItem.asHeader(getString(R.string.PatataVoiceSavedSection)));
        items.add(UItem.asButton(
                ITEM_VOICE_TRANSCRIBE_CLEAR_CACHE,
                getString(R.string.PatataVoiceTranscriptionClearCache),
                String.valueOf(voiceController.getCacheSize())
        ));
        items.add(UItem.asShadow(null));
    }

    private void fillPrivacyItems(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PatataSectionGhostMode)));
        items.add(UItem.asCheck(
                ITEM_GHOST_HIDE_TYPING,
                getString(R.string.PatataGhostHideTypingTitle)
        ).setChecked(PatataConfig.isGhostHideTypingEnabled()));
        items.add(UItem.asCheck(
                ITEM_GHOST_HIDE_STORY_VIEWS,
                getString(R.string.PatataGhostHideStoryViewsTitle)
        ).setChecked(PatataConfig.isGhostHideStoryViewsEnabled()));
        items.add(UItem.asCheck(
                ITEM_GHOST_HIDE_ONLINE,
                getString(R.string.PatataGhostHideOnlineTitle)
        ).setChecked(PatataConfig.isGhostHideOnlineEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataGhostModeFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataSectionRestrictionsBypass)));
        items.add(UItem.asCheck(
                ITEM_ALLOW_COPY_FORWARD,
                getString(R.string.PatataAllowCopyForwardTitle)
        ).setChecked(PatataConfig.isAllowCopyAndForwardEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataAllowCopyForwardDesc)));

        items.add(UItem.asHeader(getString(R.string.PatataAllowScreenshotsTitle)));
        items.add(UItem.asCheck(
                ITEM_ALLOW_SCREENSHOTS,
                getString(R.string.PatataAllowScreenshotsTitle)
        ).setChecked(PatataConfig.isAllowScreenshotsEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataAllowScreenshotsDesc)));

        items.add(UItem.asHeader(getString(R.string.PatataSectionBlockedUsers)));
        items.add(UItem.asCheck(
                ITEM_BLOCKED_HIDE_IN_GROUPS,
                getString(R.string.PatataHideBlockedInGroupsToggle)
        ).setChecked(PatataConfig.isHideBlockedUsersInGroupsEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataHideBlockedInGroupsFooter)));
    }

    private void fillBatteryItems(ArrayList<UItem> items) {
        final boolean deepSleepEnabled = PatataConfig.isDeepSleepEnabled();
        final IconBackgroundColors batteryColors = deepSleepEnabled
                ? IconBackgroundColors.GREEN
                : IconBackgroundColors.BLUE;

        items.add(UItem.asHeader(getString(R.string.PatataSectionBatterySaver)));
        items.add(UItem.asCheck(
                ITEM_BATTERY_ALLOW_BG,
                getString(R.string.PatataDeepSleepToggle)
        ).setChecked(deepSleepEnabled));
        items.add(SettingsActivity.SettingCell.Factory.of(
                ITEM_BATTERY_STATUS,
                batteryColors.top,
                batteryColors.bottom,
                R.drawable.settings_power,
                getString(R.string.PatataBatteryStatusTitle),
                getString(deepSleepEnabled ? R.string.PatataDeepSleepEnabledDesc : R.string.PatataDeepSleepDisabledDesc),
                getString(deepSleepEnabled ? R.string.PatataBatteryStatusRestricted : R.string.PatataBatteryStatusNormal)
        ));
        items.add(UItem.asShadow(getString(R.string.PatataDeepSleepWarningFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataTransferOptimizerSectionHeader)));
        items.add(UItem.asCheck(
                ITEM_TRANSFER_OPTIMIZER,
                getString(R.string.PatataTransferOptimizerTitle)
        ).setChecked(PatataConfig.isTransferOptimizerEnabled()));
        items.add(UItem.asShadow(getString(R.string.PatataTransferOptimizerDesc)));
    }

    private void fillAboutItems(ArrayList<UItem> items) {
        String abi = Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0
                ? Build.SUPPORTED_ABIS[0]
                : Build.CPU_ABI;
        String deviceInfo = Build.MANUFACTURER + " " + Build.MODEL
                + " • Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";

        items.add(UItem.asHeader(getString(R.string.PatataSectionAbout)));
        items.add(UItem.asButton(
                ITEM_ABOUT_PROJECT,
                getString(R.string.PatataAboutProject),
                PatataConfig.PROJECT_NAME
        ));
        items.add(UItem.asButton(
                ITEM_ABOUT_VERSION,
                getString(R.string.PatataAboutVersion),
                "v" + PatataConfig.PATATA_VERSION_NAME + " (" + PatataConfig.PATATA_VERSION_CODE + ")"
        ));
        items.add(UItem.asButton(
                ITEM_ABOUT_BASE,
                getString(R.string.PatataAboutTelegramBase),
                "v" + PatataConfig.BASE_TELEGRAM_VERSION + " (" + PatataConfig.BASE_TELEGRAM_CODE + ") • " + PatataConfig.BASE_TELEGRAM_COMMIT
        ));
        items.add(UItem.asButton(
                ITEM_ABOUT_ARCH,
                getString(R.string.PatataAboutArchitecture),
                abi
        ));
        items.add(UItem.asButton(
                ITEM_ABOUT_DEVICE,
                getString(R.string.PatataAboutDeviceTitle),
                deviceInfo
        ));
        items.add(UItem.asShadow(getString(R.string.PatataAboutFooter)));

        items.add(UItem.asHeader(getString(R.string.PatataAboutCreditsSection)));
        items.add(UItem.asButton(
                ITEM_ABOUT_CREATOR,
                getString(R.string.PatataAboutCreatorTitle),
                PatataConfig.CREATOR_NAME
        ));
        items.add(UItem.asButton(
                ITEM_ABOUT_CREATOR_USERNAME,
                getString(R.string.PatataAboutCreatorUsernameTitle),
                "@" + PatataConfig.CREATOR_USERNAME
        ));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) {
            return;
        }
        switch (item.id) {
            case ITEM_CATEGORY_APPEARANCE:
                presentFragment(new PatataSettingsActivity(SCREEN_APPEARANCE));
                break;
            case ITEM_CATEGORY_CHATS:
                presentFragment(new PatataSettingsActivity(SCREEN_CHATS_MESSAGES));
                break;
            case ITEM_CATEGORY_TRANSLATION:
                presentFragment(new PatataSettingsActivity(SCREEN_TRANSLATION));
                break;
            case ITEM_CATEGORY_VOICE:
                presentFragment(new PatataSettingsActivity(SCREEN_VOICE_TRANSCRIPTION));
                break;
            case ITEM_CATEGORY_PRIVACY:
                presentFragment(new PatataSettingsActivity(SCREEN_PRIVACY));
                break;
            case ITEM_CATEGORY_BATTERY:
                presentFragment(new PatataSettingsActivity(SCREEN_BATTERY));
                break;
            case ITEM_CATEGORY_ABOUT:
                presentFragment(new PatataSettingsActivity(SCREEN_ABOUT));
                break;
            case ITEM_CATEGORY_UPDATES:
                presentFragment(new PatataSettingsActivity(SCREEN_UPDATES));
                break;
            case ITEM_UPDATE_CHECK:
                pendingOpenModalAfterCheck = true;
                PatataUpdateManager.getInstance().checkForUpdates();
                break;
            case ITEM_UPDATE_AVAILABLE:
                if (PatataUpdateManager.getInstance().getLatestUpdate() != null) {
                    showUpdateModalIfPossible();
                }
                break;
            case ITEM_UPDATE_ACTION: {
                PatataUpdateManager um = PatataUpdateManager.getInstance();
                if (um.getLatestUpdate() != null) {
                    showUpdateModalIfPossible();
                } else if (um.getState() == PatataUpdateManager.State.READY_TO_INSTALL) {
                    if (getParentActivity() != null && !um.installDownloadedApk(getParentActivity())) {
                        if (um.getLastError() == PatataUpdateManager.ErrorCode.NONE) {
                            BulletinFactory.of(this).createSimpleBulletin(
                                    R.raw.info,
                                    getString(R.string.PatataUpdatesPermissionNeeded)
                            ).show();
                        }
                    }
                } else if (um.getState() == PatataUpdateManager.State.UPDATE_AVAILABLE
                        || um.getState() == PatataUpdateManager.State.CANCELLED
                        || um.getState() == PatataUpdateManager.State.PAUSED
                        || um.getState() == PatataUpdateManager.State.ERROR) {
                    um.startDownload();
                }
                break;
            }
            case ITEM_UPDATE_CANCEL:
                PatataUpdateManager.getInstance().cancelDownload();
                break;
            case ITEM_HOME_WALLPAPER_CHOOSE: {
                org.telegram.messenger.patatagram.ui.PatataGalleryPicker.launchImagePicker(this, REQ_CODE_HOME_WALLPAPER);
                break;
            }
            case ITEM_HOME_WALLPAPER_MODE: {
                int nextMode = PatataConfig.getHomeWallpaperScaleMode() == PatataConfig.HOME_WALLPAPER_MODE_FILL
                        ? PatataConfig.HOME_WALLPAPER_MODE_FIT
                        : PatataConfig.HOME_WALLPAPER_MODE_FILL;
                PatataConfig.setHomeWallpaperScaleMode(nextMode);
                PatataHomeWallpaperManager.getInstance().notifyPreferencesChanged();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            }
            case ITEM_HOME_WALLPAPER_EDIT:
                presentFragment(new PatataWallpaperEditorActivity(null));
                break;
            case ITEM_HOME_WALLPAPER_RESET:
                PatataHomeWallpaperManager.getInstance().resetWallpaper();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.info,
                        getString(R.string.PatataHomeWallpaperResetDone)
                ).show();
                break;
            case ITEM_MODE_SYSTEM:
                applyThemeModeSelection(PatataConfig.THEME_MODE_SYSTEM);
                break;
            case ITEM_MODE_TWILIGHT:
                applyThemeModeSelection(PatataConfig.THEME_MODE_TWILIGHT);
                break;
            case ITEM_MODE_COTTON_CANDY:
                applyThemeModeSelection(PatataConfig.THEME_MODE_COTTON_CANDY);
                break;
            case ITEM_MODE_MATERIAL_YOU:
                if (PatataMaterialYouHelper.isSupported()) {
                    applyThemeModeSelection(PatataConfig.THEME_MODE_MATERIAL_YOU);
                } else {
                    BulletinFactory.of(this).createSimpleBulletin(
                            R.raw.info,
                            getString(R.string.PatataThemeMaterialYouNotSupported)
                    ).show();
                }
                break;
            case ITEM_SNOW_MODE:
                showSnowModeDialog();
                break;
            case ITEM_HIDE_STORIES:
                boolean hideStories = !PatataConfig.isHideStoriesEnabled();
                PatataConfig.setHideStoriesEnabled(hideStories);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.storiesUpdated);
                break;
            case ITEM_HIDE_ARCHIVED:
                boolean hideArchived = !PatataConfig.isHideArchivedChatsEnabled();
                PatataConfig.setHideArchivedChatsEnabled(hideArchived);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
                break;
            case ITEM_DESIGN_STYLE:
                presentFragment(new PatataDesignStyleActivity());
                break;
            case ITEM_APPEARANCE_PALETTE:
                showAppearanceModeDialog();
                break;
            case ITEM_APPEARANCE_THEMES:
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
                break;
            case ITEM_TRANSLATE_ENABLED:
                boolean nextEnabled = !PatataConfig.isTranslationEnabled();
                PatataConfig.setTranslationEnabled(nextEnabled);
                if (!nextEnabled) {
                    PatataContinuousTranslateController.getInstance().clearAllActiveDialogs();
                }
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_TRANSLATE_CONTINUOUS_BAR:
                boolean nextBar = !PatataConfig.isContinuousTranslateBarEnabled();
                PatataConfig.setContinuousTranslateBarEnabled(nextBar);
                if (!nextBar) {
                    PatataContinuousTranslateController.getInstance().clearAllActiveDialogs();
                }
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_TRANSLATE_PROVIDER:
                showTranslationProviderDialog();
                break;
            case ITEM_TRANSLATE_TARGET_LANG:
                showTranslationTargetLanguageDialog();
                break;
            case ITEM_TRANSLATE_DISPLAY_MODE:
                showTranslationDisplayModeDialog();
                break;
            case ITEM_TRANSLATE_CLEAR_CACHE:
                PatataTranslationManager.getInstance().clearCache();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.ic_delete,
                        getString(R.string.PatataTranslateCacheCleared)
                ).show();
                break;
            case ITEM_TRANSLATE_RESET:
                PatataConfig.resetTranslationSettings();
                PatataTranslationManager.getInstance().clearCache();
                PatataContinuousTranslateController.getInstance().clearAllActiveDialogs();
                notifyActiveChatFragmentsTranslationDisplayModeChanged();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.info,
                        getString(R.string.PatataTranslateDefaultsRestored)
                ).show();
                break;
            case ITEM_DELETED_ENABLED:
                PatataConfig.setDeletedMessagesLogEnabled(!PatataConfig.isDeletedMessagesLogEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_DELETED_SHOW_IN_CHAT:
                boolean nextShowInChat = !PatataConfig.isShowDeletedMessagesInChatEnabled();
                PatataConfig.setShowDeletedMessagesInChatEnabled(nextShowInChat);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_DELETED_KEEP_SELF_DELETED_IN_CHAT:
                boolean nextKeepSelf = !PatataConfig.isKeepSelfDeletedInChatEnabled();
                PatataConfig.setKeepSelfDeletedInChatEnabled(nextKeepSelf);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_DELETED_LIMIT:
                showDeletedMessagesLimitDialog();
                break;
            case ITEM_DELETED_VIEW_HISTORY:
                presentFragment(new PatataDeletedMessagesActivity());
                break;
            case ITEM_DELETED_CLEAR_HISTORY:
                showClearDeletedMessagesDialog();
                break;
            case ITEM_BATTERY_ALLOW_BG:
            case ITEM_BATTERY_STATUS:
                boolean nextDeepSleep = !PatataConfig.isDeepSleepEnabled();
                PatataBackgroundManager.getInstance().setDeepSleepEnabled(nextDeepSleep);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.info,
                        getString(nextDeepSleep ? R.string.PatataBatterySaverEnabledToast : R.string.PatataBatterySaverDisabledToast)
                ).show();
                break;
            case ITEM_TRANSFER_OPTIMIZER:
                PatataConfig.setTransferOptimizerEnabled(!PatataConfig.isTransferOptimizerEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_VOICE_TO_MUSIC:
                PatataConfig.setVoiceToMusicEnabled(!PatataConfig.isVoiceToMusicEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_VOICE_TRANSCRIBE_ENABLED:
                PatataConfig.setVoiceTranscriptionEnabled(!PatataConfig.isVoiceTranscriptionEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_VOICE_TRANSCRIBE_PROVIDER:
                showVoiceTranscriptionProviderDialog();
                break;
            case ITEM_VOICE_TRANSCRIBE_LANG:
                showVoiceTranscriptionLanguageDialog();
                break;
            case ITEM_VOICE_TRANSCRIBE_TRANSLATE:
                PatataConfig.setVoiceTranscriptionTranslateEnabled(!PatataConfig.isVoiceTranscriptionTranslateEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_VOICE_TRANSCRIBE_CLEAR_CACHE:
                PatataVoiceTranscriptionController.getInstance().clearCache();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                BulletinFactory.of(this).createSimpleBulletin(
                        R.raw.ic_delete,
                        getString(R.string.PatataVoiceTranscriptionCacheCleared)
                ).show();
                break;
            case ITEM_GHOST_HIDE_TYPING:
                PatataConfig.setGhostHideTypingEnabled(!PatataConfig.isGhostHideTypingEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_GHOST_HIDE_STORY_VIEWS:
                PatataConfig.setGhostHideStoryViewsEnabled(!PatataConfig.isGhostHideStoryViewsEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_GHOST_HIDE_ONLINE:
                PatataConfig.setGhostHideOnlineEnabled(!PatataConfig.isGhostHideOnlineEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_ALLOW_COPY_FORWARD:
                PatataConfig.setAllowCopyAndForwardEnabled(!PatataConfig.isAllowCopyAndForwardEnabled());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_ALLOW_SCREENSHOTS:
                boolean nextScreenshots = !PatataConfig.isAllowScreenshotsEnabled();
                PatataConfig.setAllowScreenshotsEnabled(nextScreenshots);
                if (nextScreenshots && getParentActivity() != null && getParentActivity().getWindow() != null) {
                    try {
                        getParentActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
                    } catch (Exception ignore) {
                    }
                }
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_BLOCKED_HIDE_IN_GROUPS:
                boolean nextHideBlocked = !PatataConfig.isHideBlockedUsersInGroupsEnabled();
                PatataConfig.setHideBlockedUsersInGroupsEnabled(nextHideBlocked);
                if (!nextHideBlocked) {
                    PatataBlockedUsersController.getInstance().clearRevealedMessages();
                } else {
                    PatataBlockedUsersController.getInstance().ensureBlockedPeersLoaded(currentAccount);
                }
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
            case ITEM_ABOUT_PROJECT:
            case ITEM_ABOUT_VERSION:
            case ITEM_ABOUT_BASE:
            case ITEM_ABOUT_ARCH:
            case ITEM_ABOUT_DEVICE:
            case ITEM_ABOUT_CREATOR:
            case ITEM_ABOUT_CREDITS:
                copyTechnicalSummaryToClipboard();
                break;
            case ITEM_ABOUT_CREATOR_USERNAME:
                MessagesController.getInstance(currentAccount).openByUserName(PatataConfig.CREATOR_USERNAME, this, 0);
                break;
            default:
                break;
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (item != null && (item.id >= ITEM_ABOUT_PROJECT && item.id <= ITEM_ABOUT_CREDITS || item.id == ITEM_APPEARANCE_PALETTE)) {
            copyTechnicalSummaryToClipboard();
            return true;
        }
        return false;
    }

    private void showDeletedMessagesLimitDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final int[] limits = PatataConfig.DELETED_MESSAGES_LIMIT_OPTIONS;
        final CharSequence[] options = new CharSequence[limits.length];
        for (int i = 0; i < limits.length; i++) {
            options[i] = LocaleController.formatString(R.string.PatataDeletedMessagesLimitFormat, limits[i]);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataDeletedMessagesSelectLimitTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which >= 0 && which < limits.length) {
                PatataConfig.setDeletedMessagesLimit(limits[which]);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                PatataDeletedMessagesManager.getInstance().pruneToCurrentLimit(currentAccount, this::refreshDeletedMessagesCount);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showClearDeletedMessagesDialog() {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataDeletedMessagesClearConfirmTitle));
        builder.setMessage(getString(R.string.PatataDeletedMessagesClearConfirmText));
        builder.setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
            PatataDeletedMessagesManager.getInstance().clearAllHistory(currentAccount, () -> {
                deletedMessagesCountCached = 0;
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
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

    private void showAppearanceModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final boolean monetSupported = PatataMaterialYouHelper.isSupported();
        final CharSequence[] options = monetSupported
                ? new CharSequence[]{
                        getString(R.string.PatataThemeModeSystem),
                        getString(R.string.PatataThemeModeTwilight),
                        getString(R.string.PatataThemeModeCottonCandy),
                        getString(R.string.PatataThemeModeMaterialYou)
                }
                : new CharSequence[]{
                        getString(R.string.PatataThemeModeSystem),
                        getString(R.string.PatataThemeModeTwilight),
                        getString(R.string.PatataThemeModeCottonCandy)
                };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataAppearanceSelectorTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                applyThemeModeSelection(PatataConfig.THEME_MODE_SYSTEM);
            } else if (which == 1) {
                applyThemeModeSelection(PatataConfig.THEME_MODE_TWILIGHT);
            } else if (which == 2) {
                applyThemeModeSelection(PatataConfig.THEME_MODE_COTTON_CANDY);
            } else if (which == 3) {
                applyThemeModeSelection(PatataConfig.THEME_MODE_MATERIAL_YOU);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showTranslationProviderDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final String[] providerIds = new String[]{
                PatataConfig.PROVIDER_GOOGLE_WEB,
                PatataConfig.PROVIDER_TELEGRAM_NATIVE
        };
        final CharSequence[] options = new CharSequence[]{
                getString(R.string.PatataTranslateProviderGoogle),
                getString(R.string.PatataTranslateProviderTelegram)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataTranslateSelectProviderTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which >= 0 && which < providerIds.length) {
                PatataConfig.setTranslationProvider(providerIds[which]);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showTranslationTargetLanguageDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final PatataTranslationManager manager = PatataTranslationManager.getInstance();
        final List<PatataTranslationManager.LanguageOption> langs = manager.getSupportedLanguages();
        final CharSequence[] options = new CharSequence[langs.size() + 1];
        options[0] = manager.getLanguageDisplayName(PatataConfig.TARGET_LANG_AUTO);
        for (int i = 0; i < langs.size(); i++) {
            PatataTranslationManager.LanguageOption opt = langs.get(i);
            options[i + 1] = opt.nativeName + " (" + opt.code.toUpperCase(Locale.ROOT) + ")";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataTranslateSelectLanguageTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                PatataConfig.setConfiguredTargetLanguage(PatataConfig.TARGET_LANG_AUTO);
            } else if (which > 0 && which <= langs.size()) {
                PatataConfig.setConfiguredTargetLanguage(langs.get(which - 1).code);
            }
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showTranslationDisplayModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final int[] modes = new int[]{
                PatataConfig.TRANSLATE_DISPLAY_ONLY_TRANSLATION,
                PatataConfig.TRANSLATE_DISPLAY_BOTH
        };
        final CharSequence[] options = new CharSequence[]{
                getString(R.string.PatataTranslateDisplayOnlyTranslation),
                getString(R.string.PatataTranslateDisplayBoth)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataTranslateSelectDisplayModeTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which >= 0 && which < modes.length) {
                PatataConfig.setTranslationDisplayMode(modes[which]);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                notifyActiveChatFragmentsTranslationDisplayModeChanged();
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void notifyActiveChatFragmentsTranslationDisplayModeChanged() {
        if (parentLayout == null || parentLayout.getFragmentStack() == null) {
            return;
        }
        List<BaseFragment> stack = parentLayout.getFragmentStack();
        for (int i = 0; i < stack.size(); i++) {
            BaseFragment fragment = stack.get(i);
            if (fragment instanceof ChatActivity) {
                ((ChatActivity) fragment).refreshPatataContinuousTranslationDisplayModeInChat();
            }
        }
    }

    private void showVoiceTranscriptionProviderDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final String[] providerIds = new String[]{
                PatataConfig.VOICE_PROVIDER_AUTO,
                PatataConfig.VOICE_PROVIDER_TELEGRAM,
                PatataConfig.VOICE_PROVIDER_ANDROID_LOCAL
        };
        final CharSequence[] options = new CharSequence[]{
                getString(R.string.PatataVoiceProviderAuto),
                getString(R.string.PatataVoiceProviderTelegram),
                getString(R.string.PatataVoiceProviderAndroidLocal)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataVoiceTranscriptionProviderTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which >= 0 && which < providerIds.length) {
                PatataConfig.setVoiceTranscriptionProvider(providerIds[which]);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showVoiceTranscriptionLanguageDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final PatataTranslationManager manager = PatataTranslationManager.getInstance();
        final List<PatataTranslationManager.LanguageOption> langs = manager.getSupportedLanguages();
        final CharSequence[] options = new CharSequence[langs.size() + 1];
        options[0] = manager.getLanguageDisplayName(PatataConfig.TARGET_LANG_AUTO);
        for (int i = 0; i < langs.size(); i++) {
            PatataTranslationManager.LanguageOption opt = langs.get(i);
            options[i + 1] = opt.nativeName + " (" + opt.code.toUpperCase(Locale.ROOT) + ")";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataVoiceTranscriptionLangTitle));
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                PatataConfig.setVoiceTranscriptionLanguage(PatataConfig.TARGET_LANG_AUTO);
            } else if (which > 0 && which <= langs.size()) {
                PatataConfig.setVoiceTranscriptionLanguage(langs.get(which - 1).code);
            }
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private String getSnowModeLabel(int mode) {
        if (mode == PatataConfig.SNOW_MODE_ALWAYS_ON) {
            return getString(R.string.PatataSnowModeAlwaysOn);
        }
        if (mode == PatataConfig.SNOW_MODE_OFF) {
            return getString(R.string.PatataSnowModeOff);
        }
        return getString(R.string.PatataSnowModeAuto);
    }

    private void showSnowModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final CharSequence[] options = new CharSequence[]{
                getString(R.string.PatataSnowModeAuto),
                getString(R.string.PatataSnowModeAlwaysOn),
                getString(R.string.PatataSnowModeOff)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.PatataSnowTitle));
        builder.setItems(options, (dialog, which) -> {
            PatataConfig.setSnowEffectMode(which);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            if (getParentActivity() instanceof LaunchActivity) {
                ((LaunchActivity) getParentActivity()).refreshPatataSnowOverlay();
            }
        });
        showDialog(builder.create());
    }

    private void applyThemeModeSelection(int mode) {
        isApplyingThemeManually = true;
        try {
            Theme.applyPatataThemeMode(mode);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            if (parentLayout != null) {
                parentLayout.rebuildAllFragmentViews(true, true);
            }
        } finally {
            AndroidUtilities.runOnUIThread(() -> isApplyingThemeManually = false);
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme && !isApplyingThemeManually) {
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            if (parentLayout != null) {
                parentLayout.rebuildAllFragmentViews(false, false);
            }
        }
    }

    private void copyTechnicalSummaryToClipboard() {
        String summary = PatataConfig.getFullVersionSummary()
                + " | " + PatataConfig.VISUAL_IDENTITY_NAME
                + " | Base: " + PatataConfig.getBaseTelegramSummary();
        if (AndroidUtilities.addToClipboard(summary)) {
            BulletinFactory.of(this).createCopyBulletin(getString(R.string.PatataCopiedInfo)).show();
        }
    }

    /**
     * Celda compacta de categoría inspirada en SettingsActivity.SettingCell con icono redondeado,
     * título destacado, descripción secundaria, valor opcional y flecha de navegación a la derecha.
     */
    public static class PatataCategoryCell extends LinearLayout implements Theme.Colorable {

        private final Theme.ResourcesProvider resourcesProvider;
        private final SettingsActivity.SettingCell.Background iconBackground;
        private final FrameLayout iconLayout;
        private final ImageView iconView;
        private final LinearLayout textLayout;
        private final TextView titleView;
        private final TextView subtitleView;
        private final TextView valueView;
        private final ImageView arrowView;
        private boolean hasBackground = true;
        private boolean twoLines = true;

        public PatataCategoryCell(Context context, Theme.ResourcesProvider resourcesProvider) {
            super(context);
            this.resourcesProvider = resourcesProvider;
            setOrientation(HORIZONTAL);

            iconLayout = new FrameLayout(context);
            iconLayout.setBackground(iconBackground = new SettingsActivity.SettingCell.Background());

            iconView = new ImageView(context);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iconLayout.addView(iconView, LayoutHelper.createFrame(24, 24, Gravity.CENTER));

            textLayout = new LinearLayout(context);
            textLayout.setOrientation(VERTICAL);

            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            textLayout.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 0));

            subtitleView = new TextView(context);
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            subtitleView.setSingleLine(true);
            subtitleView.setEllipsize(TextUtils.TruncateAt.END);
            textLayout.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 3, 0, 0));

            valueView = new TextView(context);
            valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            valueView.setSingleLine(true);

            arrowView = new ImageView(context);
            arrowView.setImageResource(R.drawable.msg_arrowright);
            arrowView.setScaleType(ImageView.ScaleType.CENTER);

            if (LocaleController.isRTL) {
                arrowView.setScaleX(-1f);
                addView(arrowView, LayoutHelper.createLinear(20, 20, Gravity.CENTER_VERTICAL, 14, 0, 4, 0));
                addView(valueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 6, 0, 0, 0));
                addView(textLayout, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL | Gravity.FILL_HORIZONTAL, 12, 0, 18, 0));
                addView(iconLayout, LayoutHelper.createLinear(28, 28, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 18, 0));
            } else {
                addView(iconLayout, LayoutHelper.createLinear(28, 28, Gravity.CENTER_VERTICAL | Gravity.LEFT, 18, 0, 0, 0));
                addView(textLayout, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL | Gravity.FILL_HORIZONTAL, 18, 0, 12, 0));
                addView(valueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));
                addView(arrowView, LayoutHelper.createLinear(20, 20, Gravity.CENTER_VERTICAL, 4, 0, 14, 0));
            }
            updateColors();
        }

        @Override
        public void updateColors() {
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
            subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
            valueView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resourcesProvider));
            arrowView.setColorFilter(new PorterDuffColorFilter(
                    Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon, resourcesProvider),
                    PorterDuff.Mode.SRC_IN
            ));
            iconBackground.setDrawBorder(hasBackground && (resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark()));
        }

        public void set(
                int iconColorTop,
                int iconColorBottom,
                int icon,
                CharSequence title,
                CharSequence subtitle,
                CharSequence value
        ) {
            hasBackground = iconColorTop != 0 || iconColorBottom != 0;
            iconLayout.setVisibility(icon != 0 ? View.VISIBLE : View.GONE);
            iconBackground.setColor(iconColorTop, iconColorBottom);
            iconView.setImageResource(icon);
            titleView.setText(title);
            twoLines = !TextUtils.isEmpty(subtitle);
            subtitleView.setVisibility(twoLines ? View.VISIBLE : View.GONE);
            subtitleView.setText(subtitle);
            valueView.setVisibility(!TextUtils.isEmpty(value) ? View.VISIBLE : View.GONE);
            valueView.setText(value);
            updateColors();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(
                    MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(twoLines ? 60 : 50), MeasureSpec.EXACTLY)
            );
        }

        public static class Factory extends UItem.UItemFactory<PatataCategoryCell> {
            static {
                setup(new Factory());
            }

            @Override
            public PatataCategoryCell createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
                return new PatataCategoryCell(context, resourcesProvider);
            }

            @Override
            public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
                int iconColorTop = (int) item.longValue;
                int iconColorBottom = (int) (item.longValue >>> 32);
                ((PatataCategoryCell) view).set(
                        iconColorTop,
                        iconColorBottom,
                        item.iconResId,
                        item.text,
                        item.subtext,
                        item.textValue
                );
            }

            public static UItem of(
                    int id,
                    int iconColorTop,
                    int iconColorBottom,
                    int icon,
                    CharSequence title,
                    CharSequence subtitle,
                    CharSequence value
            ) {
                final UItem item = UItem.ofFactory(Factory.class);
                item.id = id;
                item.iconResId = icon;
                item.text = title;
                item.subtext = subtitle;
                item.textValue = value;
                item.longValue = ((long) iconColorBottom << 32) | (iconColorTop & 0xFFFFFFFFL);
                return item;
            }
        }
    }

    private String getDesignStyleLabel() {
        final int style = PatataConfig.getDesignStyle();
        if (style == PatataConfig.DESIGN_LIQUID_GLASS) {
            return getString(R.string.PatataDesignStyleLiquidGlass);
        }
        if (style == PatataConfig.DESIGN_BLUR) {
            return getString(R.string.PatataDesignStyleBlur);
        }
        return getString(R.string.PatataDesignStyleSolid);
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_CODE_HOME_WALLPAPER && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            presentFragment(new PatataWallpaperEditorActivity(data.getData()));
        }
    }

    private String getUpdatesSummaryBadge() {
        PatataUpdateManager um = PatataUpdateManager.getInstance();
        PatataUpdateManager.State state = um.getState();
        if (state == PatataUpdateManager.State.UPDATE_AVAILABLE || state == PatataUpdateManager.State.READY_TO_INSTALL) {
            PatataUpdateInfo info = um.getLatestUpdate();
            return info != null ? info.tagName : "New";
        }
        if (state == PatataUpdateManager.State.DOWNLOADING) {
            return um.getDownloadProgress() + "%";
        }
        return null;
    }

    private void fillUpdatesItems(ArrayList<UItem> items) {
        PatataUpdateManager um = PatataUpdateManager.getInstance();
        PatataUpdateManager.State state = um.getState();
        PatataUpdateInfo info = um.getLatestUpdate();

        items.add(UItem.asHeader(getString(R.string.PatataUpdatesTitle)));
        items.add(UItem.asButton(
                ITEM_UPDATE_INSTALLED,
                getString(R.string.PatataUpdatesInstalledVersion),
                "v" + um.getInstalledVersionName() + " (" + um.getInstalledVersionCode() + ")"
        ));
        items.add(UItem.asButton(
                ITEM_UPDATE_AVAILABLE,
                getString(R.string.PatataUpdatesAvailableVersion),
                info != null ? (info.tagName + (info.remoteVersionCode > 0 ? " (" + info.remoteVersionCode + ")" : "")) : "—"
        ));
        items.add(UItem.asButton(
                ITEM_UPDATE_STATUS,
                getString(R.string.PatataUpdatesStatus),
                getUpdateStatusText(um, state)
        ));

        if (state == PatataUpdateManager.State.UP_TO_DATE) {
            items.add(UItem.asShadow(getString(R.string.PatataUpdatesUpToDateDesc)));
        } else if (state == PatataUpdateManager.State.UPDATE_AVAILABLE && info != null) {
            String desc = getString(R.string.PatataUpdatesAvailableDesc);
            if (!TextUtils.isEmpty(info.assetName)) {
                desc += "\n" + info.assetName + (info.assetSize > 0 ? " (" + AndroidUtilities.formatFileSize(info.assetSize) + ")" : "");
            }
            items.add(UItem.asShadow(desc));
        } else {
            items.add(UItem.asShadow(getString(R.string.PatataUpdatesFooter)));
        }

        items.add(UItem.asButton(
                ITEM_UPDATE_CHECK,
                getString(R.string.PatataUpdatesCheck)
        ));

        if (state == PatataUpdateManager.State.UPDATE_AVAILABLE
                || state == PatataUpdateManager.State.CANCELLED
                || state == PatataUpdateManager.State.PAUSED) {
            items.add(UItem.asButton(
                    ITEM_UPDATE_ACTION,
                    getString(R.string.PatataUpdatesDownload)
            ));
        } else if (state == PatataUpdateManager.State.DOWNLOADING || state == PatataUpdateManager.State.VERIFYING) {
            items.add(UItem.asButton(
                    ITEM_UPDATE_CANCEL,
                    getString(R.string.PatataUpdatesCancelDownload)
            ));
        } else if (state == PatataUpdateManager.State.READY_TO_INSTALL
                || state == PatataUpdateManager.State.WAITING_FOR_PERMISSION
                || state == PatataUpdateManager.State.INSTALLING) {
            items.add(UItem.asButton(
                    ITEM_UPDATE_ACTION,
                    getString(R.string.PatataUpdatesInstall)
            ));
        }
    }

    private String getUpdateStatusText(PatataUpdateManager um, PatataUpdateManager.State state) {
        switch (state) {
            case CHECKING:
                return getString(R.string.PatataUpdatesChecking);
            case UP_TO_DATE:
                return getString(R.string.PatataUpdatesUpToDate);
            case UPDATE_AVAILABLE:
                return getString(R.string.PatataUpdatesAvailableDesc);
            case DOWNLOADING:
                return LocaleController.formatString("PatataUpdatesDownloading", R.string.PatataUpdatesDownloading, um.getDownloadProgress());
            case VERIFYING:
                return getString(R.string.PatataUpdateVerifying);
            case CANCELLED:
            case PAUSED:
                return getString(R.string.PatataUpdatesPaused);
            case WAITING_FOR_PERMISSION:
                return getString(R.string.PatataUpdatesPermissionNeeded);
            case READY_TO_INSTALL:
            case INSTALLING:
                return getString(R.string.PatataUpdatesReady);
            case ERROR:
                switch (um.getLastError()) {
                    case GITHUB_UNAVAILABLE:
                        return getString(R.string.PatataUpdatesErrorGithub);
                    case NO_COMPATIBLE_APK:
                        return getString(R.string.PatataUpdatesErrorNoApk);
                    case SIGNATURE_MISMATCH:
                        return getString(R.string.PatataUpdatesErrorSignature);
                    case DEBUG_BUILD_MISMATCH:
                        return getString(R.string.PatataUpdatesErrorDebugMismatch);
                    case INVALID_APK:
                    case PACKAGE_MISMATCH:
                    case SHA256_MISMATCH:
                    case VERSION_DOWNGRADE:
                    case MIN_SDK_INCOMPATIBLE:
                        return getString(R.string.PatataUpdatesErrorInvalidApk);
                    case DOWNLOAD_INTERRUPTED:
                        return getString(R.string.PatataUpdatesPaused);
                    case NETWORK_ERROR:
                    default:
                        return getString(R.string.PatataUpdatesErrorNetwork);
                }
            case IDLE:
            default:
                return "—";
        }
    }
}
