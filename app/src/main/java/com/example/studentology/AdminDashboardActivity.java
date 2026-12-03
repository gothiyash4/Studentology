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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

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
        View cardManageStudents = findViewById(R.id.cardManageStudents);
        View cardSystemReports = findViewById(R.id.cardSystemReports);
        View cardCourseApprovals = findViewById(R.id.cardCourseApprovals);
        View cardAdminProfile = findViewById(R.id.cardAdminProfile);
        bottomNavAdmin = findViewById(R.id.bottomNavAdmin);

        String rawName = currentUser.getDisplayName();
        final String displayName = TextUtils.isEmpty(rawName) ? "Admin" : rawName;

        java.util.Calendar calendar = java.util.Calendar.getInstance();
        int hour = calendar.get(java.util.Calendar.HOUR_OF_DAY);
        String timeGreeting;
        if (hour >= 5 && hour < 12) {
            timeGreeting = "Good morning, " + displayName + "!";
        } else if (hour >= 12 && hour < 17) {
            timeGreeting = "Good afternoon, " + displayName + "!";
        } else {
            timeGreeting = "Good evening, " + displayName + "!";
        }
        tvWelcomeAdmin.setText(timeGreeting);
        tvAdminEmail.setText(getString(R.string.user_email_label, currentUser.getEmail()));

        View adminEventItem1 = findViewById(R.id.adminEventItem1);
        View adminEventItem2 = findViewById(R.id.adminEventItem2);
        View adminEventItem3 = findViewById(R.id.adminEventItem3);

        if (adminEventItem1 != null) {
            adminEventItem1.setOnClickListener(v -> Toast.makeText(this, "Schedule: Midterm Examination Week (Oct 25-29)", Toast.LENGTH_SHORT).show());
        }
        if (adminEventItem2 != null) {
            adminEventItem2.setOnClickListener(v -> Toast.makeText(this, "Schedule: Campus Tech Symposium (Nov 05)", Toast.LENGTH_SHORT).show());
        }
        if (adminEventItem3 != null) {
            adminEventItem3.setOnClickListener(v -> Toast.makeText(this, "Schedule: Course Registration Deadline (Nov 15)", Toast.LENGTH_SHORT).show());
        }

        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, ProfileActivity.class);
            startActivity(intent);
        };

        View cardLibrary = findViewById(R.id.cardLibrary);
        if (cardLibrary != null) {
            cardLibrary.setOnClickListener(v -> {
                Intent intent = new Intent(AdminDashboardActivity.this, BooksActivity.class);
                startActivity(intent);
            });
        }

        View cardMarketplace = findViewById(R.id.cardMarketplace);
        if (cardMarketplace != null) {
            cardMarketplace.setOnClickListener(v -> {
                Intent intent = new Intent(AdminDashboardActivity.this, ListingsActivity.class);
                startActivity(intent);
            });
        }

        if (cardAdminInfo != null) cardAdminInfo.setOnClickListener(openProfileListener);
        if (cardAdminProfile != null) cardAdminProfile.setOnClickListener(openProfileListener);

        if (cardManageStudents != null) {
            cardManageStudents.setOnClickListener(v -> {
                Intent intent = new Intent(AdminDashboardActivity.this, ManageStudentsActivity.class);
                startActivity(intent);
            });
        }

        if (cardSystemReports != null) {
            cardSystemReports.setOnClickListener(v -> {
                Toast.makeText(AdminDashboardActivity.this, "System Status: 100% Operational", Toast.LENGTH_SHORT).show();
            });
        }

        if (cardCourseApprovals != null) {
            cardCourseApprovals.setOnClickListener(v -> {
                Intent intent = new Intent(AdminDashboardActivity.this, CoursesActivity.class);
                startActivity(intent);
            });
        }

        btnLogoutAdmin.setOnClickListener(v -> {
            mAuth.signOut();
            UserSessionManager.clearSession(AdminDashboardActivity.this);
            navigateToLogin();
        });

        setupBottomNavigation();
        loadUpcomingEventsFromFirestore();
    }

    private void loadUpcomingEventsFromFirestore() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("events")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .limit(3)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                    java.util.List<com.google.firebase.firestore.DocumentSnapshot> docs = queryDocumentSnapshots.getDocuments();
                    for (int i = 0; i < docs.size() && i < 3; i++) {
                        com.google.firebase.firestore.DocumentSnapshot doc = docs.get(i);
                        String title = doc.getString("title");
                        String date = doc.getString("date");
                        String location = doc.getString("location");

                        if (i == 0) {
                            TextView tvTitle = findViewById(R.id.adminTvEventTitle1);
                            TextView tvDate = findViewById(R.id.adminTvEventDate1);
                            TextView tvLoc = findViewById(R.id.adminTvEventLocation1);
                            if (tvTitle != null && title != null) tvTitle.setText(title);
                            if (tvDate != null && date != null) tvDate.setText(date);
                            if (tvLoc != null && location != null) tvLoc.setText(location);
                        } else if (i == 1) {
                            TextView tvTitle = findViewById(R.id.adminTvEventTitle2);
                            TextView tvDate = findViewById(R.id.adminTvEventDate2);
                            TextView tvLoc = findViewById(R.id.adminTvEventLocation2);
                            if (tvTitle != null && title != null) tvTitle.setText(title);
                            if (tvDate != null && date != null) tvDate.setText(date);
                            if (tvLoc != null && location != null) tvLoc.setText(location);
                        } else if (i == 2) {
                            TextView tvTitle = findViewById(R.id.adminTvEventTitle3);
                            TextView tvDate = findViewById(R.id.adminTvEventDate3);
                            TextView tvLoc = findViewById(R.id.adminTvEventLocation3);
                            if (tvTitle != null && title != null) tvTitle.setText(title);
                            if (tvDate != null && date != null) tvDate.setText(date);
                            if (tvLoc != null && location != null) tvLoc.setText(location);
                        }
                    }
                }
            })
            .addOnFailureListener(e -> {
                // Keep default local values if offline
            });
    }

    private void setupBottomNavigation() {
        if (bottomNavAdmin == null) return;

        bottomNavAdmin.setSelectedItemId(R.id.nav_admin_home);
        bottomNavAdmin.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_admin_home) {
                return true;
            } else if (itemId == R.id.nav_admin_students) {
                Intent intent = new Intent(AdminDashboardActivity.this, ManageStudentsActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_admin_approvals) {
                Intent intent = new Intent(AdminDashboardActivity.this, CoursesActivity.class);
                startActivity(intent);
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
