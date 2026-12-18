package org.telegram.messenger.patatagram.updater;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Html;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser seguro de Markdown para notas de GitHub Releases sin ejecución de HTML arbitrario,
 * junto con cargador asíncrono de imágenes promocionales desde URLs HTTPS confiables.
 */
public final class PatataReleaseNotesParser {

    public interface PromoImageCallback {
        void onImageLoaded(@Nullable Bitmap bitmap);
    }

    private static final int MAX_IMAGE_REDIRECTS = 5;
    private static final int MAX_IMAGE_BYTES = 6 * 1024 * 1024;
    private static final Pattern MD_IMAGE_LINE = Pattern.compile("^!\\[[^\\]]*\\]\\((https://[^\\s)]+)\\)\\s*$");
    private static final Pattern MD_LINK_OR_BOLD_OR_CODE = Pattern.compile(
            "\\[([^\\]]+)\\]\\((https://[^\\s)]+)\\)|\\*\\*([^*]+)\\*\\*|`([^`]+)`|(https://[^\\s<>()]+)"
    );
    private static final Pattern HTML_COMMENT_PATTERN = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern HTML_IGNORED_BLOCKS = Pattern.compile("(?is)<(script|style|head)\\b[^>]*>.*?</\\1>");
    private static final Pattern HTML_TAG_DETECT = Pattern.compile("(?i)<(html|body|h[1-6]|p|div|span|strong|b|em|i|code|pre|ul|ol|li|br|a|hr)\\b[^>]*>");
    private static final Pattern HTML_EMPTY_TAGS = Pattern.compile("(?is)<(span|div|p|strong|b|em|i|code)[^>]*>\\s*</\\1>");

    private PatataReleaseNotesParser() {
    }

    @NonNull
    public static CharSequence parse(
            @NonNull Context context,
            @Nullable String rawMarkdown,
            int linkColor,
            int codeBgColor
    ) {
        if (rawMarkdown == null || rawMarkdown.trim().isEmpty()) {
            return "";
        }
        String cleaned = HTML_COMMENT_PATTERN.matcher(rawMarkdown).replaceAll("");
        cleaned = HTML_IGNORED_BLOCKS.matcher(cleaned).replaceAll("");
        if (HTML_TAG_DETECT.matcher(cleaned).find()) {
            return parseHtmlNotes(context, cleaned, linkColor, codeBgColor);
        }
        final SpannableStringBuilder out = new SpannableStringBuilder();
        final String[] lines = cleaned.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        boolean inCodeBlock = false;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();

            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock;
                continue;
            }
            if (MD_IMAGE_LINE.matcher(trimmed).matches()) {
                continue;
            }

            if (out.length() > 0) {
                out.append('\n');
            }

            if (inCodeBlock) {
                int start = out.length();
                out.append(line);
                out.setSpan(new TypefaceSpan("monospace"), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(codeBgColor), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                continue;
            }

            float headingScale = 0f;
            if (trimmed.startsWith("### ")) {
                headingScale = 1.06f;
                line = trimmed.substring(4).trim();
            } else if (trimmed.startsWith("## ")) {
                headingScale = 1.12f;
                line = trimmed.substring(3).trim();
            } else if (trimmed.startsWith("# ")) {
                headingScale = 1.18f;
                line = trimmed.substring(2).trim();
            } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                line = "• " + trimmed.substring(2).trim();
            }

            int lineStart = out.length();
            appendInlineFormatted(context, out, line, linkColor, codeBgColor);
            if (headingScale > 0f && out.length() > lineStart) {
                out.setSpan(new StyleSpan(Typeface.BOLD), lineStart, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(headingScale), lineStart, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return out;
    }

    @NonNull
    private static CharSequence parseHtmlNotes(
            @NonNull Context context,
            @NonNull String html,
            int linkColor,
            int codeBgColor
    ) {
        String sanitized = html
                .replaceAll("(?i)</?(html|body)[^>]*>", "")
                .replaceAll("(?i)<img\\b[^>]*>", "")
                .replaceAll("(?i)<li\\b[^>]*>", "<br>&#8226; ")
                .replaceAll("(?i)</li>", "")
                .replaceAll("(?i)</?(ul|ol)[^>]*>", "<br>");
        for (int pass = 0; pass < 3; pass++) {
            String next = HTML_EMPTY_TAGS.matcher(sanitized).replaceAll("");
            if (next.equals(sanitized)) {
                break;
            }
            sanitized = next;
        }
        Spanned parsed;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            parsed = Html.fromHtml(sanitized, Html.FROM_HTML_MODE_COMPACT);
        } else {
            //noinspection deprecation
            parsed = Html.fromHtml(sanitized);
        }
        SpannableStringBuilder out = new SpannableStringBuilder(parsed);
        URLSpan[] urlSpans = out.getSpans(0, out.length(), URLSpan.class);
        if (urlSpans != null) {
            for (URLSpan span : urlSpans) {
                int start = out.getSpanStart(span);
                int end = out.getSpanEnd(span);
                int flags = out.getSpanFlags(span);
                String url = span.getURL();
                out.removeSpan(span);
                if (start >= 0 && end > start && isSafeHttpsUrl(url)) {
                    out.setSpan(new ClickableSpan() {
                        @Override
                        public void onClick(@NonNull View widget) {
                            Browser.openUrl(context, url);
                        }

                        @Override
                        public void updateDrawState(@NonNull TextPaint ds) {
                            super.updateDrawState(ds);
                            ds.setColor(linkColor);
                            ds.setUnderlineText(false);
                        }
                    }, start, end, flags);
                }
            }
        }
        // Trim leading/trailing whitespace & excessive blank lines
        int trimStart = 0;
        while (trimStart < out.length() && Character.isWhitespace(out.charAt(trimStart))) {
            trimStart++;
        }
        int trimEnd = out.length();
        while (trimEnd > trimStart && Character.isWhitespace(out.charAt(trimEnd - 1))) {
            trimEnd--;
        }
        if (trimStart > 0 || trimEnd < out.length()) {
            out = new SpannableStringBuilder(out.subSequence(trimStart, trimEnd));
        }
        return out;
    }

    private static void appendInlineFormatted(
            @NonNull Context context,
            @NonNull SpannableStringBuilder out,
            @NonNull String text,
            int linkColor,
            int codeBgColor
    ) {
        Matcher m = MD_LINK_OR_BOLD_OR_CODE.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                out.append(text, last, m.start());
            }
            if (m.group(1) != null && m.group(2) != null) {
                final String label = m.group(1);
                final String url = m.group(2);
                appendClickableUrl(context, out, label, url, linkColor);
            } else if (m.group(3) != null) {
                int s = out.length();
                out.append(m.group(3));
                out.setSpan(new StyleSpan(Typeface.BOLD), s, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(4) != null) {
                int s = out.length();
                out.append(m.group(4));
                out.setSpan(new TypefaceSpan("monospace"), s, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(codeBgColor), s, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (m.group(5) != null) {
                final String url = m.group(5);
                appendClickableUrl(context, out, shortenGitHubUrl(url), url, linkColor);
            }
            last = m.end();
        }
        if (last < text.length()) {
            out.append(text, last, text.length());
        }
    }

    private static void appendClickableUrl(
            @NonNull Context context,
            @NonNull SpannableStringBuilder out,
            @NonNull String label,
            @NonNull String url,
            int linkColor
    ) {
        int s = out.length();
        out.append(label);
        if (isSafeHttpsUrl(url)) {
            out.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    Browser.openUrl(context, url);
                }

                @Override
                public void updateDrawState(@NonNull TextPaint ds) {
                    super.updateDrawState(ds);
                    ds.setColor(linkColor);
                    ds.setUnderlineText(false);
                }
            }, s, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private static boolean isSafeHttpsUrl(@Nullable String rawUrl) {
        if (rawUrl == null || !rawUrl.startsWith("https://")) {
            return false;
        }
        try {
            URL parsed = new URL(rawUrl);
            return "https".equalsIgnoreCase(parsed.getProtocol())
                    && parsed.getHost() != null
                    && !parsed.getHost().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    @NonNull
    private static String shortenGitHubUrl(@NonNull String url) {
        int commitIdx = url.indexOf("/commit/");
        if (commitIdx != -1 && url.length() >= commitIdx + 15) {
            return "commit " + url.substring(commitIdx + 8, Math.min(url.length(), commitIdx + 15));
        }
        int runIdx = url.indexOf("/actions/runs/");
        if (runIdx != -1) {
            return "Actions #" + url.substring(runIdx + "/actions/runs/".length());
        }
        return url;
    }

    @NonNull
    public static AtomicBoolean loadPromoImageAsync(@Nullable String url, @NonNull PromoImageCallback callback) {
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        if (url == null || !PatataUpdateManager.isTrustedGitHubHttpsUrl(url)) {
            AndroidUtilities.runOnUIThread(() -> {
                if (!cancelled.get()) {
                    callback.onImageLoaded(null);
                }
            });
            return cancelled;
        }
        Utilities.globalQueue.postRunnable(() -> {
            Bitmap bmp = null;
            HttpURLConnection conn = null;
            try {
                if (cancelled.get()) {
                    return;
                }
                conn = openTrustedImageConnectionWithRedirects(url, cancelled);
                if (conn != null && conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    try (InputStream in = new BufferedInputStream(conn.getInputStream());
                         ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        byte[] buf = new byte[8192];
                        int r;
                        int total = 0;
                        while ((r = in.read(buf)) != -1) {
                            if (cancelled.get()) {
                                return;
                            }
                            total += r;
                            if (total > MAX_IMAGE_BYTES) {
                                return;
                            }
                            baos.write(buf, 0, r);
                        }
                        byte[] bytes = baos.toByteArray();
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
                        if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                            return;
                        }
                        int sample = 1;
                        while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 800) {
                            sample *= 2;
                        }
                        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
                        decodeOpts.inSampleSize = sample;
                        Bitmap decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, decodeOpts);
                        if (decoded != null && decoded.getWidth() > 0 && decoded.getHeight() > 0) {
                            bmp = decoded;
                        } else if (decoded != null) {
                            decoded.recycle();
                        }
                    }
                }
            } catch (Throwable t) {
                FileLog.e(t);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
            final Bitmap finalBmp = bmp;
            AndroidUtilities.runOnUIThread(() -> {
                if (cancelled.get()) {
                    if (finalBmp != null && !finalBmp.isRecycled()) {
                        finalBmp.recycle();
                    }
                    return;
                }
                callback.onImageLoaded(finalBmp);
            });
        });
        return cancelled;
    }

    @Nullable
    private static HttpURLConnection openTrustedImageConnectionWithRedirects(
            @NonNull String initialUrl,
            @NonNull AtomicBoolean cancelled
    ) throws Exception {
        final Set<String> visited = new HashSet<>();
        String currentUrl = initialUrl;
        for (int i = 0; i <= MAX_IMAGE_REDIRECTS; i++) {
            if (cancelled.get() || !PatataUpdateManager.isTrustedGitHubHttpsUrl(currentUrl) || !visited.add(currentUrl)) {
                return null;
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307
                    || status == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.trim().isEmpty()) {
                    return null;
                }
                currentUrl = new URL(new URL(currentUrl), location.trim()).toString();
                continue;
            }
            return conn;
        }
        return null;
    }
}
