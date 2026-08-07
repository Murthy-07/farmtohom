package com.example.farmtohome;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

/**
 * Loads product imagery with Glide (remote URLs and local content URIs).
 */
public final class ImageLoader {

    private ImageLoader() {
    }

    public static void loadProduct(Context context, String url, ImageView target) {
        if (context == null || target == null) {
            return;
        }
        try {
            if (url != null && !url.isEmpty()) {
                Glide.with(context)
                        .load(url)
                        .transition(DrawableTransitionOptions.withCrossFade(220))
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .placeholder(R.drawable.bg_image_placeholder)
                        .error(R.drawable.ic_image_error)
                        .fallback(R.drawable.bg_image_placeholder)
                        .into(target);
            } else {
                target.setImageResource(R.drawable.bg_image_placeholder);
            }
        } catch (Exception e) {
            target.setImageResource(R.drawable.ic_image_error);
        }
    }

    public static void loadProductHero(Context context, String url, ImageView target) {
        if (context == null || target == null) {
            return;
        }
        try {
            if (url != null && !url.isEmpty()) {
                Glide.with(context)
                        .load(url)
                        .transition(DrawableTransitionOptions.withCrossFade(260))
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .fitCenter()
                        .placeholder(R.drawable.bg_image_placeholder)
                        .error(R.drawable.ic_image_error)
                        .into(target);
            } else {
                target.setImageResource(R.drawable.bg_image_placeholder);
            }
        } catch (Exception e) {
            target.setImageResource(R.drawable.ic_image_error);
        }
    }

    public static void loadProduct(Context context, Uri uri, ImageView target) {
        if (context == null || target == null) {
            return;
        }
        try {
            if (uri != null) {
                Glide.with(context)
                        .load(uri)
                        .transition(DrawableTransitionOptions.withCrossFade(200))
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .placeholder(R.drawable.bg_image_placeholder)
                        .error(R.drawable.ic_image_error)
                        .into(target);
            } else {
                target.setImageResource(R.drawable.bg_image_placeholder);
            }
        } catch (Exception e) {
            target.setImageResource(R.drawable.ic_image_error);
        }
    }
}
