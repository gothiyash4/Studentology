package com.example.studentology;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.util.UserSessionManager;
import com.example.studentology.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class ProfileActivity extends AppCompatActivity {

    private ShapeableImageView ivProfilePic;
    private MaterialButton btnChangePhoto, btnSaveProfile;
    private TextInputLayout tilProfileName, tilProfileEmail;
    private TextInputEditText etProfileName, etProfileEmail;
    private TextView tvProfileRole, tvProfileUid;
    private ProgressBar progressBarProfile;

    private FirebaseAuth mAuth;
    private FirebaseFirestore mFirestore;
    private FirebaseStorage mStorage;
    private FirebaseUser currentUser;

    private Uri selectedImageUri = null;
    private String base64ImageString = null;
    private ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profileScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
        mStorage = FirebaseStorage.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            finish();
            return;
        }

        initViews();
        setupImagePicker();
        loadProfileData();
        setupListeners();
    }

    private void initViews() {
        ivProfilePic = findViewById(R.id.ivProfilePic);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);

        tilProfileName = findViewById(R.id.tilProfileName);
        tilProfileEmail = findViewById(R.id.tilProfileEmail);
        etProfileName = findViewById(R.id.etProfileName);
        etProfileEmail = findViewById(R.id.etProfileEmail);

        tvProfileRole = findViewById(R.id.tvProfileRole);
        tvProfileUid = findViewById(R.id.tvProfileUid);
        progressBarProfile = findViewById(R.id.progressBarProfile);

        ValidationUtils.setupErrorClearingOnTyping(tilProfileName);
        ValidationUtils.setupErrorClearingOnTyping(tilProfileEmail);
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        ivProfilePic.setImageURI(uri);
                        Executors.newSingleThreadExecutor().execute(() -> {
                            base64ImageString = convertUriToBase64(uri);
                        });
                    }
                }
        );
    }

    private void loadProfileData() {
        String displayName = currentUser.getDisplayName();
        if (TextUtils.isEmpty(displayName)) {
            displayName = "";
        }
        etProfileName.setText(displayName);
        etProfileEmail.setText(currentUser.getEmail());

        String role = UserSessionManager.getUserRole(this);
        tvProfileRole.setText(getString(R.string.role_badge_student).replace("Student", role.toUpperCase()));
        tvProfileUid.setText(getString(R.string.user_uid_label, currentUser.getUid()));

        // Fetch user profile from Firestore
        mFirestore.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String email = documentSnapshot.getString("email");
                        String userRole = documentSnapshot.getString("role");
                        String profilePic = documentSnapshot.getString("profilePic");

                        if (!TextUtils.isEmpty(name)) {
                            etProfileName.setText(name);
                        }
                        if (!TextUtils.isEmpty(email)) {
                            etProfileEmail.setText(email);
                        }
                        if (!TextUtils.isEmpty(userRole)) {
                            tvProfileRole.setText(getString(R.string.role_badge_student).replace("Student", userRole.toUpperCase()));
                        }
                        if (!TextUtils.isEmpty(profilePic)) {
                            if (profilePic.startsWith("http://") || profilePic.startsWith("https://")) {
                                // Online photo URL
                                ivProfilePic.setImageURI(Uri.parse(profilePic));
                            } else {
                                // Base64 avatar image string
                                base64ImageString = profilePic;
                                Bitmap bitmap = decodeBase64ToBitmap(profilePic);
                                if (bitmap != null) {
                                    ivProfilePic.setImageBitmap(bitmap);
                                }
                            }
                        }
                    }
                });
    }

    private void setupListeners() {
        btnChangePhoto.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));

        btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String name = etProfileName.getText() != null ? etProfileName.getText().toString().trim() : "";
        String email = etProfileEmail.getText() != null ? etProfileEmail.getText().toString().trim() : "";

        boolean isValid = true;

        if (!ValidationUtils.isValidName(name)) {
            tilProfileName.setError(getString(R.string.error_invalid_name));
            isValid = false;
        }

        if (!ValidationUtils.isValidEmail(email)) {
            tilProfileEmail.setError(getString(R.string.error_invalid_email));
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        setLoading(true);

        if (selectedImageUri != null) {
            uploadImageToFirebaseStorage(name, email);
        } else {
            updateUserProfileData(name, email, base64ImageString);
        }
    }

    private void uploadImageToFirebaseStorage(String name, String email) {
        StorageReference storageRef = mStorage.getReference().child("profile_pics/" + currentUser.getUid() + ".jpg");

        storageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    updateUserProfileData(name, email, downloadUri.toString());
                }))
                .addOnFailureListener(e -> {
                    // Fallback to Base64 image storage if Firebase Storage bucket is offline
                    updateUserProfileData(name, email, base64ImageString);
                });
    }

    private void updateUserProfileData(String name, String email, String profilePicValue) {
        // Update Firebase Auth Display Name & Photo URL
        UserProfileChangeRequest.Builder profileUpdatesBuilder = new UserProfileChangeRequest.Builder()
                .setDisplayName(name);

        if (profilePicValue != null && (profilePicValue.startsWith("http://") || profilePicValue.startsWith("https://"))) {
            profileUpdatesBuilder.setPhotoUri(Uri.parse(profilePicValue));
        }

        currentUser.updateProfile(profileUpdatesBuilder.build())
                .addOnCompleteListener(task -> {
                    updateFirestoreProfile(name, email, profilePicValue);
                });
    }

    private void updateFirestoreProfile(String name, String email, String profilePicValue) {
        Map<String, Object> updateMap = new HashMap<>();
        updateMap.put("name", name);
        updateMap.put("email", email);
        if (profilePicValue != null) {
            updateMap.put("profilePic", profilePicValue);
        }
        updateMap.put("updatedAt", System.currentTimeMillis());

        mFirestore.collection("users")
                .document(currentUser.getUid())
                .update(updateMap)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(ProfileActivity.this, R.string.profile_updated_success, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    // Fallback to set if update document is missing
                    mFirestore.collection("users")
                            .document(currentUser.getUid())
                            .set(updateMap)
                            .addOnCompleteListener(setTask -> {
                                setLoading(false);
                                Toast.makeText(ProfileActivity.this, R.string.profile_updated_success, Toast.LENGTH_SHORT).show();
                                finish();
                            });
                });
    }

    private String convertUriToBase64(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (bitmap == null) return null;

            // Compress bitmap
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream);
            byte[] byteArray = outputStream.toByteArray();
            return Base64.encodeToString(byteArray, Base64.DEFAULT);
        } catch (Exception e) {
            return null;
        }
    }

    private Bitmap decodeBase64ToBitmap(String base64Str) {
        try {
            byte[] decodedBytes = Base64.decode(base64Str, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    private void setLoading(boolean isLoading) {
        if (btnSaveProfile == null || progressBarProfile == null) {
            return;
        }
        if (isLoading) {
            btnSaveProfile.setText("");
            btnSaveProfile.setEnabled(false);
            progressBarProfile.setVisibility(View.VISIBLE);
        } else {
            btnSaveProfile.setText(R.string.btn_save_profile);
            btnSaveProfile.setEnabled(true);
            progressBarProfile.setVisibility(View.GONE);
        }
    }
}
