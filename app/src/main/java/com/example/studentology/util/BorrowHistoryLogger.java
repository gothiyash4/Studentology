package com.example.studentology.util;

import android.content.Context;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class BorrowHistoryLogger {

    public static void logAction(Context context, String bookTitle, boolean isBorrow) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String email = user != null && user.getEmail() != null ? user.getEmail() : "guest@studentology.com";
        String role = UserSessionManager.getUserRole(context);

        Map<String, Object> history = new HashMap<>();
        history.put("userEmail", email);
        history.put("userRole", role);
        history.put("bookTitle", bookTitle);
        history.put("action", isBorrow ? "Borrowed" : "Returned");
        history.put("timestamp", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("borrow_history")
                .add(history);
    }
}
