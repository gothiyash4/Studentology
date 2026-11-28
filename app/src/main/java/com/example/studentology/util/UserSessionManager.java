package com.example.studentology.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.studentology.model.UserRole;

public class UserSessionManager {

    private static final String PREF_NAME = "StudentologySession";
    private static final String KEY_USER_ROLE = "user_role";

    public static void saveUserRole(Context context, String role) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().putString(KEY_USER_ROLE, role).apply();
    }

    public static String getUserRole(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return pref.getString(KEY_USER_ROLE, UserRole.STUDENT);
    }

    public static void clearSession(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().clear().apply();
    }
}
