package com.example.studentology;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ManageStudentsActivity extends AppCompatActivity {

    private RecyclerView rvStudentsList;
    private ProgressBar progressBarStudents;
    private FirebaseFirestore mFirestore;
    private StudentAdapter adapter;
    private final List<Map<String, Object>> studentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_manage_students);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.manageStudentsContainer), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        rvStudentsList = findViewById(R.id.rvStudentsList);
        progressBarStudents = findViewById(R.id.progressBarStudents);
        mFirestore = FirebaseFirestore.getInstance();

        rvStudentsList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAdapter(studentList);
        rvStudentsList.setAdapter(adapter);

        fetchUsersFromFirestore();
    }

    private void fetchUsersFromFirestore() {
        progressBarStudents.setVisibility(View.VISIBLE);
        mFirestore.collection("users")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    progressBarStudents.setVisibility(View.GONE);
                    studentList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        if (doc.exists() && doc.getData() != null) {
                            studentList.add(doc.getData());
                        }
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> progressBarStudents.setVisibility(View.GONE));
    }

    private static class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.ViewHolder> {

        private final List<Map<String, Object>> data;

        StudentAdapter(List<Map<String, Object>> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_card, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = data.get(position);
            String name = (String) item.get("name");
            String email = (String) item.get("email");
            String role = (String) item.get("role");

            holder.tvItemName.setText(TextUtils.isEmpty(name) ? "Student" : name);
            holder.tvItemEmail.setText(TextUtils.isEmpty(email) ? "No Email" : email);
            holder.tvItemRoleBadge.setText(TextUtils.isEmpty(role) ? "STUDENT" : role.toUpperCase());
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvItemName, tvItemEmail, tvItemRoleBadge;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvItemName = itemView.findViewById(R.id.tvItemName);
                tvItemEmail = itemView.findViewById(R.id.tvItemEmail);
                tvItemRoleBadge = itemView.findViewById(R.id.tvItemRoleBadge);
            }
        }
    }
}
