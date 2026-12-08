package com.dastak.app.util;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class UiUtils {
    private UiUtils() { }

    /** Keeps content clear of the status bar, navigation bar and keyboard (edge-to-edge screens). */
    public static void applyInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    public static void hideKeyboard(Activity activity) {
        View view = activity.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static void toast(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show();
    }

    /** Trimmed text of an input, never null. */
    public static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    /**
     * For screens with a coloured header: the header extends behind the status bar
     * (its top padding grows by the status bar height) and the rest keeps normal insets.
     */
    public static void applyInsetsWithHeader(View root, final View header) {
        final int headerTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            header.setPadding(header.getPaddingLeft(), headerTop + bars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** "Hamza Ali" -> "HA". */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(Locale.getDefault());
    }

    /** 14:05 */
    public static String clock(long millis) {
        if (millis <= 0) return "";
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    /** Time today, weekday this week, otherwise dd/MM. Used in the chat list. */
    public static String listTime(long millis) {
        if (millis <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);
        boolean sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        if (sameDay) return clock(millis);
        long days = (now.getTimeInMillis() - millis) / (24L * 60 * 60 * 1000);
        if (days < 7) {
            return new SimpleDateFormat("EEE", Locale.getDefault()).format(new Date(millis));
        }
        return new SimpleDateFormat("dd/MM", Locale.getDefault()).format(new Date(millis));
    }

    /** True when both times fall on the same calendar day. */
    public static boolean sameDay(long a, long b) {
        Calendar x = Calendar.getInstance();
        Calendar y = Calendar.getInstance();
        x.setTimeInMillis(a);
        y.setTimeInMillis(b);
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR)
                && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR);
    }

    /** "Today", "Yesterday", otherwise "12 Nov 2026". Used for the date chip in chat. */
    public static String dayLabel(long millis) {
        long now = System.currentTimeMillis();
        if (sameDay(millis, now)) return "Today";
        if (sameDay(millis, now - 24L * 60 * 60 * 1000)) return "Yesterday";
        return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    /** Relative age like "Just now", "3 hours ago", "2 days ago". */
    public static String timeAgo(Date date) {
        if (date == null) return "";
        long diff = Math.max(0L, System.currentTimeMillis() - date.getTime());
        long mins = diff / 60000L;
        if (mins < 1) return "Just now";
        if (mins < 60) return mins + (mins == 1 ? " min ago" : " mins ago");
        long hours = mins / 60L;
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24L;
        if (days < 7) return days + (days == 1 ? " day ago" : " days ago");
        long weeks = days / 7L;
        if (weeks < 5) return weeks + (weeks == 1 ? " week ago" : " weeks ago");
        return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(date);
    }

    /** Formats a review date as "Oct 2026". */
    public static String monthYear(Date date) {
        if (date == null) return "";
        return new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(date);
    }
}
