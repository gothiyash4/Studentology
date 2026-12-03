package com.example.studentology;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class ListingsActivity extends AppCompatActivity {

    private LinearLayout containerListings;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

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
        MaterialButton btnAddListing = findViewById(R.id.btnAddListing);

        btnAddListing.setOnClickListener(v -> showAddListingDialog());

        loadListings();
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

            java.util.Map<String, Object> listing = new java.util.HashMap<>();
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

    private void loadListings() {
        db.collection("listings")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (containerListings == null) return;
                    containerListings.removeAllViews();

                    if (queryDocumentSnapshots.isEmpty()) {
                        TextView tvEmpty = new TextView(this);
                        tvEmpty.setText("No listings found. Be the first to post one!");
                        tvEmpty.setTextColor(getResources().getColor(R.color.text_secondary));
                        tvEmpty.setGravity(Gravity.CENTER);
                        tvEmpty.setPadding(0, 40, 0, 40);
                        containerListings.addView(tvEmpty);
                        return;
                    }

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String title = doc.getString("title");
                        String price = doc.getString("price");
                        String condition = doc.getString("condition");
                        String imageUrl = doc.getString("imageUrl");
                        String sellerEmail = doc.getString("sellerEmail");

                        MaterialCardView card = createListingCard(title, price, condition, imageUrl, sellerEmail);
                        containerListings.addView(card);
                    }
                })
                .addOnFailureListener(e -> {
                    // Fallback sample data if offline
                    if (containerListings != null && containerListings.getChildCount() == 0) {
                        containerListings.addView(createListingCard("Advanced Calculus 8th Edition", "$45.00", "Like New", "", "student1@example.com"));
                        containerListings.addView(createGraphingCalculatorCard());
                    }
                });
    }

    private MaterialCardView createListingCard(String title, String price, String condition, String imageUrl, String sellerEmail) {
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
        tvTitle.setText(title != null ? title : "Item Title");
        tvTitle.setTextColor(getResources().getColor(R.color.text_primary));
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(tvTitle);

        TextView tvPrice = new TextView(this);
        tvPrice.setText(price != null ? price : "$0.00");
        tvPrice.setTextSize(16);
        tvPrice.setTypeface(null, android.graphics.Typeface.BOLD);
        tvPrice.setTextColor(getResources().getColor(R.color.secondary_teal));
        header.addView(tvPrice);

        inner.addView(header);

        TextView tvCondition = new TextView(this);
        tvCondition.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvCondition.setText("Condition: " + (condition != null ? condition : "Good"));
        tvCondition.setTextSize(13);
        tvCondition.setTextColor(getResources().getColor(R.color.text_secondary));
        tvCondition.setPadding(0, (int) (6 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvCondition);

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            TextView tvImageInfo = new TextView(this);
            tvImageInfo.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            tvImageInfo.setText("Image attached: " + imageUrl);
            tvImageInfo.setTextSize(11);
            tvImageInfo.setTextColor(getResources().getColor(R.color.primary_blue_light));
            tvImageInfo.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
            inner.addView(tvImageInfo);
        }

        TextView tvSeller = new TextView(this);
        tvSeller.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvSeller.setText("Seller: " + (sellerEmail != null ? sellerEmail : "student@example.com"));
        tvSeller.setTextSize(12);
        tvSeller.setTextColor(getResources().getColor(R.color.text_secondary));
        tvSeller.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        inner.addView(tvSeller);

        card.addView(inner);
        card.setOnClickListener(v -> Toast.makeText(this, "Contact seller: " + sellerEmail, Toast.LENGTH_SHORT).show());

        return card;
    }

    private MaterialCardView createGraphingCalculatorCard() {
        return createListingCard("TI-84 Plus CE Graphing Calculator", "$60.00", "Like New", "", "student2@example.com");
    }
}
