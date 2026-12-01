package com.example.ltunote;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists every resource across all courses so an admin can edit or delete any of them.
 * Editing lets an admin fix a broken/wrong link (or title) in place, without deleting
 * and re-creating the resource — which keeps its Firestore document ID stable, so any
 * existing reports pointing at it stay meaningful.
 */
public class AdminManageActivity extends AppCompatActivity {

    private FirebaseFirestore firestore;
    private final List<Resource> resourceList = new ArrayList<>();
    private final Map<String, String> courseNamesById = new HashMap<>(); // courseId -> "CODE - Title"
    private ManageAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage);

        firestore = FirebaseFirestore.getInstance();

        RecyclerView rv = findViewById(R.id.rv_manage_resources);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ManageAdapter(resourceList, courseNamesById, this::showEditDialog, this::confirmDelete);
        rv.setAdapter(adapter);

        loadCoursesThenResources();
    }

    private void loadCoursesThenResources() {
        firestore.collection("courses")
                .get()
                .addOnCompleteListener(courseTask -> {
                    if (courseTask.isSuccessful() && courseTask.getResult() != null) {
                        for (QueryDocumentSnapshot doc : courseTask.getResult()) {
                            Course course = doc.toObject(Course.class);
                            String label = (course.getCode() != null ? course.getCode() : "")
                                    + " - " + (course.getTitle() != null ? course.getTitle() : "Untitled");
                            courseNamesById.put(doc.getId(), label);
                        }
                    }
                    loadResources();
                });
    }

    private void loadResources() {
        firestore.collection("resources")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        resourceList.clear();
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Resource r = doc.toObject(Resource.class);
                            r.setId(doc.getId());
                            resourceList.add(r);
                        }
                        adapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(this, "Failed to load resources", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** Shows a dialog with the current title and link pre-filled, and saves any changes in place. */
    private void showEditDialog(Resource resource) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        EditText titleInput = new EditText(this);
        titleInput.setHint("Title");
        titleInput.setText(resource.getTitle());
        layout.addView(titleInput);

        EditText urlInput = new EditText(this);
        urlInput.setHint("Google Drive link");
        urlInput.setText(resource.getFileUrl());
        layout.addView(urlInput);

        new AlertDialog.Builder(this)
                .setTitle("Edit resource")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newTitle = titleInput.getText().toString().trim();
                    String newUrl = urlInput.getText().toString().trim();

                    if (TextUtils.isEmpty(newTitle) || TextUtils.isEmpty(newUrl)) {
                        Toast.makeText(this, "Title and link can't be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    saveEdit(resource, newTitle, newUrl);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveEdit(Resource resource, String newTitle, String newUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("title", newTitle);
        updates.put("fileUrl", newUrl);

        firestore.collection("resources").document(resource.getId())
                .update(updates)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        resource.setTitle(newTitle);
                        resource.setFileUrl(newUrl);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDelete(Resource resource) {
        new AlertDialog.Builder(this)
                .setTitle("Delete resource")
                .setMessage("Delete \"" + resource.getTitle() + "\"? This cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteResource(resource))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteResource(Resource resource) {
        firestore.collection("resources").document(resource.getId())
                .delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        resourceList.remove(resource);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static class ManageAdapter extends RecyclerView.Adapter<ManageAdapter.ViewHolder> {

        interface OnEditClickListener {
            void onEditClick(Resource resource);
        }

        interface OnDeleteClickListener {
            void onDeleteClick(Resource resource);
        }

        private final List<Resource> resources;
        private final Map<String, String> courseNamesById;
        private final OnEditClickListener editListener;
        private final OnDeleteClickListener deleteListener;

        ManageAdapter(List<Resource> resources, Map<String, String> courseNamesById,
                      OnEditClickListener editListener, OnDeleteClickListener deleteListener) {
            this.resources = resources;
            this.courseNamesById = courseNamesById;
            this.editListener = editListener;
            this.deleteListener = deleteListener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_manage_resource, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Resource r = resources.get(position);
            holder.tvName.setText(r.getTitle());

            String courseLabel = courseNamesById.getOrDefault(r.getCourseId(), "Unknown course");
            String typeLabel = r.getType() != null ? r.getType() : "UNKNOWN";
            holder.tvMeta.setText(courseLabel + " · " + typeLabel);

            holder.btnEdit.setOnClickListener(v -> editListener.onEditClick(r));
            holder.btnDelete.setOnClickListener(v -> deleteListener.onDeleteClick(r));
        }

        @Override
        public int getItemCount() {
            return resources.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvMeta;
            ImageButton btnEdit, btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_manage_file_name);
                tvMeta = itemView.findViewById(R.id.tv_manage_meta);
                btnEdit = itemView.findViewById(R.id.btn_edit);
                btnDelete = itemView.findViewById(R.id.btn_delete);
            }
        }
    }
}