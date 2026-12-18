package org.telegram.messenger.patatagram.updater;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.patatagram.PatataConfig;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gestor integrado de actualizaciones de PatataGram mediante la API oficial de GitHub Releases.
 * Consulta la última release estable, descarga el APK dentro de la aplicación, verifica
 * HTTPS, tamaño, SHA-256 (cuando existe), packageName, versionCode y certificado de firma,
 * e invoca el instalador oficial de Android mediante FileProvider.
 */
public final class PatataUpdateManager {

    public static final String GITHUB_LATEST_RELEASE_API =
            "https://api.github.com/repos/ishigami98/PatataGram/releases/latest";

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 25000;
    private static final int MAX_REDIRECTS = 5;
    private static final String APK_MIME = "application/vnd.android.package-archive";

    private static final Pattern VERSION_CODE_PATTERN =
            Pattern.compile("(?i)(?:versionCode|version_code)\\s*[:=]\\s*(\\d+)");
    private static final Pattern SHA256_PATTERN =
            Pattern.compile("(?i)(?:sha256|sha-256)\\s*[:=\\s]\\s*([0-9a-f]{64})");

    public enum State {
        IDLE,
        CHECKING,
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        DOWNLOADING,
        VERIFYING,
        PAUSED,
        READY_TO_INSTALL,
        WAITING_FOR_PERMISSION,
        INSTALLING,
        CANCELLED,
        ERROR
    }

    public enum ErrorCode {
        NONE,
        NETWORK_ERROR,
        GITHUB_UNAVAILABLE,
        NO_COMPATIBLE_APK,
        DEBUG_BUILD_MISMATCH,
        DOWNLOAD_INTERRUPTED,
        INVALID_APK,
        SIGNATURE_MISMATCH,
        PACKAGE_MISMATCH,
        VERSION_DOWNGRADE,
        SHA256_MISMATCH,
        MIN_SDK_INCOMPATIBLE
    }

    public interface Listener {
        void onUpdateStateChanged(@NonNull State state);
    }

    private static final PatataUpdateManager INSTANCE = new PatataUpdateManager();

    public static PatataUpdateManager getInstance() {
        return INSTANCE;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PatataUpdateWorker");
        t.setDaemon(true);
        return t;
    });
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);
    private final AtomicInteger downloadGeneration = new AtomicInteger(0);
    @Nullable
    private volatile HttpURLConnection activeDownloadConn;
    @Nullable
    private volatile String remindedLaterTag;

    private volatile State state = State.IDLE;
    private volatile ErrorCode lastError = ErrorCode.NONE;
    @Nullable
    private volatile String lastErrorDetail;
    @Nullable
    private volatile PatataUpdateInfo latestUpdate;
    @Nullable
    private volatile File downloadedApkFile;
    private volatile int downloadProgress = 0;
    private volatile long downloadedBytes = 0;
    private volatile long totalBytes = 0;

    private PatataUpdateManager() {
    }

    public void addListener(@NonNull Listener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    @NonNull
    public State getState() {
        return state;
    }

    @NonNull
    public ErrorCode getLastError() {
        return lastError;
    }

    @Nullable
    public String getLastErrorDetail() {
        return lastErrorDetail;
    }

    @Nullable
    public PatataUpdateInfo getLatestUpdate() {
        return latestUpdate;
    }

    public int getDownloadProgress() {
        return downloadProgress;
    }

    public long getDownloadedBytes() {
        return downloadedBytes;
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    @Nullable
    public File getDownloadedApkFile() {
        return downloadedApkFile;
    }

    public boolean isDebugBuild() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null && ctx.getPackageName().endsWith(".debug")) {
            return true;
        }
        return BuildConfig.DEBUG;
    }

    @NonNull
    public String getInstalledVersionName() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
                if (info != null && info.versionName != null && !info.versionName.isEmpty()) {
                    return info.versionName;
                }
            } catch (Exception ignore) {
            }
        }
        return PatataConfig.PATATA_VERSION_NAME;
    }

    public long getInstalledVersionCode() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
                if (info != null) {
                    return PackageInfoCompat.getLongVersionCode(info);
                }
            } catch (Exception ignore) {
            }
        }
        return PatataConfig.PATATA_VERSION_CODE;
    }

    public void checkForUpdates() {
        if (state == State.CHECKING || state == State.DOWNLOADING) {
            return;
        }
        lastError = ErrorCode.NONE;
        lastErrorDetail = null;
        setState(State.CHECKING);

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(GITHUB_LATEST_RELEASE_API);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "PatataGram/" + getInstalledVersionName());

                int code = conn.getResponseCode();
                if (code == 404 || code == 403 || code >= 500) {
                    fail(ErrorCode.GITHUB_UNAVAILABLE, "HTTP " + code);
                    return;
                }
                if (code < 200 || code >= 300) {
                    fail(ErrorCode.NETWORK_ERROR, "HTTP " + code);
                    return;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                }

                JSONObject json = new JSONObject(sb.toString());
                boolean isDraft = json.optBoolean("draft", false);
                boolean isPrerelease = json.optBoolean("prerelease", false);
                if (isDraft || isPrerelease) {
                    latestUpdate = null;
                    setState(State.UP_TO_DATE);
                    return;
                }

                String tagName = json.optString("tag_name", "").trim();
                String releaseName = json.optString("name", tagName).trim();
                String body = json.optString("body", "");
                String htmlUrl = json.optString("html_url", "");
                String commitSha = json.optString("target_commitish", "").trim();
                String publishedAt = json.optString("published_at", "").trim();
                String remoteVersionName = normalizeVersionName(tagName.isEmpty() ? releaseName : tagName);
                long remoteVersionCode = parseVersionCodeFromBody(body);

                JSONArray assets = json.optJSONArray("assets");
                JSONObject selectedAsset = selectBestReleaseApkAsset(assets);
                if (selectedAsset == null) {
                    latestUpdate = null;
                    fail(ErrorCode.NO_COMPATIBLE_APK, null);
                    return;
                }

                String promoImageUrl = selectPromoImageUrl(assets, body);
                String assetName = selectedAsset.optString("name", "");
                String downloadUrl = selectedAsset.optString("browser_download_url", "");
                String contentType = selectedAsset.optString("content_type", "");
                long assetSize = selectedAsset.optLong("size", 0L);

                if (!isTrustedGitHubHttpsUrl(downloadUrl)) {
                    fail(ErrorCode.NO_COMPATIBLE_APK, "Untrusted URL");
                    return;
                }

                String sha256 = parseSha256(selectedAsset.optString("digest", ""), body);
                PatataUpdateInfo info = new PatataUpdateInfo(
                        tagName,
                        releaseName,
                        body,
                        htmlUrl,
                        assetName,
                        downloadUrl,
                        contentType,
                        assetSize,
                        sha256,
                        remoteVersionCode,
                        remoteVersionName,
                        isPrerelease,
                        isDraft,
                        promoImageUrl,
                        commitSha.isEmpty() ? null : commitSha,
                        publishedAt.isEmpty() ? null : publishedAt
                );
                latestUpdate = info;

                if (!isRemoteNewer(info)) {
                    setState(State.UP_TO_DATE);
                    return;
                }

                File cached = getTargetApkFile();
                if (cached != null && cached.exists() && cached.length() > 0) {
                    ErrorCode verifyError = verifyApkFile(cached, info);
                    if (verifyError == ErrorCode.NONE) {
                        downloadedApkFile = cached;
                        downloadProgress = 100;
                        downloadedBytes = cached.length();
                        totalBytes = cached.length();
                        setState(State.READY_TO_INSTALL);
                        return;
                    }
                }

                setState(State.UPDATE_AVAILABLE);
            } catch (Exception e) {
                FileLog.e(e);
                fail(ErrorCode.NETWORK_ERROR, e.getMessage());
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    public void startDownload() {
        final PatataUpdateInfo info = latestUpdate;
        if (info == null || state == State.DOWNLOADING || state == State.VERIFYING || state == State.CHECKING) {
            return;
        }
        if (isDebugBuild()) {
            fail(ErrorCode.DEBUG_BUILD_MISMATCH, null);
            return;
        }
        if (!isTrustedGitHubHttpsUrl(info.downloadUrl)) {
            fail(ErrorCode.NO_COMPATIBLE_APK, "Untrusted URL");
            return;
        }

        final int gen = downloadGeneration.incrementAndGet();
        cancelRequested.set(false);
        lastError = ErrorCode.NONE;
        lastErrorDetail = null;
        downloadProgress = 0;
        downloadedBytes = 0;
        totalBytes = info.assetSize;
        setState(State.DOWNLOADING);

        executor.execute(() -> {
            File targetFile = getTargetApkFile();
            if (targetFile == null) {
                if (gen == downloadGeneration.get()) fail(ErrorCode.DOWNLOAD_INTERRUPTED, "No cache dir");
                return;
            }
            File parent = targetFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                if (gen == downloadGeneration.get()) fail(ErrorCode.DOWNLOAD_INTERRUPTED, "Cannot create dir");
                return;
            }
            File partFile = new File(parent, targetFile.getName() + ".part");
            if (partFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                partFile.delete();
            }

            HttpURLConnection conn = null;
            try {
                conn = openTrustedConnectionWithRedirects(info.downloadUrl);
                activeDownloadConn = conn;
                if (conn == null) {
                    if (gen == downloadGeneration.get()) fail(ErrorCode.NO_COMPATIBLE_APK, "Invalid redirect");
                    return;
                }
                int responseCode = conn.getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    if (gen == downloadGeneration.get()) fail(ErrorCode.DOWNLOAD_INTERRUPTED, "HTTP " + responseCode);
                    return;
                }

                long contentLength = conn.getContentLengthLong();
                if (contentLength <= 0 && info.assetSize > 0) {
                    contentLength = info.assetSize;
                }
                totalBytes = contentLength;

                MessageDigest shaDigest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[16384];
                long totalRead = 0;
                long lastNotifyTime = 0;

                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(partFile)) {
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        if (cancelRequested.get() || gen != downloadGeneration.get()) {
                            //noinspection ResultOfMethodCallIgnored
                            partFile.delete();
                            if (gen == downloadGeneration.get()) {
                                downloadProgress = 0;
                                downloadedBytes = 0;
                                setState(State.CANCELLED);
                            }
                            return;
                        }
                        out.write(buffer, 0, read);
                        shaDigest.update(buffer, 0, read);
                        totalRead += read;
                        downloadedBytes = totalRead;

                        long now = System.currentTimeMillis();
                        if (now - lastNotifyTime >= 120) {
                            lastNotifyTime = now;
                            if (contentLength > 0) {
                                downloadProgress = (int) Math.min(100, (totalRead * 100L) / contentLength);
                            }
                            if (gen == downloadGeneration.get()) {
                                notifyListeners();
                            }
                        }
                    }
                    out.flush();
                }

                if (cancelRequested.get() || gen != downloadGeneration.get()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    if (gen == downloadGeneration.get()) {
                        downloadProgress = 0;
                        downloadedBytes = 0;
                        setState(State.CANCELLED);
                    }
                    return;
                }

                downloadProgress = 100;
                setState(State.VERIFYING);

                if (info.assetSize > 0 && totalRead != info.assetSize) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    if (gen == downloadGeneration.get()) fail(ErrorCode.DOWNLOAD_INTERRUPTED, "Size mismatch");
                    return;
                }

                if (info.expectedSha256 != null && !info.expectedSha256.isEmpty()) {
                    String actualSha = bytesToHex(shaDigest.digest());
                    if (!info.expectedSha256.equalsIgnoreCase(actualSha)) {
                        //noinspection ResultOfMethodCallIgnored
                        partFile.delete();
                        if (gen == downloadGeneration.get()) fail(ErrorCode.SHA256_MISMATCH, null);
                        return;
                    }
                }

                if (cancelRequested.get() || gen != downloadGeneration.get()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    return;
                }

                ErrorCode verifyErr = verifyApkFile(partFile, info);
                if (verifyErr != ErrorCode.NONE) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    if (gen == downloadGeneration.get()) fail(verifyErr, null);
                    return;
                }

                if (cancelRequested.get() || gen != downloadGeneration.get()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    return;
                }

                if (targetFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    targetFile.delete();
                }
                if (!partFile.renameTo(targetFile)) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                    if (gen == downloadGeneration.get()) fail(ErrorCode.DOWNLOAD_INTERRUPTED, "Rename failed");
                    return;
                }

                if (gen != downloadGeneration.get()) {
                    //noinspection ResultOfMethodCallIgnored
                    targetFile.delete();
                    return;
                }
                downloadedApkFile = targetFile;
                downloadProgress = 100;
                downloadedBytes = targetFile.length();
                setState(State.READY_TO_INSTALL);
            } catch (Exception e) {
                if (partFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                }
                if (cancelRequested.get() || gen != downloadGeneration.get()) {
                    if (gen == downloadGeneration.get()) {
                        downloadProgress = 0;
                        downloadedBytes = 0;
                        setState(State.CANCELLED);
                    }
                } else {
                    FileLog.e(e);
                    fail(ErrorCode.DOWNLOAD_INTERRUPTED, e.getMessage());
                }
            } finally {
                activeDownloadConn = null;
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    public void cancelDownload() {
        cancelRequested.set(true);
        downloadGeneration.incrementAndGet();
        final HttpURLConnection conn = activeDownloadConn;
        if (conn != null) {
            executor.execute(() -> {
                try {
                    conn.disconnect();
                } catch (Throwable ignore) {
                }
            });
        }
        downloadProgress = 0;
        downloadedBytes = 0;
        if (state == State.DOWNLOADING || state == State.VERIFYING) {
            setState(State.CANCELLED);
        }
    }

    public void remindMeLater() {
        if (latestUpdate != null) {
            remindedLaterTag = latestUpdate.tagName;
        }
    }

    public boolean wasRemindedLaterForCurrent() {
        return latestUpdate != null && latestUpdate.tagName.equals(remindedLaterTag);
    }

    public void onHostActivityResumed(@NonNull Activity activity) {
        if (state == State.WAITING_FOR_PERMISSION && canRequestPackageInstalls(activity)) {
            installDownloadedApk(activity);
        } else if (state == State.INSTALLING) {
            setState(State.READY_TO_INSTALL);
        }
    }

    public boolean canRequestPackageInstalls(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return context.getPackageManager().canRequestPackageInstalls();
        }
        return true;
    }

    public void openUnknownAppSourcesSettings(@NonNull Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        }
    }

    public boolean installDownloadedApk(@NonNull Activity activity) {
        File apk = downloadedApkFile;
        if (apk == null || !apk.exists()) {
            fail(ErrorCode.INVALID_APK, null);
            return false;
        }
        if (isDebugBuild()) {
            fail(ErrorCode.DEBUG_BUILD_MISMATCH, null);
            return false;
        }
        ErrorCode verifyErr = verifyApkFile(apk, latestUpdate);
        if (verifyErr != ErrorCode.NONE) {
            fail(verifyErr, null);
            return false;
        }
        if (!canRequestPackageInstalls(activity)) {
            setState(State.WAITING_FOR_PERMISSION);
            openUnknownAppSourcesSettings(activity);
            return false;
        }

        setState(State.INSTALLING);
        Uri apkUri = FileProvider.getUriForFile(
                activity,
                ApplicationLoader.getApplicationId() + ".provider",
                apk
        );
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(apkUri, APK_MIME);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
        return true;
    }

    @NonNull
    public ErrorCode verifyApkFile(@NonNull File apkFile, @Nullable PatataUpdateInfo info) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null || !apkFile.exists() || apkFile.length() == 0) {
            return ErrorCode.INVALID_APK;
        }

        try {
            PackageManager pm = ctx.getPackageManager();
            int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? PackageManager.GET_SIGNING_CERTIFICATES
                    : PackageManager.GET_SIGNATURES;

            PackageInfo archiveInfo = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), flags);
            if (archiveInfo == null || archiveInfo.applicationInfo == null) {
                return ErrorCode.INVALID_APK;
            }

            if (!ctx.getPackageName().equals(archiveInfo.packageName)) {
                return ErrorCode.PACKAGE_MISMATCH;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (archiveInfo.applicationInfo.minSdkVersion > Build.VERSION.SDK_INT) {
                    return ErrorCode.MIN_SDK_INCOMPATIBLE;
                }
            }

            long archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo);
            long installedVersionCode = getInstalledVersionCode();
            if (archiveVersionCode > 0 && installedVersionCode > 0 && archiveVersionCode < installedVersionCode) {
                return ErrorCode.VERSION_DOWNGRADE;
            }
            if (archiveVersionCode > 0 && installedVersionCode > 0 && archiveVersionCode == installedVersionCode) {
                String archiveName = archiveInfo.versionName != null ? normalizeVersionName(archiveInfo.versionName) : "";
                String installedName = normalizeVersionName(getInstalledVersionName());
                if (compareVersionNames(archiveName, installedName) <= 0) {
                    return ErrorCode.VERSION_DOWNGRADE;
                }
            }

            PackageInfo installedInfo = pm.getPackageInfo(ctx.getPackageName(), flags);
            Set<String> installedCerts = extractSignatureSha256Set(installedInfo);
            Set<String> archiveCerts = extractSignatureSha256Set(archiveInfo);
            if (installedCerts.isEmpty() || archiveCerts.isEmpty() || !installedCerts.equals(archiveCerts)) {
                return ErrorCode.SIGNATURE_MISMATCH;
            }

            if (info != null && info.assetSize > 0 && apkFile.length() != info.assetSize) {
                return ErrorCode.INVALID_APK;
            }

            return ErrorCode.NONE;
        } catch (Exception e) {
            FileLog.e(e);
            return ErrorCode.INVALID_APK;
        }
    }

    @NonNull
    private Set<String> extractSignatureSha256Set(@Nullable PackageInfo info) {
        Set<String> result = new HashSet<>();
        if (info == null) {
            return result;
        }
        Signature[] signatures = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            SigningInfo signingInfo = info.signingInfo;
            if (signingInfo != null) {
                signatures = signingInfo.hasMultipleSigners()
                        ? signingInfo.getApkContentsSigners()
                        : signingInfo.getSigningCertificateHistory();
            }
        }
        if (signatures == null) {
            signatures = info.signatures;
        }
        if (signatures != null) {
            for (Signature sig : signatures) {
                if (sig != null) {
                    try {
                        MessageDigest md = MessageDigest.getInstance("SHA-256");
                        result.add(bytesToHex(md.digest(sig.toByteArray())));
                    } catch (Exception ignore) {
                    }
                }
            }
        }
        return result;
    }

    @Nullable
    private static String selectPromoImageUrl(@Nullable JSONArray assets, @NonNull String body) {
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) continue;
                String name = asset.optString("name", "").toLowerCase(Locale.US);
                String url = asset.optString("browser_download_url", "");
                if ((name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".webp"))
                        && isTrustedGitHubHttpsUrl(url)) {
                    return url;
                }
            }
        }
        Matcher imgMatcher = Pattern.compile("!\\[[^\\]]*\\]\\((https://[^\\s)]+)\\)").matcher(body);
        if (imgMatcher.find()) {
            String url = imgMatcher.group(1);
            if (isTrustedGitHubHttpsUrl(url)) {
                return url;
            }
        }
        return null;
    }

    @Nullable
    private JSONObject selectBestReleaseApkAsset(@Nullable JSONArray assets) {
        if (assets == null || assets.length() == 0) {
            return null;
        }
        List<JSONObject> candidates = new ArrayList<>();
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) {
                continue;
            }
            String name = asset.optString("name", "");
            String lower = name.toLowerCase(Locale.US);
            String contentType = asset.optString("content_type", "");
            String url = asset.optString("browser_download_url", "");

            boolean isApk = lower.endsWith(".apk") || APK_MIME.equalsIgnoreCase(contentType);
            if (!isApk || !isTrustedGitHubHttpsUrl(url)) {
                continue;
            }
            if (lower.contains("debug") || lower.endsWith(".zip") || lower.endsWith(".tar.gz")) {
                continue;
            }
            candidates.add(asset);
        }
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }

        List<String> abis = Arrays.asList(Build.SUPPORTED_ABIS);
        JSONObject best = candidates.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (JSONObject candidate : candidates) {
            String lower = candidate.optString("name", "").toLowerCase(Locale.US);
            int score = 0;
            if (lower.contains("patatagram")) score += 40;
            if (lower.contains("release")) score += 20;
            if (lower.contains("afat")) score += 15;
            if (lower.contains("universal")) score += 10;
            for (int idx = 0; idx < abis.size(); idx++) {
                String abi = abis.get(idx).toLowerCase(Locale.US);
                if (lower.contains(abi)) {
                    score += 30 - idx * 5;
                    break;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private boolean isRemoteNewer(@NonNull PatataUpdateInfo info) {
        if (info.remoteVersionCode > 0 && info.remoteVersionCode > getInstalledVersionCode()) {
            return true;
        }
        return compareVersionNames(info.remoteVersionName, getInstalledVersionName()) > 0;
    }

    public static int compareVersionNames(@NonNull String a, @NonNull String b) {
        String cleanA = normalizeVersionName(a);
        String cleanB = normalizeVersionName(b);
        String[] partsA = cleanA.split("[.\\-_+]");
        String[] partsB = cleanB.split("[.\\-_+]");
        int max = Math.max(partsA.length, partsB.length);
        for (int i = 0; i < max; i++) {
            int numA = i < partsA.length ? parseLeadingInt(partsA[i]) : 0;
            int numB = i < partsB.length ? parseLeadingInt(partsB[i]) : 0;
            if (numA != numB) {
                return Integer.compare(numA, numB);
            }
        }
        return 0;
    }

    private static int parseLeadingInt(@NonNull String segment) {
        int val = 0;
        boolean found = false;
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c >= '0' && c <= '9') {
                found = true;
                val = val * 10 + (c - '0');
            } else if (found) {
                break;
            }
        }
        return val;
    }

    @NonNull
    private static String normalizeVersionName(@NonNull String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed;
    }

    private static long parseVersionCodeFromBody(@NonNull String body) {
        Matcher m = VERSION_CODE_PATTERN.matcher(body);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignore) {
            }
        }
        return 0L;
    }

    @Nullable
    private static String parseSha256(@Nullable String digestField, @NonNull String body) {
        if (digestField != null && digestField.toLowerCase(Locale.US).startsWith("sha256:")) {
            String hex = digestField.substring("sha256:".length()).trim();
            if (hex.length() == 64) {
                return hex;
            }
        }
        Matcher m = SHA256_PATTERN.matcher(body);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    public static boolean isTrustedGitHubHttpsUrl(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty()) {
            return false;
        }
        try {
            URL url = new URL(rawUrl);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return false;
            }
            String host = url.getHost();
            if (host == null) {
                return false;
            }
            String lower = host.toLowerCase(Locale.US);
            return lower.equals("github.com")
                    || lower.equals("api.github.com")
                    || lower.endsWith(".githubusercontent.com");
        } catch (Exception e) {
            return false;
        }
    }

    @Nullable
    private HttpURLConnection openTrustedConnectionWithRedirects(@NonNull String initialUrl) throws Exception {
        String currentUrl = initialUrl;
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            if (!isTrustedGitHubHttpsUrl(currentUrl)) {
                return null;
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", "PatataGram/" + getInstalledVersionName());
            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307
                    || status == 308) {
                String next = conn.getHeaderField("Location");
                conn.disconnect();
                if (next == null || next.isEmpty()) {
                    return null;
                }
                currentUrl = new URL(new URL(currentUrl), next).toString();
                continue;
            }
            return conn;
        }
        return null;
    }

    @Nullable
    private File getTargetApkFile() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return null;
        }
        return new File(ctx.getFilesDir(), "cache/patatagram_update.apk");
    }

    @NonNull
    private static String bytesToHex(@NonNull byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private void fail(@NonNull ErrorCode error, @Nullable String detail) {
        this.lastError = error;
        this.lastErrorDetail = detail;
        setState(State.ERROR);
    }

    private void setState(@NonNull State newState) {
        this.state = newState;
        notifyListeners();
    }

    private void notifyListeners() {
        final State snapshot = this.state;
        AndroidUtilities.runOnUIThread(() -> {
            for (Listener listener : listeners) {
                listener.onUpdateStateChanged(snapshot);
            }
        });
    }
}
