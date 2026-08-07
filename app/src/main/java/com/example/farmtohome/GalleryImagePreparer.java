package com.example.farmtohome;

import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Copies a gallery {@code content://} URI into app cache so Firebase Storage
 * {@code putFile} reads a stable file path (avoids "Object does not exist" / open failures).
 */
public final class GalleryImagePreparer {

    private GalleryImagePreparer() {
    }

    /**
     * @return a {@code file://} URI under the app cache directory
     */
    @NonNull
    public static Uri prepareForUpload(@NonNull Context context, @NonNull Uri sourceUri) throws IOException {
        String ext = guessExtension(context, sourceUri);
        File out = new File(context.getCacheDir(), "product_upload_" + System.currentTimeMillis() + ext);
        try (InputStream in = context.getContentResolver().openInputStream(sourceUri)) {
            if (in == null) {
                throw new IOException("Could not open image stream");
            }
            try (OutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    os.write(buf, 0, n);
                }
            }
        }
        return Uri.fromFile(out);
    }

    private static String guessExtension(@NonNull Context context, @NonNull Uri uri) {
        String type = context.getContentResolver().getType(uri);
        if (type != null) {
            if (type.contains("png")) {
                return ".png";
            }
            if (type.contains("webp")) {
                return ".webp";
            }
        }
        String path = uri.getLastPathSegment();
        if (path != null) {
            int dot = path.lastIndexOf('.');
            if (dot > 0 && dot < path.length() - 1) {
                return path.substring(dot);
            }
        }
        String ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString());
        if (ext != null && !ext.isEmpty()) {
            return "." + ext;
        }
        return ".jpg";
    }
}
