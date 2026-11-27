package org.telegram.messenger.patatagram;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import com.google.firebase.messaging.FirebaseMessaging;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.GcmPushListenerService;
import org.telegram.messenger.KeepAliveJob;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationRepeat;
import org.telegram.messenger.NotificationsService;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.messenger.patatagram.translation.PatataContinuousTranslateController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.Components.ForegroundDetector;

/**
 * Coordinador del modo opcional «Suspensión profunda» de PatataGram.
 *
 * Responsabilidades:
 * - Detectar con precisión cuándo el usuario abandona toda la aplicación (segundo plano real
 *   mediante ForegroundDetector y LaunchActivity) sin confundirlo con la navegación interna
 *   entre chats o fragmentos.
 * - Cuando «Suspensión profunda» está ACTIVADA y la aplicación pasa a segundo plano:
 *     1. Cancelar tareas de traducción continua pendientes o en vuelo.
 *     2. Detener servicios propios que mantienen actividad en segundo plano (NotificationsService,
 *        KeepAliveJob, NotificationRepeat).
 *     3. Suspender la recepción y presentación de notificaciones push (deshabilitando temporalmente
 *        GcmPushListenerService con DONT_KILL_APP y bloqueando el procesamiento local en
 *        PushListenerController) sin eliminar el token FCM ni la configuración de Firebase.
 *     4. Suspender las conexiones persistentes MTProto (ConnectionTypePush y ConnectionTypeGeneric)
 *        en todas las cuentas tras un margen de seguridad de 1500 ms (o inmediatamente al destruir
 *        la Activity en segundo plano), salvo que exista una llamada VoIP activa.
 *     5. Evitar reconexiones automáticas por cambios de red, encendido de pantalla o eventos push.
 * - Cuando el usuario vuelve a abrir PatataGram (regreso a primer plano):
 *     1. Desactivar el estado de suspensión.
 *     2. Reactivar el servicio receptor de FCM y su auto-inicialización.
 *     3. Restablecer las conexiones MTProto (ConnectionTypePush y ConnectionTypeGeneric) sin duplicar sockets.
 *     4. Sincronizar automáticamente los mensajes pendientes en todas las cuentas autenticadas (getDifference).
 */
public final class PatataBackgroundManager implements ForegroundDetector.Listener {

    private static final long BACKGROUND_RESTRICTION_DELAY_MS = 1500L;

    private static volatile PatataBackgroundManager instance;

    private volatile boolean initialized;
    private volatile boolean restrictedInBackground;

    private final Runnable applyBackgroundRestrictionRunnable = new Runnable() {
        @Override
        public void run() {
            applyBackgroundRestrictionsNow();
        }
    };

    private PatataBackgroundManager() {
    }

    public static PatataBackgroundManager getInstance() {
        if (instance == null) {
            synchronized (PatataBackgroundManager.class) {
                if (instance == null) {
                    instance = new PatataBackgroundManager();
                }
            }
        }
        return instance;
    }

    /**
     * Registra el listener en {@link ForegroundDetector} de forma idempotente.
     */
    public synchronized void init() {
        if (initialized) {
            return;
        }
        ForegroundDetector detector = ForegroundDetector.getInstance();
        if (detector != null) {
            detector.addListener(this);
            initialized = true;
        }
        if (PatataConfig.isDeepSleepEnabled()) {
            stopKeepAliveServices();
            if (isAppInBackground()) {
                restrictedInBackground = true;
                setPushDeliverySuspended(true);
                AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);
                AndroidUtilities.runOnUIThread(applyBackgroundRestrictionRunnable, BACKGROUND_RESTRICTION_DELAY_MS);
            } else {
                restrictedInBackground = false;
                setPushDeliverySuspended(false);
            }
        } else {
            restrictedInBackground = false;
            setPushDeliverySuspended(false);
        }
    }

    /**
     * Indica si la aplicación se encuentra actualmente en segundo plano con la «Suspensión profunda»
     * activa y sin ninguna llamada VoIP en curso.
     */
    public boolean isCurrentlyRestrictedInBackground() {
        if (!PatataConfig.isDeepSleepEnabled()) {
            return false;
        }
        if (isVoipCallActive()) {
            return false;
        }
        return restrictedInBackground && isAppInBackground();
    }

    /**
     * Indica si debe bloquearse inmediatamente cualquier recepción o procesamiento de notificaciones
     * push (FCM/HCM) por encontrarse la aplicación en segundo plano con «Suspensión profunda» activa.
     */
    public boolean shouldBlockBackgroundPush() {
        if (!PatataConfig.isDeepSleepEnabled()) {
            return false;
        }
        if (isVoipCallActive()) {
            return false;
        }
        return restrictedInBackground || isAppInBackground();
    }

    public boolean isRestrictedStateApplied() {
        return restrictedInBackground;
    }

    private boolean isAppInBackground() {
        if (!ApplicationLoader.isScreenOn && ApplicationLoader.mainInterfacePaused) {
            return true;
        }
        ForegroundDetector detector = ForegroundDetector.getInstance();
        if (detector != null && !detector.isBackground()) {
            return false;
        }
        return ApplicationLoader.mainInterfacePaused && ApplicationLoader.externalInterfacePaused;
    }

    /**
     * Verifica si existe una llamada de voz/video (VoIPService) activa o entrante.
     */
    public boolean isVoipCallActive() {
        try {
            return VoIPService.getSharedInstance() != null;
        } catch (Throwable ignore) {
            return false;
        }
    }

    /**
     * Actualiza la preferencia de «Suspensión profunda» desde PatataSettingsActivity.
     */
    public void setDeepSleepEnabled(boolean enabled) {
        PatataConfig.setDeepSleepEnabled(enabled);
        AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);

        if (!enabled) {
            restrictedInBackground = false;
            setPushDeliverySuspended(false);
            ApplicationLoader.startPushService();
            restoreConnectionsForAllAccounts(false);
        } else {
            stopKeepAliveServices();
            if (isAppInBackground() && !isVoipCallActive()) {
                AndroidUtilities.runOnUIThread(applyBackgroundRestrictionRunnable, BACKGROUND_RESTRICTION_DELAY_MS);
            }
        }
    }

    public void setAllowBackgroundActivity(boolean allow) {
        setDeepSleepEnabled(!allow);
    }

    @Override
    public void onBecameForeground() {
        onAppResumed();
    }

    @Override
    public void onBecameBackground() {
        onAppPaused();
    }

    /**
     * Notificado cuando el usuario vuelve a abrir PatataGram (regreso a primer plano).
     */
    public void onAppResumed() {
        AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);
        boolean wasRestricted = restrictedInBackground;
        restrictedInBackground = false;

        setPushDeliverySuspended(false);

        if (PatataConfig.isDeepSleepEnabled() || wasRestricted) {
            restoreConnectionsForAllAccounts(true);
        }
    }

    /**
     * Notificado cuando la actividad principal entra en pausa.
     * Solo programa la suspensión si realmente toda la aplicación pasó a segundo plano
     * (evitando falsos positivos al navegar entre chats o fragmentos internos).
     */
    public void onAppPaused() {
        if (!PatataConfig.isDeepSleepEnabled()) {
            return;
        }

        // Cancelar tareas de traducción continua pendientes o en vuelo
        try {
            AndroidUtilities.runOnUIThread(() -> {
                PatataContinuousTranslateController.getInstance().cancelAllPendingTasks();
            });
        } catch (Throwable ignore) {
        }

        // Detener servicios de persistencia innecesarios
        stopKeepAliveServices();

        // Programar la suspensión profunda tras el margen de 1500 ms (para permitir onStop() y descartar cambios de Activity internos)
        AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);
        AndroidUtilities.runOnUIThread(applyBackgroundRestrictionRunnable, BACKGROUND_RESTRICTION_DELAY_MS);
    }

    /**
     * Notificado cuando LaunchActivity se destruye completamente mientras la app está en segundo plano.
     */
    public void onActivityDestroyedInBackground() {
        if (!PatataConfig.isDeepSleepEnabled()) {
            return;
        }
        if (isAppInBackground() && !isVoipCallActive()) {
            AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);
            applyBackgroundRestrictionsNow();
        }
    }

    private void applyBackgroundRestrictionsNow() {
        if (!PatataConfig.isDeepSleepEnabled()) {
            restrictedInBackground = false;
            return;
        }
        if (!isAppInBackground()) {
            restrictedInBackground = false;
            return;
        }
        if (isVoipCallActive()) {
            AndroidUtilities.cancelRunOnUIThread(applyBackgroundRestrictionRunnable);
            AndroidUtilities.runOnUIThread(applyBackgroundRestrictionRunnable, 5000L);
            return;
        }

        restrictedInBackground = true;
        stopKeepAliveServices();
        setPushDeliverySuspended(true);

        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final int account = a;
            try {
                ConnectionsManager cm = ConnectionsManager.getInstance(account);
                // Suspende la conexión persistente ConnectionTypePush y detiene los pings cada 3 minutos
                cm.setPushConnectionEnabled(false);
                // Fuerza la pausa de red en tgnet nativo y cierra el socket genérico activo
                cm.forcePauseForBackgroundSaver();
            } catch (Throwable e) {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e(e);
                }
            }
        }

        if (BuildVars.LOGS_ENABLED) {
            FileLog.d("PatataBackgroundManager: deep sleep applied across accounts");
        }
    }

    private void restoreConnectionsForAllAccounts(boolean syncPendingMessages) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final int account = a;
            try {
                boolean isAccountActive = UserConfig.getInstance(account).isClientActivated();
                ConnectionsManager cm = ConnectionsManager.getInstance(account);

                // Restaurar el socket push según las preferencias reales de la cuenta
                boolean pushEnabled = (SharedConfig.pushStringStatus != null
                        && SharedConfig.pushStringStatus.equals("__FIREBASE_GENERATING_SINCE_" + SharedConfig.pushStringGetTimeStart + "__"))
                        || cm.isPushConnectionEnabled();
                cm.setPushConnectionEnabled(pushEnabled);

                if (isAccountActive) {
                    cm.restoreFromBackgroundSaver();
                    if (syncPendingMessages) {
                        Utilities.stageQueue.postRunnable(() -> {
                            try {
                                MessagesController mc = MessagesController.getInstance(account);
                                mc.updateTimerProc();
                                mc.getDifference();
                            } catch (Throwable e) {
                                if (BuildVars.LOGS_ENABLED) {
                                    FileLog.e(e);
                                }
                            }
                        });
                    }
                }
            } catch (Throwable e) {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e(e);
                }
            }
        }

        if (BuildVars.LOGS_ENABLED) {
            FileLog.d("PatataBackgroundManager: foreground state restored from deep sleep (sync=" + syncPendingMessages + ")");
        }
    }

    /**
     * Suspende o reactiva de forma segura la recepción de eventos FCM para PatataGram
     * sin eliminar el token de Firebase ni desconfigurar la cuenta en el servidor.
     */
    private void setPushDeliverySuspended(boolean suspended) {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        int targetState = suspended
                ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                : PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName gcmComponent = new ComponentName(context, GcmPushListenerService.class);
            if (pm.getComponentEnabledSetting(gcmComponent) != targetState) {
                pm.setComponentEnabledSetting(
                        gcmComponent,
                        targetState,
                        PackageManager.DONT_KILL_APP
                );
            }
        } catch (Throwable e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e(e);
            }
        }
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName iidReceiver = new ComponentName(context.getPackageName(), "com.google.firebase.iid.FirebaseInstanceIdReceiver");
            if (pm.getComponentEnabledSetting(iidReceiver) != targetState) {
                pm.setComponentEnabledSetting(
                        iidReceiver,
                        targetState,
                        PackageManager.DONT_KILL_APP
                );
            }
        } catch (Throwable ignore) {
        }
        try {
            FirebaseMessaging.getInstance().setAutoInitEnabled(!suspended);
        } catch (Throwable ignore) {
        }
    }

    public void stopKeepAliveServices() {
        Context context = ApplicationLoader.applicationContext;
        if (context != null) {
            try {
                context.stopService(new Intent(context, NotificationsService.class));
            } catch (Throwable ignore) {
            }
            try {
                context.stopService(new Intent(context, NotificationRepeat.class));
            } catch (Throwable ignore) {
            }
        }
        try {
            KeepAliveJob.finishJob();
        } catch (Throwable ignore) {
        }
    }
}
