package com.example.studentology;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentology.model.UserRole;
import com.example.studentology.util.BorrowHistoryLogger;
import com.example.studentology.util.UserSessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BooksActivity extends AppCompatActivity {

    public static class Book {
        String documentId;
        String title;
        String author;
        String category;
        boolean isAvailable;
        String status;
        String rating;
        String description;

        Book(String documentId, String title, String author, String category, boolean isAvailable, String rating, String description) {
            this.documentId = documentId;
            this.title = title;
            this.author = author;
            this.category = category;
            this.isAvailable = isAvailable;
            this.status = isAvailable ? "Available in Library" : "Issued / Checked Out";
            this.rating = rating;
            this.description = description;
        }

        public void toggleBorrowStatus() {
            this.isAvailable = !this.isAvailable;
            this.status = this.isAvailable ? "Available in Library" : "Issued / Checked Out";
        }
    }

    private final List<Book> allBooks = new ArrayList<>();
    private LinearLayout containerBooksList;
    private TextInputEditText etSearchBooks;
    private ChipGroup chipGroupCategories;
    private MaterialButton btnAddBook;
    private FirebaseFirestore db;

    private String currentQuery = "";
    private String currentCategory = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_books);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.booksScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();

        containerBooksList = findViewById(R.id.containerBooksList);
        etSearchBooks = findViewById(R.id.etSearchBooks);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);
        btnAddBook = findViewById(R.id.btnAddBook);

        setupListeners();
        loadBooksFromFirestore();
    }

    private void loadBooksFromFirestore() {
        db.collection("books")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allBooks.clear();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            String title = doc.getString("title");
                            String author = doc.getString("author");
                            String category = doc.getString("category");
                            Boolean isAvail = doc.getBoolean("isAvailable");
                            boolean isAvailable = isAvail != null ? isAvail : true;
                            String rating = doc.getString("rating");
                            String description = doc.getString("description");

                            allBooks.add(new Book(doc.getId(), title, author, category, isAvailable, rating, description));
                        }
                    } else {
                        seedDefaultBooks();
                        return;
                    }
                    filterAndDisplayBooks();
                })
                .addOnFailureListener(e -> {
                    if (allBooks.isEmpty()) {
                        initializeLocalFallbackBooks();
                    }
                    filterAndDisplayBooks();
                });
    }

    private void seedDefaultBooks() {
        addBookToFirestore("Clean Code: A Handbook of Agile Software Craftsmanship", "Robert C. Martin", "Software", true, "★ 4.9 / 5.0 (310 reviews)", "Even bad code can function. But if code isn't clean, it can bring a development organization to its knees.");
        addBookToFirestore("Database System Concepts", "Abraham Silberschatz, Henry F. Korth", "Database", false, "★ 4.6 / 5.0 (195 reviews)", "Database System Concepts by Silberschatz, Korth and Sudarshan is one of the foundational texts on database management systems.");
        addBookToFirestore("Artificial Intelligence: A Modern Approach", "Stuart Russell and Peter Norvig", "AI & ML", true, "★ 4.8 / 5.0 (420 reviews)", "The authoritative, most widely used AI textbook in the world.");
        addBookToFirestore("Android Programming: The Big Nerd Ranch Guide", "Bill Phillips, Chris Stewart", "Mobile Dev", true, "★ 4.7 / 5.0 (250 reviews)", "Android Programming: The Big Nerd Ranch Guide is an introductory guide for Android developers.");
    }

    private void addBookToFirestore(String title, String author, String category, boolean isAvailable, String rating, String description) {
        Map<String, Object> bookMap = new HashMap<>();
        bookMap.put("title", title);
        bookMap.put("author", author);
        bookMap.put("category", category);
        bookMap.put("isAvailable", isAvailable);
        bookMap.put("status", isAvailable ? "Available in Library" : "Issued / Checked Out");
        bookMap.put("rating", rating != null ? rating : "★ 4.5 / 5.0 (1 review)");
        bookMap.put("description", description != null ? description : "Academic reference book.");
        bookMap.put("timestamp", FieldValue.serverTimestamp());

        db.collection("books").add(bookMap)
                .addOnSuccessListener(docRef -> loadBooksFromFirestore());
    }

    private void initializeLocalFallbackBooks() {
        allBooks.add(new Book("local-1", "Clean Code: A Handbook of Agile Software Craftsmanship", "Robert C. Martin", "Software", true, "★ 4.9 / 5.0 (310 reviews)", "Fallback local description."));
        allBooks.add(new Book("local-2", "Database System Concepts", "Abraham Silberschatz, Henry F. Korth", "Database", false, "★ 4.6 / 5.0 (195 reviews)", "Fallback local description."));
    }

    private void updateBookStatusInFirestore(Book book) {
        if (book.documentId != null && !book.documentId.startsWith("local-")) {
            db.collection("books").document(book.documentId)
                    .update("isAvailable", book.isAvailable, "status", book.status);
        }
    }

    private void setupListeners() {
        etSearchBooks.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().trim() : "";
                filterAndDisplayBooks();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        chipGroupCategories.setOnCheckedChangeListener((group, checkedId) -> {
            Chip chip = group.findViewById(checkedId);
            if (chip != null) {
                currentCategory = chip.getText().toString();
                filterAndDisplayBooks();
            }
        });

        if (btnAddBook != null) {
            String role = UserSessionManager.getUserRole(this);
            boolean isAdmin = UserRole.ADMIN.equalsIgnoreCase(role);
            if (isAdmin) {
                btnAddBook.setVisibility(View.VISIBLE);
                btnAddBook.setOnClickListener(v -> showAddBookDialog());
            } else {
                btnAddBook.setVisibility(View.GONE);
            }
        }
    }

    private void showAddBookDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Book");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Book Title");
        layout.addView(etTitle);

        final EditText etAuthor = new EditText(this);
        etAuthor.setHint("Author Name");
        layout.addView(etAuthor);

        final EditText etCategory = new EditText(this);
        etCategory.setHint("Category (Software, Database, AI & ML, Mobile Dev)");
        layout.addView(etCategory);

        builder.setView(layout);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            String author = etAuthor.getText().toString().trim();
            String rawCategory = etCategory.getText().toString().trim();
            String category = TextUtils.isEmpty(rawCategory) ? "Software" : rawCategory;

            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(author)) {
                Toast.makeText(this, "Title and Author cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            addBookToFirestore(title, author, category, true, "★ 4.5 / 5.0 (1 review)", "Newly added academic reference text for " + category + ".");
            Toast.makeText(this, "Book added to Firestore successfully!", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void filterAndDisplayBooks() {
        if (containerBooksList == null) return;
        containerBooksList.removeAllViews();

        List<Book> filteredList = new ArrayList<>();
        for (Book book : allBooks) {
            boolean matchesCategory = currentCategory.equals("All") || book.category.equalsIgnoreCase(currentCategory);
            boolean matchesQuery = TextUtils.isEmpty(currentQuery) ||
                    book.title.toLowerCase().contains(currentQuery.toLowerCase()) ||
                    book.author.toLowerCase().contains(currentQuery.toLowerCase()) ||
                    book.category.toLowerCase().contains(currentQuery.toLowerCase());

            if (matchesCategory && matchesQuery) {
                filteredList.add(book);
            }
        }

        if (filteredList.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No books found matching your criteria.");
            tvEmpty.setTextColor(getResources().getColor(R.color.text_secondary));
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(0, 40, 0, 40);
            containerBooksList.addView(tvEmpty);
            return;
        }

        for (Book book : filteredList) {
            MaterialCardView cardView = createBookCard(book);
            containerBooksList.addView(cardView);
        }
    }

    private MaterialCardView createBookCard(Book book) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 16);
        card.setLayoutParams(cardParams);
        card.setRadius(16 * getResources().getDisplayMetrics().density);
        card.setCardElevation(3 * getResources().getDisplayMetrics().density);
        card.setCardBackgroundColor(getResources().getColor(R.color.surface_card));
        card.setStrokeWidth(0);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        inner.setPadding(padding, padding, padding, padding);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvTitle.setLayoutParams(titleParams);
        tvTitle.setText(book.title);
        tvTitle.setTextColor(getResources().getColor(R.color.text_primary));
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(tvTitle);

        TextView tvCategoryBadge = new TextView(this);
        tvCategoryBadge.setText(book.category);
        tvCategoryBadge.setTextSize(11);
        tvCategoryBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCategoryBadge.setPadding(
                (int) (10 * getResources().getDisplayMetrics().density),
                (int) (4 * getResources().getDisplayMetrics().density),
                (int) (10 * getResources().getDisplayMetrics().density),
                (int) (4 * getResources().getDisplayMetrics().density)
        );
        boolean isSoftwareOrAi = book.category.equalsIgnoreCase("Software") || book.category.equalsIgnoreCase("AI & ML") || book.category.equalsIgnoreCase("Mobile Dev");
        tvCategoryBadge.setBackgroundColor(getResources().getColor(isSoftwareOrAi ? R.color.student_badge_bg : R.color.admin_badge_bg));
        tvCategoryBadge.setTextColor(getResources().getColor(isSoftwareOrAi ? R.color.student_badge_text : R.color.admin_badge_text));
        header.addView(tvCategoryBadge);

        inner.addView(header);

        TextView tvAuthor = new TextView(this);
        tvAuthor.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvAuthor.setText("Author: " + book.author);
        tvAuthor.setTextColor(getResources().getColor(R.color.text_secondary));
        tvAuthor.setTextSize(13);
        tvAuthor.setPadding(0, (int) (6 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvAuthor);

        TextView tvRating = new TextView(this);
        tvRating.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvRating.setText(book.rating);
        tvRating.setTextSize(12);
        tvRating.setTextColor(getResources().getColor(R.color.text_primary));
        tvRating.setPadding(0, (int) (2 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvRating);

        TextView tvStatus = new TextView(this);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvStatus.setText("Status: " + book.status);
        tvStatus.setTextSize(12);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(getResources().getColor(book.isAvailable ? R.color.secondary_teal : R.color.admin_badge_text));
        tvStatus.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvStatus);

        // Action Button for Borrow / Return
        MaterialButton btnAction = new MaterialButton(this);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        btnAction.setLayoutParams(btnParams);
        btnAction.setText(book.isAvailable ? "Borrow Book" : "Return Book");
        btnAction.setTextSize(12);
        btnAction.setCornerRadius(10 * (int) getResources().getDisplayMetrics().density);

        if (book.isAvailable) {
            btnAction.setBackgroundColor(getResources().getColor(R.color.primary_blue_light));
        } else {
            btnAction.setBackgroundColor(getResources().getColor(R.color.admin_badge_text));
        }

        btnAction.setOnClickListener(v -> {
            boolean wasAvailable = book.isAvailable;
            book.toggleBorrowStatus();
            updateBookStatusInFirestore(book);
            BorrowHistoryLogger.logAction(this, book.title, wasAvailable);
            String msg = wasAvailable ? "Successfully borrowed: " + book.title : "Successfully returned: " + book.title;
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            filterAndDisplayBooks();
        });

        inner.addView(btnAction);

        // Clicking card opens BookDetailsActivity
        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookDetailsActivity.class);
            intent.putExtra("documentId", book.documentId);
            intent.putExtra("title", book.title);
            intent.putExtra("author", book.author);
            intent.putExtra("category", book.category);
            intent.putExtra("status", book.status);
            intent.putExtra("isAvailable", book.isAvailable);
            intent.putExtra("rating", book.rating);
            intent.putExtra("description", book.description);
            startActivity(intent);
        });

        card.addView(inner);
        return card;
    }
}
