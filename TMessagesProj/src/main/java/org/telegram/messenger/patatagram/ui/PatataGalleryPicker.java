package org.telegram.messenger.patatagram.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Selector inteligente de imágenes para PatataGram.
 * Prioriza la galería nativa del fabricante, luego otras galerías compatibles instaladas
 * (p. ej. Google Photos) y finalmente recurre al selector de archivos del sistema (Files / ACTION_OPEN_DOCUMENT).
 */
public final class PatataGalleryPicker {

    private static final String[] SAMSUNG_PACKAGES = {"com.sec.android.gallery3d"};
    private static final String[] XIAOMI_PACKAGES = {"com.miui.gallery"};
    private static final String[] OPPO_PACKAGES = {"com.coloros.gallery3d", "com.oppo.gallery3d"};
    private static final String[] ONEPLUS_PACKAGES = {"com.oneplus.gallery"};
    private static final String[] HUAWEI_PACKAGES = {"com.huawei.photos"};
    private static final String[] VIVO_PACKAGES = {"com.vivo.gallery"};
    private static final String[] MOTOROLA_PACKAGES = {
            "com.motorola.gallery",
            "com.motorola.MotGallery2",
            "com.motorola.blurgallery"
    };
    private static final String[] SONY_PACKAGES = {
            "com.sonyericsson.album",
            "com.sonyericsson.gallery"
    };
    private static final String[] HTC_PACKAGES = {"com.htc.album"};
    private static final String[] GOOGLE_PACKAGES = {"com.google.android.apps.photos"};

    private static final String[] ALL_CANDIDATE_PACKAGES = {
            "com.sec.android.gallery3d",
            "com.miui.gallery",
            "com.coloros.gallery3d",
            "com.oppo.gallery3d",
            "com.oneplus.gallery",
            "com.huawei.photos",
            "com.vivo.gallery",
            "com.motorola.gallery",
            "com.motorola.MotGallery2",
            "com.motorola.blurgallery",
            "com.sonyericsson.album",
            "com.sonyericsson.gallery",
            "com.htc.album",
            "com.google.android.apps.photos"
    };

    private PatataGalleryPicker() {
    }

    /**
     * Lanza el selector de imágenes desde un BaseFragment usando la mejor galería disponible
     * o el selector de archivos del sistema como alternativa.
     */
    public static boolean launchImagePicker(@NonNull BaseFragment fragment, int requestCode) {
        final Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return false;
        }
        final List<Intent> candidates = buildPrioritizedIntents(activity);
        for (Intent intent : candidates) {
            try {
                fragment.startActivityForResult(intent, requestCode);
                return true;
            } catch (ActivityNotFoundException | SecurityException e) {
                FileLog.e(e);
            }
        }
        try {
            fragment.startActivityForResult(createSystemFilesFallbackIntent(), requestCode);
            return true;
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }

    @NonNull
    public static List<String> getPrioritizedCandidatePackages() {
        final Set<String> ordered = new LinkedHashSet<>();
        final String manufacturer = Build.MANUFACTURER != null ? Build.MANUFACTURER.toLowerCase(Locale.US) : "";
        final String brand = Build.BRAND != null ? Build.BRAND.toLowerCase(Locale.US) : "";
        final String oem = manufacturer + " " + brand;

        if (oem.contains("samsung")) {
            ordered.addAll(Arrays.asList(SAMSUNG_PACKAGES));
        } else if (oem.contains("xiaomi") || oem.contains("redmi") || oem.contains("poco")) {
            ordered.addAll(Arrays.asList(XIAOMI_PACKAGES));
        } else if (oem.contains("oppo") || oem.contains("realme")) {
            ordered.addAll(Arrays.asList(OPPO_PACKAGES));
        } else if (oem.contains("oneplus")) {
            ordered.addAll(Arrays.asList(ONEPLUS_PACKAGES));
        } else if (oem.contains("huawei") || oem.contains("honor")) {
            ordered.addAll(Arrays.asList(HUAWEI_PACKAGES));
        } else if (oem.contains("vivo") || oem.contains("iqoo")) {
            ordered.addAll(Arrays.asList(VIVO_PACKAGES));
        } else if (oem.contains("motorola") || oem.contains("moto")) {
            ordered.addAll(Arrays.asList(MOTOROLA_PACKAGES));
        } else if (oem.contains("sony")) {
            ordered.addAll(Arrays.asList(SONY_PACKAGES));
        } else if (oem.contains("htc")) {
            ordered.addAll(Arrays.asList(HTC_PACKAGES));
        } else if (oem.contains("google")) {
            ordered.addAll(Arrays.asList(GOOGLE_PACKAGES));
        }

        ordered.addAll(Arrays.asList(ALL_CANDIDATE_PACKAGES));
        return new ArrayList<>(ordered);
    }

    @NonNull
    private static List<Intent> buildPrioritizedIntents(@NonNull Context context) {
        final PackageManager pm = context.getPackageManager();
        final List<Intent> result = new ArrayList<>();
        for (String pkg : getPrioritizedCandidatePackages()) {
            if (!isPackageInstalled(pm, pkg)) {
                continue;
            }
            Intent pickWithUri = resolveGalleryIntent(pm, pkg, createPickUriIntent(pkg));
            if (pickWithUri != null) {
                result.add(pickWithUri);
                continue;
            }
            Intent pickTypeOnly = resolveGalleryIntent(pm, pkg, createPickTypeIntent(pkg));
            if (pickTypeOnly != null) {
                result.add(pickTypeOnly);
                continue;
            }
            Intent getContent = resolveGalleryIntent(pm, pkg, createGetContentIntent(pkg));
            if (getContent != null) {
                result.add(getContent);
            }
        }
        return result;
    }

    private static boolean isPackageInstalled(@NonNull PackageManager pm, @NonNull String packageName) {
        try {
            pm.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Nullable
    private static Intent resolveGalleryIntent(
            @NonNull PackageManager pm,
            @NonNull String packageName,
            @NonNull Intent intent
    ) {
        final ResolveInfo info = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        if (info == null || info.activityInfo == null || !info.activityInfo.exported) {
            return null;
        }
        if (!packageName.equals(info.activityInfo.packageName)) {
            return null;
        }
        intent.setClassName(info.activityInfo.packageName, info.activityInfo.name);
        return intent;
    }

    @NonNull
    private static Intent createPickUriIntent(@NonNull String packageName) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.setPackage(packageName);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    @NonNull
    private static Intent createPickTypeIntent(@NonNull String packageName) {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        intent.setPackage(packageName);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    @NonNull
    private static Intent createGetContentIntent(@NonNull String packageName) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.setPackage(packageName);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    @NonNull
    public static Intent createSystemFilesFallbackIntent() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }
}
