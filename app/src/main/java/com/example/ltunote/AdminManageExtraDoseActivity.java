package com.example.ltunote;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminManageExtraDoseActivity extends AppCompatActivity {

    private Spinner spCategory;
    private EditText etTitle;
    private EditText etContent;
    private EditText etFileUrl;
    private MaterialButton btnPublish;

    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage_extra_dose);

        firestore = FirebaseFirestore.getInstance();

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        spCategory = findViewById(R.id.sp_category);
        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        etFileUrl = findViewById(R.id.et_file_url);
        btnPublish = findViewById(R.id.btn_publish);

        setupCategorySpinner();

        btnPublish.setOnClickListener(v -> publishExtraDose());
    }

    private void setupCategorySpinner() {
        List<String> categories = Arrays.asList(
                "IQ Questions",
                "Tips & Tricks",
                "Funny / Fun",
                "Knowledge Bytes"
        );
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories
        );
        spCategory.setAdapter(adapter);
    }

    private void publishExtraDose() {
        String category = spCategory.getSelectedItem() != null ? spCategory.getSelectedItem().toString() : "Knowledge Bytes";
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        String fileUrl = etFileUrl.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Enter title");
            etTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(content)) {
            etContent.setError("Enter content/details");
            etContent.requestFocus();
            return;
        }

        btnPublish.setEnabled(false);
        btnPublish.setText("Publishing...");

        Map<String, Object> data = new HashMap<>();
        data.put("category", category);
        data.put("title", title);
        data.put("content", content);
        data.put("fileUrl", fileUrl);
        data.put("fileName", fileUrl.isEmpty() ? "" : "Attachment");
        data.put("hasFile", !fileUrl.isEmpty());
        data.put("createdAt", FieldValue.serverTimestamp());

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            data.put("uploadedBy", FirebaseAuth.getInstance().getCurrentUser().getEmail());
        }

        firestore.collection("extra_dose")
                .add(data)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Extra Dose published! 💡", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnPublish.setEnabled(true);
                    btnPublish.setText("Publish Extra Dose 🚀");
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
