package com.example.studentology;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.util.UserSessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AdminDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private BottomNavigationView bottomNavAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_admin_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminDashboardContainer), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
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
        bottomNavAdmin = findViewById(R.id.bottomNavAdmin);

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

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        if (bottomNavAdmin == null) return;

        bottomNavAdmin.setSelectedItemId(R.id.nav_admin_home);
        bottomNavAdmin.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_admin_home) {
                return true;
            } else if (itemId == R.id.nav_admin_students) {
                Toast.makeText(AdminDashboardActivity.this, R.string.admin_manage_students, Toast.LENGTH_SHORT).show();
                return true;
            } else if (itemId == R.id.nav_admin_approvals) {
                Toast.makeText(AdminDashboardActivity.this, R.string.admin_course_approvals, Toast.LENGTH_SHORT).show();
                return true;
            } else if (itemId == R.id.nav_admin_profile) {
                Intent intent = new Intent(AdminDashboardActivity.this, ProfileActivity.class);
                startActivity(intent);
                return true;
            }
            return false;
        });
    }

    private void navigateToLogin() {
        Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
