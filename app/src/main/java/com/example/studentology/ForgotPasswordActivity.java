package com.example.studentology;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputLayout tilEmailForgot;
    private TextInputEditText etEmailForgot;
    private MaterialButton btnSendReset;
    private TextView tvBackToLogin;
    private ProgressBar progressBarForgot;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_forgot_password);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.forgotPasswordScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();

        initViews();
        setupListeners();
    }

    private void initViews() {
        tilEmailForgot = findViewById(R.id.tilEmailForgot);
        etEmailForgot = findViewById(R.id.etEmailForgot);
        btnSendReset = findViewById(R.id.btnSendReset);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
        progressBarForgot = findViewById(R.id.progressBarForgot);

        ValidationUtils.setupErrorClearingOnTyping(tilEmailForgot);
    }

    private void setupListeners() {
        btnSendReset.setOnClickListener(v -> sendResetEmail());

        tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void sendResetEmail() {
        String email = etEmailForgot.getText() != null ? etEmailForgot.getText().toString().trim() : "";

        if (!ValidationUtils.isValidEmail(email)) {
            tilEmailForgot.setError(getString(R.string.error_invalid_email));
            return;
        }

        setLoading(true);

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(ForgotPasswordActivity.this, R.string.reset_email_sent, Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        String errorMessage = task.getException() != null ?
                                task.getException().getMessage() : "Unknown error";
                        Toast.makeText(ForgotPasswordActivity.this,
                                getString(R.string.reset_email_failed, errorMessage),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            btnSendReset.setText("");
            btnSendReset.setEnabled(false);
            progressBarForgot.setVisibility(View.VISIBLE);
        } else {
            btnSendReset.setText(R.string.btn_send_reset);
            btnSendReset.setEnabled(true);
            progressBarForgot.setVisibility(View.GONE);
        }
    }
}
