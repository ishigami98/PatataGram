package org.telegram.messenger.patatagram.updater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Metadatos inmutables de una release estable de PatataGram obtenida desde GitHub Releases API.
 */
public final class PatataUpdateInfo {

    @NonNull
    public final String tagName;
    @NonNull
    public final String releaseName;
    @NonNull
    public final String body;
    @NonNull
    public final String htmlUrl;
    @NonNull
    public final String assetName;
    @NonNull
    public final String downloadUrl;
    @NonNull
    public final String contentType;
    public final long assetSize;
    @Nullable
    public final String expectedSha256;
    public final long remoteVersionCode;
    @NonNull
    public final String remoteVersionName;
    public final boolean isPrerelease;
    public final boolean isDraft;
    @Nullable
    public final String promoImageUrl;
    @Nullable
    public final String commitSha;
    @Nullable
    public final String publishedAt;

    public PatataUpdateInfo(
            @NonNull String tagName,
            @NonNull String releaseName,
            @NonNull String body,
            @NonNull String htmlUrl,
            @NonNull String assetName,
            @NonNull String downloadUrl,
            @NonNull String contentType,
            long assetSize,
            @Nullable String expectedSha256,
            long remoteVersionCode,
            @NonNull String remoteVersionName,
            boolean isPrerelease,
            boolean isDraft
    ) {
        this(tagName, releaseName, body, htmlUrl, assetName, downloadUrl, contentType, assetSize,
                expectedSha256, remoteVersionCode, remoteVersionName, isPrerelease, isDraft,
                null, null, null);
    }

    public PatataUpdateInfo(
            @NonNull String tagName,
            @NonNull String releaseName,
            @NonNull String body,
            @NonNull String htmlUrl,
            @NonNull String assetName,
            @NonNull String downloadUrl,
            @NonNull String contentType,
            long assetSize,
            @Nullable String expectedSha256,
            long remoteVersionCode,
            @NonNull String remoteVersionName,
            boolean isPrerelease,
            boolean isDraft,
            @Nullable String promoImageUrl,
            @Nullable String commitSha,
            @Nullable String publishedAt
    ) {
        this.tagName = tagName;
        this.releaseName = releaseName;
        this.body = body;
        this.htmlUrl = htmlUrl;
        this.assetName = assetName;
        this.downloadUrl = downloadUrl;
        this.contentType = contentType;
        this.assetSize = assetSize;
        this.expectedSha256 = expectedSha256;
        this.remoteVersionCode = remoteVersionCode;
        this.remoteVersionName = remoteVersionName;
        this.isPrerelease = isPrerelease;
        this.isDraft = isDraft;
        this.promoImageUrl = promoImageUrl;
        this.commitSha = commitSha;
        this.publishedAt = publishedAt;
    }
}
