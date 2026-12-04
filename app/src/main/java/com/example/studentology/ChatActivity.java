package com.example.studentology;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

public class ChatActivity extends AppCompatActivity {

    private LinearLayout containerMessages;
    private TextInputEditText etMessageInput;
    private ScrollView chatScroll;
    private String sellerEmail;
    private String itemTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_chat);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.chatRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sellerEmail = getIntent().getStringExtra("sellerEmail");
        itemTitle = getIntent().getStringExtra("itemTitle");

        if (sellerEmail == null) sellerEmail = "student@example.com";
        if (itemTitle == null) itemTitle = "Campus Listing";

        TextView tvChatSeller = findViewById(R.id.tvChatSeller);
        TextView tvChatContext = findViewById(R.id.tvChatContext);
        containerMessages = findViewById(R.id.containerMessages);
        etMessageInput = findViewById(R.id.etMessageInput);
        MaterialButton btnSendMessage = findViewById(R.id.btnSendMessage);
        chatScroll = findViewById(R.id.chatScroll);

        tvChatSeller.setText("Chat with " + sellerEmail);
        tvChatContext.setText("Regarding: " + itemTitle);

        // Initial automated greeting from seller
        addMessageBubble("Hi! Thanks for your interest in '" + itemTitle + "'. Let me know if you have any questions!", false);

        btnSendMessage.setOnClickListener(v -> {
            String text = etMessageInput.getText() != null ? etMessageInput.getText().toString().trim() : "";
            if (!TextUtils.isEmpty(text)) {
                addMessageBubble(text, true);
                etMessageInput.setText("");

                // Simulate seller auto-reply after 1 second
                chatScroll.postDelayed(() -> {
                    addMessageBubble("Got your message! Yes, the item is still available. Feel free to make an offer.", false);
                }, 1000);
            }
        });
    }

    private void addMessageBubble(String message, boolean isOutgoing) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 8, 0, 8);
        params.gravity = isOutgoing ? Gravity.END : Gravity.START;
        card.setLayoutParams(params);
        card.setRadius(16 * getResources().getDisplayMetrics().density);
        card.setCardElevation(2 * getResources().getDisplayMetrics().density);
        card.setCardBackgroundColor(getResources().getColor(isOutgoing ? R.color.primary_container : R.color.surface_card));
        card.setStrokeWidth(0);

        TextView tvMsg = new TextView(this);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        tvMsg.setPadding(pad, pad, pad, pad);
        tvMsg.setText(message);
        tvMsg.setTextColor(getResources().getColor(isOutgoing ? R.color.on_primary_container : R.color.text_primary));
        tvMsg.setTextSize(14);
        tvMsg.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.75));

        card.addView(tvMsg);
        containerMessages.addView(card);

        chatScroll.post(() -> chatScroll.fullScroll(ScrollView.FOCUS_DOWN));
    }
}
