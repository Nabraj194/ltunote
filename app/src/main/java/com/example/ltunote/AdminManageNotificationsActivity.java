package com.example.ltunote;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminManageNotificationsActivity extends AppCompatActivity {

    private EditText etTitle;
    private EditText etMessage;
    private EditText etType;

    private Button btnChooseFile;
    private Button btnPublish;

    private TextView tvSelectedFile;

    private RecyclerView rvNotifications;
    private final List<AdminNotification> notificationList = new ArrayList<>();
    private NotificationAdminAdapter notificationAdapter;

    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private Uri selectedFileUri = null;
    private String selectedFileName = "";

    private static final int FILE_PICKER_REQUEST = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_admin_manage_notifications);

        etTitle = findViewById(R.id.et_notification_title);
        etMessage = findViewById(R.id.et_notification_message);
        etType = findViewById(R.id.et_notification_type);

        btnChooseFile = findViewById(R.id.btn_choose_file);
        btnPublish = findViewById(R.id.btn_publish_notification);

        tvSelectedFile = findViewById(R.id.tv_selected_file);

        rvNotifications = findViewById(R.id.rv_admin_notifications);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        notificationAdapter = new NotificationAdminAdapter(notificationList, this::confirmDeleteNotification);
        rvNotifications.setAdapter(notificationAdapter);

        btnChooseFile.setOnClickListener(v -> chooseFile());
        btnPublish.setOnClickListener(v -> publishNotification());

        loadNotifications();
    }

    private void chooseFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, FILE_PICKER_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_PICKER_REQUEST && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (selectedFileUri != null) {
                getContentResolver().takePersistableUriPermission(
                        selectedFileUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
                selectedFileName = getFileName(selectedFileUri);
                tvSelectedFile.setText("Selected: " + selectedFileName);
            }
        }
    }

    private String getFileName(Uri uri) {
        String result = "attachment";
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                result = cursor.getString(nameIndex);
            }
            cursor.close();
        }
        return result;
    }

    private void publishNotification() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();
        String type = etType.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("Enter notification title");
            etTitle.requestFocus();
            return;
        }

        if (message.isEmpty()) {
            etMessage.setError("Enter notification message");
            etMessage.requestFocus();
            return;
        }

        if (type.isEmpty()) {
            type = "General";
        }

        btnPublish.setEnabled(false);

        if (selectedFileUri != null) {
            uploadFileAndPublish(title, message, type);
        } else {
            publishWithoutFile(title, message, type);
        }
    }

    private void uploadFileAndPublish(String title, String message, String type) {
        String fileName = System.currentTimeMillis() + "_" + selectedFileName;

        StorageReference fileReference = storage.getReference()
                .child("notification_files")
                .child(fileName);

        fileReference.putFile(selectedFileUri)
                .addOnSuccessListener(taskSnapshot -> {
                    fileReference.getDownloadUrl()
                            .addOnSuccessListener(uri -> {
                                saveNotification(title, message, type, uri.toString(), selectedFileName, true);
                            })
                            .addOnFailureListener(e -> {
                                btnPublish.setEnabled(true);
                                Toast.makeText(this, "Could not get file URL", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    btnPublish.setEnabled(true);
                    Toast.makeText(this, "File upload failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void publishWithoutFile(String title, String message, String type) {
        saveNotification(title, message, type, "", "", false);
    }

    private void saveNotification(String title, String message, String type, String fileUrl, String fileName, boolean hasFile) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("createdAt", com.google.firebase.firestore.FieldValue.serverTimestamp());
        notification.put("fileUrl", fileUrl);
        notification.put("fileName", fileName);
        notification.put("hasFile", hasFile);

        db.collection("notifications")
                .add(notification)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Notification published", Toast.LENGTH_SHORT).show();
                    clearForm();
                    btnPublish.setEnabled(true);
                    loadNotifications();
                })
                .addOnFailureListener(e -> {
                    btnPublish.setEnabled(true);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void clearForm() {
        etTitle.setText("");
        etMessage.setText("");
        etType.setText("");
        selectedFileUri = null;
        selectedFileName = "";
        tvSelectedFile.setText("No file selected");
    }

    private void loadNotifications() {
        db.collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    notificationList.clear();
                    if (queryDocumentSnapshots != null) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            String title = doc.getString("title");
                            String message = doc.getString("message");
                            String type = doc.getString("type");
                            notificationList.add(new AdminNotification(
                                    doc.getId(),
                                    title != null ? title : "Notification",
                                    message != null ? message : "",
                                    type != null ? type : "General"
                            ));
                        }
                    }
                    notificationAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Could not load notifications", Toast.LENGTH_SHORT).show();
                });
    }

    private void confirmDeleteNotification(AdminNotification notification) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Notification")
                .setMessage("Delete \"" + notification.title + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("notifications").document(notification.id)
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Notification deleted", Toast.LENGTH_SHORT).show();
                                loadNotifications();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static class AdminNotification {
        String id;
        String title;
        String message;
        String type;

        AdminNotification(String id, String title, String message, String type) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.type = type;
        }
    }

    private static class NotificationAdminAdapter extends RecyclerView.Adapter<NotificationAdminAdapter.ViewHolder> {

        interface OnDeleteClickListener {
            void onDeleteClick(AdminNotification notification);
        }

        private final List<AdminNotification> notifications;
        private final OnDeleteClickListener deleteClickListener;

        NotificationAdminAdapter(List<AdminNotification> notifications, OnDeleteClickListener deleteClickListener) {
            this.notifications = notifications;
            this.deleteClickListener = deleteClickListener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_subject_manage, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            AdminNotification notification = notifications.get(position);
            holder.tvName.setText("[" + notification.type + "] " + notification.title);
            holder.btnDelete.setOnClickListener(v -> deleteClickListener.onDeleteClick(notification));
        }

        @Override
        public int getItemCount() {
            return notifications.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            ImageButton btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_subject_row_name);
                btnDelete = itemView.findViewById(R.id.btn_delete_subject);
            }
        }
    }
}
