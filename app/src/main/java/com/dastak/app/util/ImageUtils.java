package com.dastak.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;

import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Shrinks a photo so it fits inside a Firestore document (call from a background thread). */
public final class ImageUtils {
    private static final int MAX_SIDE = 1280;

    private ImageUtils() { }

    public static byte[] compressToJpeg(Context context, Uri uri, int maxBytes) throws IOException {
        // 1. read the size only, then decode a smaller copy to save memory
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("Could not read the image.");

        // 2. fix the rotation that phone cameras store separately
        int degrees = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;
        } catch (IOException e) {
            Log.w("Dastak", "Failed to read EXIF orientation", e);
        }
        if (degrees != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }

        // 3. limit the longest side
        bitmap = scaleToMaxSide(bitmap, MAX_SIDE);

        // 4. lower the quality (then the size) until it is small enough
        int quality = 85;
        while (true) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
            byte[] bytes = out.toByteArray();
            if (bytes.length <= maxBytes) return bytes;
            if (quality > 45) {
                quality -= 10;
            } else {
                if (Math.min(bitmap.getWidth(), bitmap.getHeight()) < 500) return bytes;
                bitmap = Bitmap.createScaledBitmap(bitmap, (int) (bitmap.getWidth() * 0.8f),
                        (int) (bitmap.getHeight() * 0.8f), true);
            }
        }
    }

    private static Bitmap scaleToMaxSide(Bitmap bitmap, int maxSide) {
        int longest = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longest <= maxSide) return bitmap;
        float ratio = (float) maxSide / longest;
        return Bitmap.createScaledBitmap(bitmap, Math.round(bitmap.getWidth() * ratio),
                Math.round(bitmap.getHeight() * ratio), true);
    }

    public static String toBase64(byte[] bytes) { return Base64.encodeToString(bytes, Base64.NO_WRAP); }

    public static Bitmap toBitmap(byte[] bytes) { return BitmapFactory.decodeByteArray(bytes, 0, bytes.length); }
}
