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
import com.example.studentology.util.UserSessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ListingsActivity extends AppCompatActivity {

    private static class Listing {
        String documentId;
        String title;
        String price;
        String condition;
        String imageUrl;
        String sellerEmail;

        Listing(String documentId, String title, String price, String condition, String imageUrl, String sellerEmail) {
            this.documentId = documentId;
            this.title = title;
            this.price = price;
            this.condition = condition;
            this.imageUrl = imageUrl;
            this.sellerEmail = sellerEmail;
        }
    }

    private final List<Listing> allListings = new ArrayList<>();
    private LinearLayout containerListings;
    private TextInputEditText etSearchListings;
    private ChipGroup chipGroupConditions;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private String currentQuery = "";
    private String currentCondition = "All Conditions";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_listings);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.listingsScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        containerListings = findViewById(R.id.containerListings);
        etSearchListings = findViewById(R.id.etSearchListings);
        chipGroupConditions = findViewById(R.id.chipGroupConditions);
        MaterialButton btnAddListing = findViewById(R.id.btnAddListing);
        String role = UserSessionManager.getUserRole(this);
        boolean isAdmin = UserRole.ADMIN.equalsIgnoreCase(role);
        if (btnAddListing != null) {
            if (isAdmin) {
                btnAddListing.setVisibility(View.VISIBLE);
                btnAddListing.setOnClickListener(v -> showAddListingDialog());
            } else {
                btnAddListing.setVisibility(View.GONE);
            }
        }
        setupListeners();

        loadListings();
    }

    private void setupListeners() {
        etSearchListings.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().trim() : "";
                filterAndDisplayListings();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        chipGroupConditions.setOnCheckedChangeListener((group, checkedId) -> {
            Chip chip = group.findViewById(checkedId);
            if (chip != null) {
                currentCondition = chip.getText().toString();
                filterAndDisplayListings();
            }
        });
    }

    private void showAddListingDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Post Campus Listing");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Item Title (e.g. Data Structures Textbook)");
        layout.addView(etTitle);

        final EditText etPrice = new EditText(this);
        etPrice.setHint("Price (e.g. $30.00)");
        layout.addView(etPrice);

        final EditText etCondition = new EditText(this);
        etCondition.setHint("Condition (e.g. Like New, Good, Fair)");
        layout.addView(etCondition);

        final EditText etImage = new EditText(this);
        etImage.setHint("Image URL (Optional)");
        layout.addView(etImage);

        builder.setView(layout);

        builder.setPositiveButton("Post", (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            String price = etPrice.getText().toString().trim();
            String rawCondition = etCondition.getText().toString().trim();
            String condition = TextUtils.isEmpty(rawCondition) ? "Good" : rawCondition;
            String image = etImage.getText().toString().trim();

            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(price)) {
                Toast.makeText(this, "Title and Price are required", Toast.LENGTH_SHORT).show();
                return;
            }

            String email = currentUser != null && currentUser.getEmail() != null ? currentUser.getEmail() : "student@example.com";

            Map<String, Object> listing = new HashMap<>();
            listing.put("title", title);
            listing.put("price", price);
            listing.put("condition", condition);
            listing.put("imageUrl", image);
            listing.put("sellerEmail", email);
            listing.put("timestamp", FieldValue.serverTimestamp());

            db.collection("listings")
                    .add(listing)
                    .addOnSuccessListener(doc -> {
                        Toast.makeText(this, "Listing posted successfully!", Toast.LENGTH_SHORT).show();
                        loadListings();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Failed to post listing: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void showEditListingDialog(Listing item) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Listing");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        final EditText etTitle = new EditText(this);
        etTitle.setText(item.title);
        layout.addView(etTitle);

        final EditText etPrice = new EditText(this);
        etPrice.setText(item.price);
        layout.addView(etPrice);

        final EditText etCondition = new EditText(this);
        etCondition.setText(item.condition);
        layout.addView(etCondition);

        builder.setView(layout);

        builder.setPositiveButton("Save Changes", (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            String price = etPrice.getText().toString().trim();
            String condition = etCondition.getText().toString().trim();

            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(price)) {
                Toast.makeText(this, "Title and Price are required", Toast.LENGTH_SHORT).show();
                return;
            }

            if (item.documentId != null && !item.documentId.startsWith("local-")) {
                db.collection("listings").document(item.documentId)
                        .update("title", title, "price", price, "condition", condition)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Listing updated successfully!", Toast.LENGTH_SHORT).show();
                            loadListings();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void deleteListing(String documentId) {
        if (documentId != null && !documentId.startsWith("local-")) {
            db.collection("listings").document(documentId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Listing deleted successfully!", Toast.LENGTH_SHORT).show();
                        loadListings();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private void loadListings() {
        db.collection("listings")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allListings.clear();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            String docId = doc.getId();
                            String title = doc.getString("title");
                            String price = doc.getString("price");
                            String condition = doc.getString("condition");
                            String imageUrl = doc.getString("imageUrl");
                            String sellerEmail = doc.getString("sellerEmail");

                            allListings.add(new Listing(docId, title, price, condition, imageUrl, sellerEmail));
                        }
                    } else {
                        seedDefaultListings();
                        return;
                    }
                    filterAndDisplayListings();
                })
                .addOnFailureListener(e -> {
                    if (allListings.isEmpty()) {
                        allListings.add(new Listing("local-1", "Advanced Calculus 8th Edition", "$45.00", "Like New", "", "student1@example.com"));
                        allListings.add(new Listing("local-2", "TI-84 Plus CE Graphing Calculator", "$60.00", "Good", "", "student2@example.com"));
                    }
                    filterAndDisplayListings();
                });
    }

    private void seedDefaultListings() {
        addListingToFirestore("Advanced Calculus 8th Edition", "$45.00", "Like New", "student1@example.com");
        addListingToFirestore("TI-84 Plus CE Graphing Calculator", "$60.00", "Good", "student2@example.com");
    }

    private void addListingToFirestore(String title, String price, String condition, String sellerEmail) {
        Map<String, Object> listing = new HashMap<>();
        listing.put("title", title);
        listing.put("price", price);
        listing.put("condition", condition);
        listing.put("imageUrl", "");
        listing.put("sellerEmail", sellerEmail);
        listing.put("timestamp", FieldValue.serverTimestamp());

        db.collection("listings").add(listing)
                .addOnSuccessListener(docRef -> loadListings());
    }

    private void filterAndDisplayListings() {
        if (containerListings == null) return;
        containerListings.removeAllViews();

        List<Listing> filteredList = new ArrayList<>();
        for (Listing item : allListings) {
            boolean matchesCondition = currentCondition.equals("All Conditions") || item.condition.equalsIgnoreCase(currentCondition);
            boolean matchesQuery = TextUtils.isEmpty(currentQuery) ||
                    item.title.toLowerCase().contains(currentQuery.toLowerCase()) ||
                    item.sellerEmail.toLowerCase().contains(currentQuery.toLowerCase());

            if (matchesCondition && matchesQuery) {
                filteredList.add(item);
            }
        }

        if (filteredList.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No listings found matching your criteria.");
            tvEmpty.setTextColor(getResources().getColor(R.color.text_secondary));
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(0, 40, 0, 40);
            containerListings.addView(tvEmpty);
            return;
        }

        for (Listing item : filteredList) {
            MaterialCardView card = createListingCard(item);
            containerListings.addView(card);
        }
    }

    private MaterialCardView createListingCard(Listing item) {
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
        tvTitle.setText(item.title != null ? item.title : "Item Title");
        tvTitle.setTextColor(getResources().getColor(R.color.text_primary));
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(tvTitle);

        TextView tvPrice = new TextView(this);
        tvPrice.setText(item.price != null ? item.price : "$0.00");
        tvPrice.setTextSize(16);
        tvPrice.setTypeface(null, android.graphics.Typeface.BOLD);
        tvPrice.setTextColor(getResources().getColor(R.color.secondary_teal));
        header.addView(tvPrice);

        inner.addView(header);

        TextView tvCondition = new TextView(this);
        tvCondition.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvCondition.setText("Condition: " + (item.condition != null ? item.condition : "Good"));
        tvCondition.setTextSize(13);
        tvCondition.setTextColor(getResources().getColor(R.color.text_secondary));
        tvCondition.setPadding(0, (int) (6 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvCondition);

        if (item.imageUrl != null && !item.imageUrl.trim().isEmpty()) {
            TextView tvImageInfo = new TextView(this);
            tvImageInfo.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            tvImageInfo.setText("Image attached: " + item.imageUrl);
            tvImageInfo.setTextSize(11);
            tvImageInfo.setTextColor(getResources().getColor(R.color.primary_blue_light));
            tvImageInfo.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
            inner.addView(tvImageInfo);
        }

        TextView tvSeller = new TextView(this);
        tvSeller.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvSeller.setText("Seller: " + (item.sellerEmail != null ? item.sellerEmail : "student@example.com"));
        tvSeller.setTextSize(12);
        tvSeller.setTextColor(getResources().getColor(R.color.text_secondary));
        tvSeller.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvSeller);

        card.addView(inner);
        card.setOnClickListener(v -> {
            String myEmail = currentUser != null && currentUser.getEmail() != null ? currentUser.getEmail() : "";
            boolean isOwnerOrAdmin = !TextUtils.isEmpty(myEmail) && (myEmail.equalsIgnoreCase(item.sellerEmail) || "admin".equalsIgnoreCase(UserSessionManager.getUserRole(this)));

            CharSequence[] options = isOwnerOrAdmin ?
                    new CharSequence[]{"Chat with Seller", "Edit Listing", "Delete Listing"} :
                    new CharSequence[]{"Chat with Seller"};

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(item.title);
            builder.setItems(options, (dialog, which) -> {
                if (which == 0) {
                    Intent intent = new Intent(this, ChatActivity.class);
                    intent.putExtra("sellerEmail", item.sellerEmail);
                    intent.putExtra("itemTitle", item.title);
                    startActivity(intent);
                } else if (which == 1) {
                    showEditListingDialog(item);
                } else if (which == 2) {
                    deleteListing(item.documentId);
                }
            });
            builder.show();
        });

        return card;
    }
}
