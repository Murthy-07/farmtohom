package com.example.farmtohome;

import android.content.Context;

import com.cloudinary.android.MediaManager;

import java.util.HashMap;
import java.util.Map;

import androidx.annotation.Nullable;

/**
 * Initializes Cloudinary {@link MediaManager} once per process to avoid duplicate init crashes.
 */
public final class CloudinaryHelper {

    private static final Object LOCK = new Object();
    private static volatile boolean initialized;

    private CloudinaryHelper() {
    }

    public static void ensureInitialized(Context context) {
        if (initialized) {
            return;
        }
        synchronized (LOCK) {
            if (initialized) {
                return;
            }
            Context app = context.getApplicationContext();
            try {
                Map<String, Object> config = new HashMap<>();
                config.put("cloud_name", "dngbif6er");
                config.put("api_key", "238426964412225");
                config.put("api_secret", "KrEKi3kZjguQizQYSORLhtqsFKs");
                MediaManager.init(app, config);
            } catch (IllegalStateException alreadyInitialized) {
                // MediaManager was already initialized in this process
            }
            initialized = true;
        }
    }

    @SuppressWarnings("rawtypes")
    @Nullable
    public static String secureUrlFromResult(@Nullable Map resultData) {
        if (resultData == null) {
            return null;
        }
        Object secure = resultData.get("secure_url");
        if (secure != null) {
            String s = secure.toString();
            if (!s.isEmpty()) {
                return s;
            }
        }
        Object url = resultData.get("url");
        return url != null ? url.toString() : null;
    }
}
