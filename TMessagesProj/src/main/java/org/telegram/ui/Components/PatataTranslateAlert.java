package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.messenger.patatagram.translation.TranslationError;
import org.telegram.messenger.patatagram.translation.TranslationProvider;
import org.telegram.messenger.patatagram.translation.TranslationRequest;
import org.telegram.messenger.patatagram.translation.TranslationResult;
import org.telegram.messenger.patatagram.translation.PatataTranslationManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Panel inferior (BottomSheet) de traducción integrada de PatataGram.
 *
 * Muestra de forma simultánea:
 * - Selector rápido de proveedor de traducción y de idioma de destino para la consulta actual.
 * - Aviso de privacidad cuando se utiliza un proveedor externo.
 * - Tarjeta con el texto original y el idioma detectado.
 * - Tarjeta con el resultado traducido, indicador de carga o mensaje de error detallado.
 * - Botones de acción: Copiar traducción, Reintentar y Cerrar.
 *
 * Respeta automáticamente los temas Twilight (oscuro) y Cotton Candy (claro) mediante claves de Theme.
 */
public class PatataTranslateAlert extends BottomSheet {

    private final WeakReference<BaseFragment> fragmentRef;
    private final int currentAccount;
    private final TLRPC.InputPeer peer;
    private final int messageId;
    private final CharSequence originalText;
    private final ArrayList<TLRPC.MessageEntity> entities;
    private final boolean noforwards;
    private final Runnable onDismissCallback;
    private final AtomicBoolean dismissDispatched = new AtomicBoolean(false);

    private String activeProviderId;
    private String activeTargetLanguage;
    private String initialSourceLanguage;
    private String detectedSourceLanguage;
    private String currentTranslatedText;

    private TranslationProvider.CancellableTask activeTask;
    private int requestGeneration = 0;
    private AlertDialog subDialog;

    private TextView providerChipView;
    private TextView targetLangChipView;
    private TextView privacyNoticeView;
    private TextView originalHeaderView;
    private TextView originalTextView;
    private TextView translatedHeaderView;
    private TextView cacheBadgeView;
    private FrameLayout translationBodyContainer;
    private LinearLayout loadingLayout;
    private TextView translatedTextView;
    private LinearLayout errorLayout;
    private TextView errorTextView;
    private TextView retryInlineButton;
    private TextView copyButton;
    private TextView closeButton;

    public static PatataTranslateAlert showAlert(
            Context context,
            BaseFragment fragment,
            int currentAccount,
            TLRPC.InputPeer peer,
            int messageId,
            String fromLanguage,
            CharSequence text,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean noforwards,
            Runnable onDismiss
    ) {
        PatataTranslateAlert alert = new PatataTranslateAlert(
                context,
                fragment,
                currentAccount,
                peer,
                messageId,
                fromLanguage,
                text,
                entities,
                noforwards,
                onDismiss,
                fragment != null ? fragment.getResourceProvider() : null
        );
        if (fragment != null && fragment.getParentActivity() != null) {
            fragment.showDialog(alert, false, d -> alert.dispatchOnDismiss());
        } else {
            alert.setOnDismissListener(d -> alert.dispatchOnDismiss());
            alert.show();
        }
        return alert;
    }

    public PatataTranslateAlert(
            Context context,
            BaseFragment fragment,
            int currentAccount,
            TLRPC.InputPeer peer,
            int messageId,
            String fromLanguage,
            CharSequence text,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean noforwards,
            Runnable onDismissCallback,
            Theme.ResourcesProvider resourcesProvider
    ) {
        super(context, false, resourcesProvider);
        this.fragmentRef = new WeakReference<>(fragment);
        this.currentAccount = currentAccount;
        this.peer = peer;
        this.messageId = messageId;
        this.originalText = text != null ? text : "";
        this.entities = entities;
        this.noforwards = noforwards && !PatataConfig.isAllowCopyAndForwardEnabled();
        this.onDismissCallback = onDismissCallback;

        this.activeProviderId = PatataConfig.getTranslationProvider();
        this.activeTargetLanguage = PatataConfig.getEffectiveTargetLanguage();
        this.initialSourceLanguage = !TextUtils.isEmpty(fromLanguage) ? fromLanguage : "auto";
        this.detectedSourceLanguage = this.initialSourceLanguage;

        if (this.noforwards && !PatataConfig.isAllowScreenshotsEnabled() && getWindow() != null) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }

        fixNavigationBar(getThemedColor(Theme.key_dialogBackground));
        initUi(context);
        startTranslation(false);
    }

    private void initUi(Context context) {
        final int bgColor = getThemedColor(Theme.key_dialogBackground);
        final int cardBgColor = ColorUtils.blendARGB(
                bgColor,
                getThemedColor(Theme.key_windowBackgroundGray),
                0.65f
        );
        final int textPrimaryColor = getThemedColor(Theme.key_dialogTextBlack);
        final int textSecondaryColor = getThemedColor(Theme.key_dialogTextGray2);
        final int accentColor = getThemedColor(Theme.key_featuredStickers_addButton);
        final int accentTextColor = getThemedColor(Theme.key_featuredStickers_buttonText);
        final int errorColor = getThemedColor(Theme.key_text_RedRegular);
        final int chipBgColor = ColorUtils.setAlphaComponent(accentColor, 32);
        final int dividerColor = getThemedColor(Theme.key_divider);
        final boolean isDark = resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark();
        final int specularBorderColor = isDark ? 0x18FFFFFF : 0x14000000;

        LinearLayout rootLayout = new LinearLayout(context);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setPadding(dp(18), dp(12), dp(18), dp(16));

        // Indicador superior de arrastre (handle)
        View dragHandle = new View(context);
        dragHandle.setBackground(Theme.createRoundRectDrawable(dp(2), ColorUtils.setAlphaComponent(textSecondaryColor, 90)));
        rootLayout.addView(dragHandle, LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 12));

        // Fila de título e icono
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView iconView = new ImageView(context);
        Drawable translateDrawable = context.getResources().getDrawable(R.drawable.msg_translate).mutate();
        translateDrawable.setColorFilter(new PorterDuffColorFilter(accentColor, PorterDuff.Mode.SRC_IN));
        iconView.setImageDrawable(translateDrawable);
        titleRow.addView(iconView, LayoutHelper.createLinear(24, 24, 0, 0, 10, 0));

        TextView titleView = new TextView(context);
        titleView.setText(getString(R.string.PatataTranslateDialogTitle));
        titleView.setTextColor(textPrimaryColor);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleRow.addView(titleView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        // Botón rápido de recarga / reintento sin caché
        ImageView refreshButton = new ImageView(context);
        Drawable retryIcon = context.getResources().getDrawable(R.drawable.msg_retry).mutate();
        retryIcon.setColorFilter(new PorterDuffColorFilter(accentColor, PorterDuff.Mode.SRC_IN));
        refreshButton.setImageDrawable(retryIcon);
        refreshButton.setScaleType(ImageView.ScaleType.CENTER);
        refreshButton.setBackground(Theme.createSelectorDrawable(ColorUtils.setAlphaComponent(accentColor, 40), 1));
        refreshButton.setContentDescription(getString(R.string.PatataTranslateRetry));
        refreshButton.setOnClickListener(v -> startTranslation(true));
        titleRow.addView(refreshButton, LayoutHelper.createLinear(36, 36));

        rootLayout.addView(titleRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // Fila de selectores interactivos: Proveedor activo + Idioma de destino
        LinearLayout chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_VERTICAL);

        providerChipView = new TextView(context);
        providerChipView.setTextColor(accentColor);
        providerChipView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        providerChipView.setTypeface(AndroidUtilities.bold());
        providerChipView.setSingleLine(true);
        providerChipView.setEllipsize(TextUtils.TruncateAt.END);
        providerChipView.setGravity(Gravity.CENTER);
        providerChipView.setPadding(dp(12), dp(7), dp(12), dp(7));
        providerChipView.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(16),
                chipBgColor,
                ColorUtils.setAlphaComponent(accentColor, 64)
        ));
        providerChipView.setOnClickListener(v -> showProviderSelectorDialog());
        chipsRow.addView(providerChipView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        targetLangChipView = new TextView(context);
        targetLangChipView.setTextColor(accentColor);
        targetLangChipView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        targetLangChipView.setTypeface(AndroidUtilities.bold());
        targetLangChipView.setSingleLine(true);
        targetLangChipView.setEllipsize(TextUtils.TruncateAt.END);
        targetLangChipView.setGravity(Gravity.CENTER);
        targetLangChipView.setPadding(dp(12), dp(7), dp(12), dp(7));
        targetLangChipView.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(16),
                chipBgColor,
                ColorUtils.setAlphaComponent(accentColor, 64)
        ));
        targetLangChipView.setOnClickListener(v -> showTargetLanguageSelectorDialog());
        chipsRow.addView(targetLangChipView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        rootLayout.addView(chipsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        // Aviso de privacidad cuando el proveedor es externo
        privacyNoticeView = new TextView(context);
        privacyNoticeView.setTextColor(textSecondaryColor);
        privacyNoticeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        privacyNoticeView.setText(getString(R.string.PatataTranslatePrivacyNoticeShort));
        rootLayout.addView(privacyNoticeView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 2, 0, 2, 10));

        // Contenedor desplazable para texto original y traducción
        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(false);
        scrollView.setVerticalScrollBarEnabled(true);

        LinearLayout scrollContent = new LinearLayout(context);
        scrollContent.setOrientation(LinearLayout.VERTICAL);

        // Tarjeta 1: Texto original
        LinearLayout originalCard = new LinearLayout(context);
        originalCard.setOrientation(LinearLayout.VERTICAL);
        originalCard.setPadding(dp(14), dp(11), dp(14), dp(12));
        originalCard.setBackground(createGlassCardDrawable(12, cardBgColor, specularBorderColor));

        originalHeaderView = new TextView(context);
        originalHeaderView.setTextColor(textSecondaryColor);
        originalHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        originalHeaderView.setTypeface(AndroidUtilities.bold());
        originalHeaderView.setText(getString(R.string.PatataTranslateOriginalLabel));
        originalCard.addView(originalHeaderView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        originalTextView = new TextView(context);
        originalTextView.setTextColor(textPrimaryColor);
        originalTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        originalTextView.setLineSpacing(dp(2), 1.0f);
        originalTextView.setText(originalText);
        originalTextView.setTextIsSelectable(!noforwards);
        originalCard.addView(originalTextView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        originalCard.setVisibility(PatataConfig.isTranslateShowOriginalText() ? View.VISIBLE : View.GONE);

        scrollContent.addView(originalCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        // Tarjeta 2: Traducción / Estado de carga / Error
        LinearLayout translatedCard = new LinearLayout(context);
        translatedCard.setOrientation(LinearLayout.VERTICAL);
        translatedCard.setPadding(dp(14), dp(11), dp(14), dp(14));
        translatedCard.setBackground(createGlassCardDrawable(12, cardBgColor, specularBorderColor));

        LinearLayout translatedHeaderRow = new LinearLayout(context);
        translatedHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        translatedHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

        translatedHeaderView = new TextView(context);
        translatedHeaderView.setTextColor(accentColor);
        translatedHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        translatedHeaderView.setTypeface(AndroidUtilities.bold());
        translatedHeaderView.setText(PatataTranslationManager.formatTranslatedIndicatorHeader(detectedSourceLanguage));
        translatedHeaderRow.addView(translatedHeaderView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        cacheBadgeView = new TextView(context);
        cacheBadgeView.setTextColor(textSecondaryColor);
        cacheBadgeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        cacheBadgeView.setText(getString(R.string.PatataTranslateCachedBadge));
        cacheBadgeView.setVisibility(View.GONE);
        translatedHeaderRow.addView(cacheBadgeView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        translatedCard.addView(translatedHeaderRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        View cardDivider = new View(context);
        cardDivider.setBackgroundColor(ColorUtils.setAlphaComponent(dividerColor, 110));
        translatedCard.addView(cardDivider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0, 0, 0, 10));

        translationBodyContainer = new FrameLayout(context);

        // Vista de carga
        loadingLayout = new LinearLayout(context);
        loadingLayout.setOrientation(LinearLayout.HORIZONTAL);
        loadingLayout.setGravity(Gravity.CENTER_VERTICAL);
        loadingLayout.setPadding(0, dp(8), 0, dp(8));

        RadialProgressView progressView = new RadialProgressView(context, resourcesProvider);
        progressView.setSize(dp(22));
        progressView.setProgressColor(accentColor);
        loadingLayout.addView(progressView, LayoutHelper.createLinear(28, 28, 0, 0, 12, 0));

        TextView loadingText = new TextView(context);
        loadingText.setTextColor(textSecondaryColor);
        loadingText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        loadingText.setText(getString(R.string.PatataTranslateLoading));
        loadingLayout.addView(loadingText, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        translationBodyContainer.addView(loadingLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Vista de texto traducido
        translatedTextView = new TextView(context);
        translatedTextView.setTextColor(textPrimaryColor);
        translatedTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        translatedTextView.setLineSpacing(dp(2), 1.0f);
        translatedTextView.setTextIsSelectable(!noforwards);
        translatedTextView.setVisibility(View.GONE);
        translationBodyContainer.addView(translatedTextView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Vista de error + botón Reintentar integrado
        errorLayout = new LinearLayout(context);
        errorLayout.setOrientation(LinearLayout.VERTICAL);
        errorLayout.setVisibility(View.GONE);

        errorTextView = new TextView(context);
        errorTextView.setTextColor(errorColor);
        errorTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        errorTextView.setLineSpacing(dp(2), 1.0f);
        errorLayout.addView(errorTextView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        retryInlineButton = new TextView(context);
        retryInlineButton.setText(getString(R.string.PatataTranslateRetry));
        retryInlineButton.setTextColor(accentColor);
        retryInlineButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        retryInlineButton.setTypeface(AndroidUtilities.bold());
        retryInlineButton.setGravity(Gravity.CENTER);
        retryInlineButton.setPadding(dp(14), dp(7), dp(14), dp(7));
        retryInlineButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(8),
                chipBgColor,
                ColorUtils.setAlphaComponent(accentColor, 64)
        ));
        retryInlineButton.setOnClickListener(v -> startTranslation(true));
        errorLayout.addView(retryInlineButton, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        translationBodyContainer.addView(errorLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        translatedCard.addView(translationBodyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        scrollContent.addView(translatedCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        scrollView.addView(scrollContent, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        rootLayout.addView(scrollView, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 0, 1f));

        // Barra inferior de acciones: Copiar traducción + Cerrar
        LinearLayout actionsRow = new LinearLayout(context);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.CENTER_VERTICAL);
        actionsRow.setPadding(0, dp(12), 0, 0);

        copyButton = new TextView(context);
        copyButton.setText(getString(R.string.PatataTranslateCopyButton));
        copyButton.setTextColor(accentTextColor);
        copyButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        copyButton.setTypeface(AndroidUtilities.bold());
        copyButton.setGravity(Gravity.CENTER);
        copyButton.setPadding(dp(16), dp(11), dp(16), dp(11));
        copyButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(10),
                accentColor,
                ColorUtils.blendARGB(accentColor, 0xFF000000, 0.18f)
        ));
        copyButton.setVisibility(View.GONE);
        copyButton.setOnClickListener(v -> {
            if (!noforwards && !TextUtils.isEmpty(currentTranslatedText)) {
                if (AndroidUtilities.addToClipboard(currentTranslatedText)) {
                    BaseFragment fragment = fragmentRef.get();
                    if (fragment != null && fragment.getParentActivity() != null) {
                        BulletinFactory.of(fragment).createCopyBulletin(getString(R.string.PatataTranslateCopiedToast)).show();
                    }
                    dismiss();
                }
            }
        });
        actionsRow.addView(copyButton, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        closeButton = new TextView(context);
        closeButton.setText(getString(R.string.Close));
        closeButton.setTextColor(accentColor);
        closeButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        closeButton.setTypeface(AndroidUtilities.bold());
        closeButton.setGravity(Gravity.CENTER);
        closeButton.setPadding(dp(16), dp(11), dp(16), dp(11));
        closeButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                dp(10),
                chipBgColor,
                ColorUtils.setAlphaComponent(accentColor, 64)
        ));
        closeButton.setOnClickListener(v -> dismiss());
        actionsRow.addView(closeButton, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        rootLayout.addView(actionsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateHeaderChips(null);
        setCustomView(rootLayout);
    }

    private void updateHeaderChips(String detectedSourceLang) {
        if (!PatataTranslationManager.isUnknownLanguageCode(detectedSourceLang)) {
            this.detectedSourceLanguage = detectedSourceLang;
        }
        PatataTranslationManager manager = PatataTranslationManager.getInstance();
        String targetFlag = PatataTranslationManager.getTargetLanguageFlagEmoji(activeTargetLanguage);
        providerChipView.setText(manager.getProviderDisplayName(activeProviderId) + " ▾");
        targetLangChipView.setText("→ " + targetFlag + " " + manager.getLanguageDisplayName(activeTargetLanguage) + " ▾");

        TranslationProvider provider = manager.getProvider(activeProviderId);
        privacyNoticeView.setVisibility(provider != null && provider.isExternalService() ? View.VISIBLE : View.GONE);

        String effectiveSourceLang = !PatataTranslationManager.isUnknownLanguageCode(detectedSourceLang)
                ? detectedSourceLang
                : this.detectedSourceLanguage;

        if (!PatataTranslationManager.isUnknownLanguageCode(effectiveSourceLang)) {
            originalHeaderView.setText(
                    getString(R.string.PatataTranslateOriginalLabel)
                            + " • "
                            + manager.getLanguageDisplayName(effectiveSourceLang)
            );
        } else {
            originalHeaderView.setText(getString(R.string.PatataTranslateOriginalLabel));
        }

        translatedHeaderView.setText(
                PatataTranslationManager.formatTranslatedIndicatorHeader(effectiveSourceLang)
        );
    }

    private void startTranslation(boolean bypassCache) {
        if (isDismissed()) {
            return;
        }
        cancelActiveTask();
        final int currentGen = ++requestGeneration;
        currentTranslatedText = null;

        updateHeaderChips(initialSourceLanguage);
        loadingLayout.setVisibility(View.VISIBLE);
        translatedTextView.setVisibility(View.GONE);
        errorLayout.setVisibility(View.GONE);
        cacheBadgeView.setVisibility(View.GONE);
        copyButton.setVisibility(View.GONE);

        TranslationRequest request = new TranslationRequest(
                originalText,
                initialSourceLanguage,
                activeTargetLanguage,
                activeProviderId,
                currentAccount,
                peer,
                messageId,
                entities,
                bypassCache
        );

        activeTask = PatataTranslationManager.getInstance().translate(request, new TranslationProvider.Callback() {
            @Override
            public void onSuccess(TranslationResult result) {
                if (isDismissed() || currentGen != requestGeneration) {
                    return;
                }
                activeTask = null;
                currentTranslatedText = result.translatedText;
                updateHeaderChips(result.detectedSourceLanguage);

                loadingLayout.setVisibility(View.GONE);
                errorLayout.setVisibility(View.GONE);
                translatedTextView.setText(result.translatedText);
                translatedTextView.setVisibility(View.VISIBLE);
                cacheBadgeView.setVisibility(result.fromCache ? View.VISIBLE : View.GONE);
                copyButton.setVisibility(!noforwards && !TextUtils.isEmpty(result.translatedText) ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(TranslationError error) {
                if (isDismissed() || currentGen != requestGeneration) {
                    return;
                }
                activeTask = null;
                currentTranslatedText = null;

                loadingLayout.setVisibility(View.GONE);
                translatedTextView.setVisibility(View.GONE);
                cacheBadgeView.setVisibility(View.GONE);
                copyButton.setVisibility(View.GONE);

                errorTextView.setText(PatataTranslationManager.getInstance().getErrorMessage(error));
                errorLayout.setVisibility(View.VISIBLE);
            }
        });
    }

    private void dismissSubDialog() {
        if (subDialog != null) {
            try {
                if (subDialog.isShowing()) {
                    subDialog.dismiss();
                }
            } catch (Throwable ignore) {
            }
            subDialog = null;
        }
    }

    private void showProviderSelectorDialog() {
        if (isDismissed()) {
            return;
        }
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        dismissSubDialog();
        final String[] providerIds = new String[]{
                PatataConfig.PROVIDER_GOOGLE_WEB,
                PatataConfig.PROVIDER_TELEGRAM_NATIVE
        };
        final CharSequence[] labels = new CharSequence[]{
                getString(R.string.PatataTranslateProviderGoogle),
                getString(R.string.PatataTranslateProviderTelegram)
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, resourcesProvider);
        builder.setTitle(getString(R.string.PatataTranslateSelectProviderTitle));
        builder.setItems(labels, (dialog, which) -> {
            if (!isDismissed() && which >= 0 && which < providerIds.length) {
                activeProviderId = providerIds[which];
                startTranslation(false);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        subDialog = builder.show();
    }

    private void showTargetLanguageSelectorDialog() {
        if (isDismissed()) {
            return;
        }
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        dismissSubDialog();
        List<PatataTranslationManager.LanguageOption> langs = PatataTranslationManager.getInstance().getSupportedLanguages();
        CharSequence[] items = new CharSequence[langs.size()];
        for (int i = 0; i < langs.size(); i++) {
            PatataTranslationManager.LanguageOption option = langs.get(i);
            items[i] = option.nativeName + " (" + option.code.toUpperCase(java.util.Locale.ROOT) + ")";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, resourcesProvider);
        builder.setTitle(getString(R.string.PatataTranslateSelectLanguageTitle));
        builder.setItems(items, (dialog, which) -> {
            if (!isDismissed() && which >= 0 && which < langs.size()) {
                activeTargetLanguage = langs.get(which).code;
                startTranslation(false);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        subDialog = builder.show();
    }

    private void cancelActiveTask() {
        requestGeneration++;
        if (activeTask != null) {
            try {
                activeTask.cancel();
            } catch (Throwable ignore) {
            }
            activeTask = null;
        }
    }

    void dispatchOnDismiss() {
        if (dismissDispatched.compareAndSet(false, true)) {
            if (onDismissCallback != null) {
                try {
                    onDismissCallback.run();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    @Override
    public void dismiss() {
        cancelActiveTask();
        dismissSubDialog();
        dispatchOnDismiss();
        super.dismiss();
    }

    private static Drawable createGlassCardDrawable(int radiusDp, int fillColor, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setColor(fillColor);
        drawable.setStroke(Math.max(1, dp(1)), strokeColor);
        return drawable;
    }

    @Override
    public void dismissInternal() {
        cancelActiveTask();
        dismissSubDialog();
        dispatchOnDismiss();
        super.dismissInternal();
    }
}
