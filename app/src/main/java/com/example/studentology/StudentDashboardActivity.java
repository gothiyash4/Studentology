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

public class StudentDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private BottomNavigationView bottomNavStudent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_student_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.studentDashboardContainer), (v, insets) -> {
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

        TextView tvWelcomeStudent = findViewById(R.id.tvWelcomeStudent);
        TextView tvStudentEmail = findViewById(R.id.tvStudentEmail);
        MaterialButton btnLogoutStudent = findViewById(R.id.btnLogoutStudent);

        View cardStudentInfo = findViewById(R.id.cardStudentInfo);
        View cardMyCourses = findViewById(R.id.cardMyCourses);
        View cardAttendance = findViewById(R.id.cardAttendance);
        View cardGrades = findViewById(R.id.cardGrades);
        View cardStudentProfile = findViewById(R.id.cardStudentProfile);
        bottomNavStudent = findViewById(R.id.bottomNavStudent);

        String rawName = currentUser.getDisplayName();
        final String displayName = TextUtils.isEmpty(rawName) ? "Student" : rawName;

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
        tvWelcomeStudent.setText(timeGreeting);
        tvStudentEmail.setText(getString(R.string.user_email_label, currentUser.getEmail()));

        View eventItem1 = findViewById(R.id.eventItem1);
        View eventItem2 = findViewById(R.id.eventItem2);
        View eventItem3 = findViewById(R.id.eventItem3);

        if (eventItem1 != null) {
            eventItem1.setOnClickListener(v -> Toast.makeText(this, "Event: Midterm Examination Week (Oct 25-29)", Toast.LENGTH_SHORT).show());
        }
        if (eventItem2 != null) {
            eventItem2.setOnClickListener(v -> Toast.makeText(this, "Event: Campus Tech Symposium (Nov 05)", Toast.LENGTH_SHORT).show());
        }
        if (eventItem3 != null) {
            eventItem3.setOnClickListener(v -> Toast.makeText(this, "Event: Course Registration Deadline (Nov 15)", Toast.LENGTH_SHORT).show());
        }

        View.OnClickListener openProfileListener = v -> {
            Intent intent = new Intent(StudentDashboardActivity.this, ProfileActivity.class);
            startActivity(intent);
        };

        if (cardStudentInfo != null) cardStudentInfo.setOnClickListener(openProfileListener);
        if (cardStudentProfile != null) cardStudentProfile.setOnClickListener(openProfileListener);

        if (cardMyCourses != null) {
            cardMyCourses.setOnClickListener(v -> {
                Intent intent = new Intent(StudentDashboardActivity.this, CoursesActivity.class);
                startActivity(intent);
            });
        }

        if (cardAttendance != null) {
            cardAttendance.setOnClickListener(v -> {
                Toast.makeText(StudentDashboardActivity.this, "Attendance: 92% (Good Standing)", Toast.LENGTH_SHORT).show();
            });
        }

        if (cardGrades != null) {
            cardGrades.setOnClickListener(v -> {
                Toast.makeText(StudentDashboardActivity.this, "Semester GPA: 3.8 / 4.0", Toast.LENGTH_SHORT).show();
            });
        }

        btnLogoutStudent.setOnClickListener(v -> {
            mAuth.signOut();
            UserSessionManager.clearSession(StudentDashboardActivity.this);
            navigateToLogin();
        });

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        if (bottomNavStudent == null) return;

        bottomNavStudent.setSelectedItemId(R.id.nav_student_home);
        bottomNavStudent.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_student_home) {
                return true;
            } else if (itemId == R.id.nav_student_courses) {
                Intent intent = new Intent(StudentDashboardActivity.this, CoursesActivity.class);
                startActivity(intent);
                return true;
            } else if (itemId == R.id.nav_student_grades) {
                Toast.makeText(StudentDashboardActivity.this, "GPA: 3.8 / 4.0", Toast.LENGTH_SHORT).show();
                return true;
            } else if (itemId == R.id.nav_student_profile) {
                Intent intent = new Intent(StudentDashboardActivity.this, ProfileActivity.class);
                startActivity(intent);
                return true;
            }
            return false;
        });
    }

    private void navigateToLogin() {
        Intent intent = new Intent(StudentDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
