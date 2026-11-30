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

public class StudentDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_student_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.studentDashboardScroll), (v, insets) -> {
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

        TextView tvWelcomeStudent = findViewById(R.id.tvWelcomeStudent);
        TextView tvStudentEmail = findViewById(R.id.tvStudentEmail);
        MaterialButton btnLogoutStudent = findViewById(R.id.btnLogoutStudent);
        View cardStudentInfo = findViewById(R.id.cardStudentInfo);
        View cardStudentProfile = findViewById(R.id.cardStudentProfile);

        String displayName = currentUser.getDisplayName();
        if (TextUtils.isEmpty(displayName)) {
            displayName = "Student";
        }
        tvWelcomeStudent.setText(getString(R.string.welcome_user, displayName));
        tvStudentEmail.setText(getString(R.string.user_email_label, currentUser.getEmail()));

        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(StudentDashboardActivity.this, ProfileActivity.class);
            startActivity(intent);
        };

        if (cardStudentInfo != null) cardStudentInfo.setOnClickListener(openProfileListener);
        if (cardStudentProfile != null) cardStudentProfile.setOnClickListener(openProfileListener);

        btnLogoutStudent.setOnClickListener(v -> {
            mAuth.signOut();
            UserSessionManager.clearSession(StudentDashboardActivity.this);
            navigateToLogin();
        });
    }

    private void navigateToLogin() {
        Intent intent = new Intent(StudentDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
