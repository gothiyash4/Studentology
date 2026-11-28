package com.example.studentology;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.model.UserRole;
import com.example.studentology.util.UserSessionManager;
import com.example.studentology.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilName, tilEmailRegister, tilPasswordRegister, tilConfirmPassword;
    private TextInputEditText etName, etEmailRegister, etPasswordRegister, etConfirmPassword;
    private RadioGroup rgRole;
    private RadioButton rbStudent, rbAdmin;
    private MaterialButton btnRegister;
    private TextView tvLoginLink;
    private ProgressBar progressBarRegister;

    private FirebaseAuth mAuth;
    private FirebaseFirestore mFirestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.registerScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();
    }

    private void initViews() {
        tilName = findViewById(R.id.tilName);
        tilEmailRegister = findViewById(R.id.tilEmailRegister);
        tilPasswordRegister = findViewById(R.id.tilPasswordRegister);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);

        etName = findViewById(R.id.etName);
        etEmailRegister = findViewById(R.id.etEmailRegister);
        etPasswordRegister = findViewById(R.id.etPasswordRegister);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        rgRole = findViewById(R.id.rgRole);
        rbStudent = findViewById(R.id.rbStudent);
        rbAdmin = findViewById(R.id.rbAdmin);

        btnRegister = findViewById(R.id.btnRegister);
        tvLoginLink = findViewById(R.id.tvLoginLink);
        progressBarRegister = findViewById(R.id.progressBarRegister);

        ValidationUtils.setupErrorClearingOnTyping(tilName);
        ValidationUtils.setupErrorClearingOnTyping(tilEmailRegister);
        ValidationUtils.setupErrorClearingOnTyping(tilPasswordRegister);
        ValidationUtils.setupErrorClearingOnTyping(tilConfirmPassword);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> registerUser());

        tvLoginLink.setOnClickListener(v -> finish());
    }

    private void registerUser() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmailRegister.getText() != null ? etEmailRegister.getText().toString().trim() : "";
        String password = etPasswordRegister.getText() != null ? etPasswordRegister.getText().toString().trim() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";
        String selectedRole = rbAdmin.isChecked() ? UserRole.ADMIN : UserRole.STUDENT;

        boolean isValid = true;

        if (!ValidationUtils.isValidName(name)) {
            tilName.setError(getString(R.string.error_invalid_name));
            isValid = false;
        }

        if (!ValidationUtils.isValidEmail(email)) {
            tilEmailRegister.setError(getString(R.string.error_invalid_email));
            isValid = false;
        }

        if (!ValidationUtils.isValidPassword(password)) {
            tilPasswordRegister.setError(getString(R.string.error_invalid_password));
            isValid = false;
        }

        if (!ValidationUtils.doPasswordsMatch(password, confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                    .setDisplayName(name)
                                    .build();
                            user.updateProfile(profileUpdates);

                            saveUserToFirestore(user.getUid(), name, email, selectedRole);
                        } else {
                            setLoading(false);
                            navigateToDashboard(selectedRole);
                        }
                    } else {
                        setLoading(false);
                        Exception exception = task.getException();
                        handleRegistrationError(exception);
                    }
                });
    }

    private void handleRegistrationError(Exception exception) {
        String errorMsg = exception != null ? exception.getMessage() : "Unknown error";

        if (exception instanceof FirebaseAuthUserCollisionException) {
            tilEmailRegister.setError("This email address is already registered.");
        } else if (exception instanceof FirebaseAuthWeakPasswordException) {
            tilPasswordRegister.setError("Password is too weak. Please use at least 6 characters.");
        } else if (errorMsg != null && (errorMsg.contains("disabled") || errorMsg.contains("CONFIGURATION_NOT_FOUND") || errorMsg.contains("OPERATOR_NOT_ALLOWED"))) {
            new AlertDialog.Builder(this)
                    .setTitle("Enable Email/Password in Firebase")
                    .setMessage("Email/Password Authentication is disabled in your Firebase Console.\n\nPlease go to Firebase Console -> Authentication -> Sign-in method, enable Email/Password, and click Save.")
                    .setPositiveButton("OK", null)
                    .show();
        } else {
            Toast.makeText(RegisterActivity.this,
                    getString(R.string.registration_failed, errorMsg),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void saveUserToFirestore(String uid, String name, String email, String role) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("uid", uid);
        userData.put("name", name);
        userData.put("email", email);
        userData.put("role", role);
        userData.put("createdAt", System.currentTimeMillis());

        UserSessionManager.saveUserRole(RegisterActivity.this, role);

        mFirestore.collection("users")
                .document(uid)
                .set(userData)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(RegisterActivity.this, R.string.registration_successful, Toast.LENGTH_SHORT).show();
                    navigateToDashboard(role);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(RegisterActivity.this, R.string.registration_successful, Toast.LENGTH_SHORT).show();
                    navigateToDashboard(role);
                });
    }

    private void setLoading(boolean isLoading) {
        if (btnRegister == null || progressBarRegister == null) {
            return;
        }
        if (isLoading) {
            btnRegister.setText("");
            btnRegister.setEnabled(false);
            progressBarRegister.setVisibility(View.VISIBLE);
        } else {
            btnRegister.setText(R.string.btn_register);
            btnRegister.setEnabled(true);
            progressBarRegister.setVisibility(View.GONE);
        }
    }

    private void navigateToDashboard(String role) {
        Intent intent;
        if (UserRole.ADMIN.equalsIgnoreCase(role)) {
            intent = new Intent(RegisterActivity.this, AdminDashboardActivity.class);
        } else {
            intent = new Intent(RegisterActivity.this, StudentDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
