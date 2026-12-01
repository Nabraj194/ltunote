package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExtraDoseActivity extends AppCompatActivity {

    private FirebaseFirestore firestore;

    private RecyclerView rvExtraDose;
    private TextView tvEmptyState;
    private FloatingActionButton fabAdminAdd;

    private ExtraDoseAdapter adapter;
    private final List<ExtraDose> allItems = new ArrayList<>();
    private final List<ExtraDose> displayedItems = new ArrayList<>();

    private String selectedCategory = "All";
    private String searchQuery = "";
    private boolean isAdmin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_extra_dose);

        firestore = FirebaseFirestore.getInstance();

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        rvExtraDose = findViewById(R.id.rv_extra_dose);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        fabAdminAdd = findViewById(R.id.fab_admin_add);

        rvExtraDose.setLayoutManager(new LinearLayoutManager(this));

        checkAdminAndSetupFAB();

        adapter = new ExtraDoseAdapter(displayedItems, isAdmin, this::confirmDelete);
        rvExtraDose.setAdapter(adapter);

        setupSearch();
        setupCategoryChips();
        loadExtraDoseItems();
    }

    private void checkAdminAndSetupFAB() {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
            if (email != null && (email.contains("admin") || email.endsWith("@ltu.edu.np"))) {
                isAdmin = true;
                fabAdminAdd.setVisibility(View.VISIBLE);
                fabAdminAdd.setOnClickListener(v -> {
                    startActivity(new Intent(ExtraDoseActivity.this, AdminManageExtraDoseActivity.class));
                });
            }
        }
    }

    private void setupSearch() {
        TextInputEditText etSearch = findViewById(R.id.et_search);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                filterItems();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategoryChips() {
        ChipGroup chipGroup = findViewById(R.id.chip_group_category);
        chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chip_iq) {
                selectedCategory = "IQ Questions";
            } else if (checkedId == R.id.chip_tips) {
                selectedCategory = "Tips & Tricks";
            } else if (checkedId == R.id.chip_funny) {
                selectedCategory = "Funny / Fun";
            } else if (checkedId == R.id.chip_knowledge) {
                selectedCategory = "Knowledge Bytes";
            } else {
                selectedCategory = "All";
            }
            filterItems();
        });
    }

    private void filterItems() {
        String q = searchQuery.trim().toLowerCase(Locale.getDefault());

        displayedItems.clear();
        for (ExtraDose item : allItems) {
            boolean matchesCategory = "All".equalsIgnoreCase(selectedCategory)
                    || (item.getCategory() != null && item.getCategory().equalsIgnoreCase(selectedCategory));

            boolean matchesSearch = q.isEmpty()
                    || (item.getTitle() != null && item.getTitle().toLowerCase(Locale.getDefault()).contains(q))
                    || (item.getContent() != null && item.getContent().toLowerCase(Locale.getDefault()).contains(q));

            if (matchesCategory && matchesSearch) {
                displayedItems.add(item);
            }
        }

        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(displayedItems.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadExtraDoseItems() {
        firestore.collection("extra_dose")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        allItems.clear();
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            ExtraDose item = doc.toObject(ExtraDose.class);
                            item.setId(doc.getId());
                            allItems.add(item);
                        }
                        filterItems();
                    } else {
                        Toast.makeText(this, "Failed to load Extra Dose items", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDelete(ExtraDose item) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Item")
                .setMessage("Delete \"" + item.getTitle() + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    firestore.collection("extra_dose").document(item.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                                loadExtraDoseItems();
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExtraDoseItems();
    }
}
