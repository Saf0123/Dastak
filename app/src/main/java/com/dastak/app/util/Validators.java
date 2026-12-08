package com.dastak.app.util;

import android.util.Patterns;

public final class Validators {
    private Validators() { }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    /** At least 8 characters (the Register screen says so). */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 8;
    }
}
