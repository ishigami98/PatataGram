package org.telegram.messenger.patatagram.glass;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Perfiles visuales configurables para PatataGlassEngine.
 */
public enum PatataGlassProfile {
    FULL("full"),
    FROST("frost"),
    TINT("tint");

    public final String storageKey;

    PatataGlassProfile(@NonNull String storageKey) {
        this.storageKey = storageKey;
    }

    @NonNull
    public static PatataGlassProfile fromStorageKey(@Nullable String key, @NonNull PatataGlassProfile fallback) {
        if (key == null) {
            return fallback;
        }
        final String normalized = key.trim().toLowerCase(Locale.US);
        for (PatataGlassProfile profile : values()) {
            if (profile.storageKey.equals(normalized)) {
                return profile;
            }
        }
        return fallback;
    }
}
