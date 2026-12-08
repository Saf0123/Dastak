package com.dastak.app.util;

import android.app.Activity;
import android.content.Intent;

import com.dastak.app.model.Administrator;
import com.dastak.app.model.User;
import com.dastak.app.ui.AdminDashboardActivity;
import com.dastak.app.ui.MainActivity;
import com.dastak.app.ui.VerificationMethodActivity;

/**
 * Decides which screen opens next. Administrators go to the Admin Dashboard, students go to Home.
 * A student who has just registered is first offered the verification screen.
 */
public final class AuthRouter {
    private AuthRouter() { }

    public static void openHomeFor(Activity from, User user) {
        Class<?> target = user instanceof Administrator ? AdminDashboardActivity.class : MainActivity.class;
        start(from, target);
    }

    /** Student Home (used by "Skip for now" and "Go to home"). */
    public static void openStudentHome(Activity from) {
        start(from, MainActivity.class);
    }

    /** Right after registration. */
    public static void openAfterRegister(Activity from) {
        Intent intent = new Intent(from, VerificationMethodActivity.class);
        intent.putExtra(VerificationMethodActivity.EXTRA_FIRST_TIME, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }

    private static void start(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
