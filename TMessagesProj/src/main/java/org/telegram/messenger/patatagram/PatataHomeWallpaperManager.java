package org.telegram.messenger.patatagram;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestor centralizado del fondo global personalizado de PatataGram.
 * Gestiona caché, decodificación asíncrona, desenfoque offline en memoria, encuadre
 * (Rellenar / Ajustar / Manual + pan/zoom), oscurecimiento y movimiento sutil.
 * Respeta siempre los fondos individuales configurados por conversación.
 */
public final class PatataHomeWallpaperManager {

    private static final String FILE_NAME = "patata_home_wallpaper.jpg";
    private static final int MAX_DIMENSION_PX = 2048;

    public interface Listener {
        void onHomeWallpaperUpdated();
    }

    public interface PreviewCallback {
        void onPreviewLoaded(@Nullable Bitmap bitmap);
    }

    private static final PatataHomeWallpaperManager INSTANCE = new PatataHomeWallpaperManager();

    public static PatataHomeWallpaperManager getInstance() {
        return INSTANCE;
    }

    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix drawMatrix = new Matrix();

    @Nullable
    private volatile Bitmap cachedBitmap;
    @Nullable
    private volatile Bitmap blurredBitmap;
    private volatile int cachedBlurLevel = -1;
    private volatile boolean isLoading;
    private volatile int wallpaperGeneration = 0;

    private PatataHomeWallpaperManager() {
    }

    public void addListener(@NonNull Listener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    public boolean isWallpaperActive() {
        if (!PatataConfig.isHomeWallpaperEnabled()) {
            return false;
        }
        File f = getWallpaperFile();
        return f != null && f.exists() && f.length() > 0;
    }

    @Nullable
    public File getWallpaperFile() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return null;
        }
        return new File(ctx.getFilesDir(), FILE_NAME);
    }

    @Nullable
    public Bitmap getCachedBitmap() {
        return cachedBitmap;
    }

    public void ensureLoadedAsync() {
        if (!PatataConfig.isHomeWallpaperEnabled()) {
            return;
        }
        if (cachedBitmap != null) {
            ensureBlurGeneratedAsync();
            return;
        }
        if (isLoading) {
            return;
        }
        final File file = getWallpaperFile();
        if (file == null || !file.exists() || file.length() == 0) {
            PatataConfig.setHomeWallpaperEnabled(false);
            return;
        }
        isLoading = true;
        final int gen = wallpaperGeneration;
        Utilities.globalQueue.postRunnable(() -> {
            Bitmap decoded = null;
            try {
                decoded = decodeSampledFile(file, MAX_DIMENSION_PX);
            } catch (Throwable t) {
                FileLog.e(t);
            }
            final Bitmap finalBitmap = decoded;
            AndroidUtilities.runOnUIThread(() -> {
                isLoading = false;
                if (gen != wallpaperGeneration || !PatataConfig.isHomeWallpaperEnabled()) {
                    if (finalBitmap != null && !finalBitmap.isRecycled()) {
                        finalBitmap.recycle();
                    }
                    return;
                }
                if (finalBitmap != null) {
                    cachedBitmap = finalBitmap;
                    ensureBlurGeneratedAsync();
                } else {
                    PatataConfig.setHomeWallpaperEnabled(false);
                }
                notifyListeners();
            });
        });
    }

    private void ensureBlurGeneratedAsync() {
        final Bitmap src = cachedBitmap;
        final int targetBlur = PatataConfig.getHomeWallpaperBlur();
        if (src == null || src.isRecycled()) {
            return;
        }
        if (targetBlur <= 0) {
            if (blurredBitmap != null && !blurredBitmap.isRecycled()) {
                blurredBitmap.recycle();
            }
            blurredBitmap = null;
            cachedBlurLevel = 0;
            return;
        }
        if (blurredBitmap != null && !blurredBitmap.isRecycled() && cachedBlurLevel == targetBlur) {
            return;
        }
        final int gen = wallpaperGeneration;
        Utilities.globalQueue.postRunnable(() -> {
            Bitmap blurred = createBlurredCopy(src, targetBlur);
            AndroidUtilities.runOnUIThread(() -> {
                if (gen != wallpaperGeneration || !PatataConfig.isHomeWallpaperEnabled()) {
                    if (blurred != null && !blurred.isRecycled()) {
                        blurred.recycle();
                    }
                    return;
                }
                if (blurred != null) {
                    Bitmap old = blurredBitmap;
                    blurredBitmap = blurred;
                    cachedBlurLevel = targetBlur;
                    if (old != null && !old.isRecycled() && old != cachedBitmap) {
                        old.recycle();
                    }
                    notifyListeners();
                }
            });
        });
    }

    public void loadPreviewFromUri(@NonNull Context context, @NonNull Uri uri, @NonNull PreviewCallback callback) {
        Utilities.globalQueue.postRunnable(() -> {
            Bitmap decoded = null;
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                    if (is != null) {
                        BitmapFactory.decodeStream(is, null, bounds);
                    }
                }
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX);
                    try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                        if (is != null) {
                            decoded = BitmapFactory.decodeStream(is, null, opts);
                        }
                    }
                }
                if (decoded != null) {
                    int orientation = ExifInterface.ORIENTATION_NORMAL;
                    try (InputStream exifIn = context.getContentResolver().openInputStream(uri)) {
                        if (exifIn != null) {
                            ExifInterface exif = new ExifInterface(exifIn);
                            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                        }
                    } catch (Throwable ignore) {
                    }
                    decoded = applyExifOrientation(decoded, orientation);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }
            final Bitmap finalBitmap = decoded;
            AndroidUtilities.runOnUIThread(() -> callback.onPreviewLoaded(finalBitmap));
        });
    }

    public void commitWallpaper(
            @NonNull Bitmap sourceBitmap,
            int scaleMode,
            float panX,
            float panY,
            float zoom,
            int blurPercent,
            int dimPercent,
            boolean motionEnabled,
            @Nullable Runnable onComplete
    ) {
        final Bitmap copy = sourceBitmap.copy(Bitmap.Config.ARGB_8888, false);
        final int gen = ++wallpaperGeneration;
        Utilities.globalQueue.postRunnable(() -> {
            boolean saved = false;
            try {
                File target = getWallpaperFile();
                if (target != null && copy != null) {
                    File temp = new File(target.getParentFile(), FILE_NAME + ".tmp");
                    try (FileOutputStream out = new FileOutputStream(temp)) {
                        copy.compress(Bitmap.CompressFormat.JPEG, 92, out);
                        out.flush();
                    }
                    if (target.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        target.delete();
                    }
                    saved = temp.renameTo(target);
                }
            } catch (Throwable t) {
                FileLog.e(t);
            }

            final Bitmap blurred = (saved && copy != null && blurPercent > 0)
                    ? createBlurredCopy(copy, blurPercent)
                    : null;
            final boolean finalSaved = saved;
            AndroidUtilities.runOnUIThread(() -> {
                if (gen != wallpaperGeneration) {
                    if (copy != null && !copy.isRecycled()) {
                        copy.recycle();
                    }
                    if (blurred != null && !blurred.isRecycled()) {
                        blurred.recycle();
                    }
                    if (onComplete != null) {
                        onComplete.run();
                    }
                    return;
                }
                if (finalSaved && copy != null) {
                    Bitmap oldMain = cachedBitmap;
                    Bitmap oldBlur = blurredBitmap;
                    cachedBitmap = copy;
                    blurredBitmap = blurred;
                    cachedBlurLevel = blurPercent;

                    PatataConfig.setHomeWallpaperScaleMode(scaleMode);
                    PatataConfig.setHomeWallpaperPanX(panX);
                    PatataConfig.setHomeWallpaperPanY(panY);
                    PatataConfig.setHomeWallpaperZoom(zoom);
                    PatataConfig.setHomeWallpaperBlur(blurPercent);
                    PatataConfig.setHomeWallpaperDim(dimPercent);
                    PatataConfig.setHomeWallpaperMotionEnabled(motionEnabled);
                    PatataConfig.setHomeWallpaperEnabled(true);

                    if (oldMain != null && !oldMain.isRecycled() && oldMain != copy) {
                        oldMain.recycle();
                    }
                    if (oldBlur != null && !oldBlur.isRecycled() && oldBlur != blurred) {
                        oldBlur.recycle();
                    }
                    notifyListeners();
                } else if (copy != null && !copy.isRecycled()) {
                    copy.recycle();
                }
                if (onComplete != null) {
                    onComplete.run();
                }
            });
        });
    }

    public void importFromUri(@NonNull Context context, @NonNull Uri uri, @Nullable Runnable onComplete) {
        loadPreviewFromUri(context, uri, bmp -> {
            if (bmp != null) {
                commitWallpaper(
                        bmp,
                        PatataConfig.getHomeWallpaperScaleMode(),
                        PatataConfig.getHomeWallpaperPanX(),
                        PatataConfig.getHomeWallpaperPanY(),
                        PatataConfig.getHomeWallpaperZoom(),
                        PatataConfig.getHomeWallpaperBlur(),
                        PatataConfig.getHomeWallpaperDim(),
                        PatataConfig.isHomeWallpaperMotionEnabled(),
                        () -> {
                            if (!bmp.isRecycled()) {
                                bmp.recycle();
                            }
                            if (onComplete != null) {
                                onComplete.run();
                            }
                        }
                );
            } else if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    public void resetWallpaper() {
        wallpaperGeneration++;
        isLoading = false;
        PatataConfig.setHomeWallpaperEnabled(false);
        PatataConfig.setHomeWallpaperPanX(0f);
        PatataConfig.setHomeWallpaperPanY(0f);
        PatataConfig.setHomeWallpaperZoom(1.0f);
        PatataConfig.setHomeWallpaperBlur(0);
        PatataConfig.setHomeWallpaperMotionEnabled(false);
        final Bitmap old = cachedBitmap;
        final Bitmap oldBlur = blurredBitmap;
        cachedBitmap = null;
        blurredBitmap = null;
        cachedBlurLevel = -1;
        File file = getWallpaperFile();
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        notifyListeners();
        AndroidUtilities.runOnUIThread(() -> {
            if (old != null && !old.isRecycled()) {
                old.recycle();
            }
            if (oldBlur != null && !oldBlur.isRecycled() && oldBlur != old) {
                oldBlur.recycle();
            }
        });
    }

    public void drawWallpaper(@NonNull Canvas canvas, int width, int height, int fallbackBgColor) {
        drawWallpaper(canvas, width, height, fallbackBgColor, 0f, 0f);
    }

    public void drawWallpaper(@NonNull Canvas canvas, int width, int height, int fallbackBgColor, float motionOffsetX, float motionOffsetY) {
        if (width <= 0 || height <= 0) {
            return;
        }
        canvas.drawColor(fallbackBgColor);
        if (!isWallpaperActive()) {
            return;
        }
        Bitmap bmp = (PatataConfig.getHomeWallpaperBlur() > 0 && blurredBitmap != null && !blurredBitmap.isRecycled())
                ? blurredBitmap
                : cachedBitmap;
        if (bmp == null || bmp.isRecycled()) {
            ensureLoadedAsync();
            return;
        }
        if (PatataConfig.getHomeWallpaperBlur() > 0 && cachedBlurLevel != PatataConfig.getHomeWallpaperBlur()) {
            ensureBlurGeneratedAsync();
        }

        drawConfiguredBitmap(
                canvas,
                bmp,
                width,
                height,
                PatataConfig.getHomeWallpaperScaleMode(),
                PatataConfig.getHomeWallpaperPanX(),
                PatataConfig.getHomeWallpaperPanY(),
                PatataConfig.getHomeWallpaperZoom(),
                PatataConfig.getHomeWallpaperDim(),
                PatataConfig.isHomeWallpaperMotionEnabled(),
                motionOffsetX,
                motionOffsetY,
                drawMatrix,
                bitmapPaint,
                dimPaint
        );
    }

    public static void drawConfiguredBitmap(
            @NonNull Canvas canvas,
            @NonNull Bitmap bmp,
            int width,
            int height,
            int scaleMode,
            float panX,
            float panY,
            float zoom,
            int dimPercent,
            boolean motionEnabled,
            float motionOffsetX,
            float motionOffsetY,
            @NonNull Matrix matrix,
            @NonNull Paint bPaint,
            @NonNull Paint dPaint
    ) {
        final int bw = bmp.getWidth();
        final int bh = bmp.getHeight();
        if (bw <= 0 || bh <= 0 || width <= 0 || height <= 0) {
            return;
        }

        final float scaleX = (float) width / (float) bw;
        final float scaleY = (float) height / (float) bh;
        float baseScale;
        if (scaleMode == PatataConfig.HOME_WALLPAPER_MODE_FIT) {
            baseScale = Math.min(scaleX, scaleY);
        } else if (scaleMode == PatataConfig.HOME_WALLPAPER_MODE_MANUAL) {
            baseScale = Math.max(scaleX, scaleY) * Math.max(0.5f, Math.min(4.0f, zoom));
        } else {
            baseScale = Math.max(scaleX, scaleY);
        }

        if (motionEnabled) {
            baseScale *= 1.04f;
        }

        final float drawW = bw * baseScale;
        final float drawH = bh * baseScale;
        final float maxPanX = Math.max(width * 0.35f, Math.abs(drawW - width) * 0.5f);
        final float maxPanY = Math.max(height * 0.35f, Math.abs(drawH - height) * 0.5f);

        final float dx = (width - drawW) * 0.5f + panX * maxPanX + (motionEnabled ? motionOffsetX : 0f);
        final float dy = (height - drawH) * 0.5f + panY * maxPanY + (motionEnabled ? motionOffsetY : 0f);

        matrix.reset();
        matrix.setScale(baseScale, baseScale);
        matrix.postTranslate(dx, dy);
        canvas.drawBitmap(bmp, matrix, bPaint);

        if (dimPercent > 0) {
            dPaint.setColor(Color.argb((Math.min(80, dimPercent) * 255) / 100, 0, 0, 0));
            canvas.drawRect(0, 0, width, height, dPaint);
        }
    }

    @Nullable
    public static Bitmap createBlurredCopy(@NonNull Bitmap src, int blurPercent) {
        if (blurPercent <= 0 || src.isRecycled()) {
            return null;
        }
        try {
            final int maxBlurSide = 360;
            final float ratio = Math.min(1f, (float) maxBlurSide / Math.max(src.getWidth(), src.getHeight()));
            final int sw = Math.max(16, Math.round(src.getWidth() * ratio));
            final int sh = Math.max(16, Math.round(src.getHeight() * ratio));
            Bitmap scaled = Bitmap.createScaledBitmap(src, sw, sh, true);
            int radius = Math.max(1, Math.round((blurPercent / 100f) * 28f));
            Utilities.stackBlurBitmap(scaled, radius);
            return scaled;
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    public void notifyPreferencesChanged() {
        ensureBlurGeneratedAsync();
        notifyListeners();
    }

    private void notifyListeners() {
        for (Listener listener : listeners) {
            listener.onHomeWallpaperUpdated();
        }
    }

    @Nullable
    private static Bitmap decodeSampledFile(@NonNull File file, int maxSide) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide, maxSide);
        return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
    }

    private static int calculateInSampleSize(int width, int height, int reqWidth, int reqHeight) {
        int inSampleSize = 1;
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    @NonNull
    private static Bitmap applyExifOrientation(@NonNull Bitmap source, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1, -1);
                break;
            default:
                return source;
        }
        Bitmap rotated = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
        if (rotated != source) {
            source.recycle();
        }
        return rotated;
    }

    @NonNull
    public Drawable createDrawable(final int fallbackBgColor, @Nullable final PatataWallpaperMotionHelper motionHelper) {
        return createDrawable(fallbackBgColor, motionHelper, null);
    }

    @NonNull
    public Drawable createDrawable(
            final int fallbackBgColor,
            @Nullable final PatataWallpaperMotionHelper motionHelper,
            @Nullable final org.telegram.ui.ActionBar.Theme.ResourcesProvider resourcesProvider
    ) {
        return new Drawable() {
            @Override
            public void draw(@NonNull Canvas canvas) {
                final Rect bounds = getBounds();
                final int width = bounds.width();
                final int height = bounds.height();
                if (width <= 0 || height <= 0) {
                    return;
                }
                final int dynamicBg = resourcesProvider != null
                        ? org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray, resourcesProvider)
                        : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray);
                final int resolvedBg = dynamicBg != 0 ? dynamicBg : fallbackBgColor;
                final int save = canvas.save();
                canvas.translate(bounds.left, bounds.top);
                drawWallpaper(
                        canvas,
                        width,
                        height,
                        resolvedBg,
                        motionHelper != null ? motionHelper.getOffsetX() : 0f,
                        motionHelper != null ? motionHelper.getOffsetY() : 0f
                );
                canvas.restoreToCount(save);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(@Nullable android.graphics.ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.OPAQUE;
            }
        };
    }

    /**
     * Crea un Drawable que dibuja el wallpaper global alineado a las coordenadas verticales
     * de la ventana raíz, garantizando continuidad exacta entre ActionBar y fragmentView
     * sin desfases, repeticiones ni deformaciones.
     */
    @NonNull
    public Drawable createScreenAlignedDrawable(
            @NonNull final android.view.View hostView,
            final int fallbackBgColor,
            @Nullable final PatataWallpaperMotionHelper motionHelper,
            @Nullable final org.telegram.ui.ActionBar.Theme.ResourcesProvider resourcesProvider
    ) {
        return createScreenAlignedDrawable(hostView, fallbackBgColor, -1, motionHelper, resourcesProvider);
    }

    @NonNull
    public Drawable createScreenAlignedDrawable(
            @NonNull final android.view.View hostView,
            final int fallbackBgColor,
            final int fallbackColorKey,
            @Nullable final PatataWallpaperMotionHelper motionHelper,
            @Nullable final org.telegram.ui.ActionBar.Theme.ResourcesProvider resourcesProvider
    ) {
        final int[] hostLoc = new int[2];
        final int[] rootLoc = new int[2];
        return new Drawable() {
            @Override
            public void draw(@NonNull Canvas canvas) {
                final Rect bounds = getBounds();
                final int width = bounds.width();
                final int height = bounds.height();
                if (width <= 0 || height <= 0) {
                    return;
                }
                final int resolvedBg;
                if (fallbackColorKey >= 0) {
                    final int keyed = resourcesProvider != null
                            ? org.telegram.ui.ActionBar.Theme.getColor(fallbackColorKey, resourcesProvider)
                            : org.telegram.ui.ActionBar.Theme.getColor(fallbackColorKey);
                    resolvedBg = keyed != 0 ? keyed : fallbackBgColor;
                } else if (fallbackBgColor != 0) {
                    resolvedBg = fallbackBgColor;
                } else {
                    resolvedBg = resourcesProvider != null
                            ? org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray, resourcesProvider)
                            : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray);
                }
                final android.view.View root = hostView.getRootView();
                final int refW = (root != null && root.getWidth() > 0) ? Math.max(width, root.getWidth()) : Math.max(width, AndroidUtilities.displaySize.x);
                final int refH = (root != null && root.getHeight() > 0) ? Math.max(height, root.getHeight()) : Math.max(height, AndroidUtilities.displaySize.y);
                int offsetY = 0;
                if (hostView.isAttachedToWindow()) {
                    hostView.getLocationOnScreen(hostLoc);
                    if (root != null) {
                        root.getLocationOnScreen(rootLoc);
                        offsetY = hostLoc[1] - rootLoc[1];
                    } else {
                        offsetY = hostLoc[1];
                    }
                }
                final int save = canvas.save();
                canvas.clipRect(bounds);
                canvas.translate(bounds.left, bounds.top - offsetY);
                drawWallpaper(
                        canvas,
                        refW,
                        refH,
                        resolvedBg,
                        motionHelper != null ? motionHelper.getOffsetX() : 0f,
                        motionHelper != null ? motionHelper.getOffsetY() : 0f
                );
                canvas.restoreToCount(save);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(@Nullable android.graphics.ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.OPAQUE;
            }
        };
    }
}
