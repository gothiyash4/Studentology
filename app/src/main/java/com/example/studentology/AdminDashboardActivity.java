package com.example.studentology;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.util.UserSessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AdminDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_admin_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminDashboardScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            navigateToLogin();
            return;
        }

        TextView tvWelcomeAdmin = findViewById(R.id.tvWelcomeAdmin);
        TextView tvAdminEmail = findViewById(R.id.tvAdminEmail);
        MaterialButton btnLogoutAdmin = findViewById(R.id.btnLogoutAdmin);
        View cardAdminInfo = findViewById(R.id.cardAdminInfo);
        View cardAdminProfile = findViewById(R.id.cardAdminProfile);

        String displayName = currentUser.getDisplayName();
        if (TextUtils.isEmpty(displayName)) {
            displayName = "Admin";
        }
        tvWelcomeAdmin.setText(getString(R.string.welcome_user, displayName));
        tvAdminEmail.setText(getString(R.string.user_email_label, currentUser.getEmail()));

        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, ProfileActivity.class);
            startActivity(intent);
        };

        if (cardAdminInfo != null) cardAdminInfo.setOnClickListener(openProfileListener);
        if (cardAdminProfile != null) cardAdminProfile.setOnClickListener(openProfileListener);

        btnLogoutAdmin.setOnClickListener(v -> {
            mAuth.signOut();
            UserSessionManager.clearSession(AdminDashboardActivity.this);
            navigateToLogin();
        });
    }

    private void navigateToLogin() {
        Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
