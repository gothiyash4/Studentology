package com.example.studentology;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.util.BorrowHistoryLogger;
import com.google.android.material.button.MaterialButton;

public class BookDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_book_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bookDetailsScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String rawTitle = getIntent().getStringExtra("title");
        String rawAuthor = getIntent().getStringExtra("author");
        String rawCategory = getIntent().getStringExtra("category");
        String rawStatus = getIntent().getStringExtra("status");
        boolean isAvailable = getIntent().getBooleanExtra("isAvailable", true);
        String rawRating = getIntent().getStringExtra("rating");
        String rawDesc = getIntent().getStringExtra("description");

        final String title = rawTitle != null ? rawTitle : "Book Title";
        final String author = rawAuthor != null ? rawAuthor : "Unknown Author";
        final String category = rawCategory != null ? rawCategory : "General";
        final String status = rawStatus != null ? rawStatus : (isAvailable ? "Available in Library" : "Issued / Checked Out");
        final String rating = rawRating != null ? rawRating : "★ 4.7 / 5.0 (120 reviews)";
        final String description = rawDesc != null ? rawDesc : "Comprehensive academic reference book covering essential principles, advanced topics, and practical case studies in " + category + ". Highly recommended for coursework and research.";

        TextView tvDetailTitle = findViewById(R.id.tvDetailTitle);
        TextView tvDetailAuthor = findViewById(R.id.tvDetailAuthor);
        TextView tvDetailCategory = findViewById(R.id.tvDetailCategory);
        TextView tvDetailStatus = findViewById(R.id.tvDetailStatus);
        TextView tvDetailRating = findViewById(R.id.tvDetailRating);
        TextView tvDetailDescription = findViewById(R.id.tvDetailDescription);
        MaterialButton btnDetailBorrow = findViewById(R.id.btnDetailBorrow);

        tvDetailTitle.setText(title);
        tvDetailAuthor.setText("Author: " + author);
        tvDetailCategory.setText(category);
        tvDetailStatus.setText("Status: " + status);
        tvDetailRating.setText(rating);
        tvDetailDescription.setText(description);

        boolean[] availableState = new boolean[]{isAvailable};

        updateBorrowButtonState(btnDetailBorrow, tvDetailStatus, availableState[0]);

        btnDetailBorrow.setOnClickListener(v -> {
            boolean wasAvailable = availableState[0];
            availableState[0] = !availableState[0];
            String newStatus = availableState[0] ? "Available in Library" : "Issued / Checked Out";
            tvDetailStatus.setText("Status: " + newStatus);
            updateBorrowButtonState(btnDetailBorrow, tvDetailStatus, availableState[0]);

            BorrowHistoryLogger.logAction(this, title, wasAvailable);

            String msg = availableState[0] ? "Successfully returned: " + title : "Successfully borrowed: " + title;
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });
    }

    private void updateBorrowButtonState(MaterialButton button, TextView statusView, boolean isAvailable) {
        button.setText(isAvailable ? "Borrow Book" : "Return Book");
        if (isAvailable) {
            button.setBackgroundColor(getResources().getColor(R.color.primary_blue_light));
            statusView.setTextColor(getResources().getColor(R.color.secondary_teal));
        } else {
            button.setBackgroundColor(getResources().getColor(R.color.admin_badge_text));
            statusView.setTextColor(getResources().getColor(R.color.admin_badge_text));
        }
    }
}
