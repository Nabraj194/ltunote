package com.example.ltunote;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lets an admin add, rename, or delete faculties (Firestore "departments"
 * collection) directly from the app. Tap a faculty's name to rename it.
 */
public class AdminManageFacultiesActivity extends AppCompatActivity {

    private FirebaseFirestore firestore;
    private final List<Faculty> facultyList = new ArrayList<>();
    private FacultyManageAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage_faculties);

        firestore = FirebaseFirestore.getInstance();

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.rv_faculties);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FacultyManageAdapter(facultyList, this::showRenameDialog, this::confirmDelete);
        rv.setAdapter(adapter);

        TextInputEditText etNewFaculty = findViewById(R.id.et_new_faculty);
        MaterialButton btnAdd = findViewById(R.id.btn_add_faculty);
        btnAdd.setOnClickListener(v -> {
            String name = etNewFaculty.getText() != null ? etNewFaculty.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(this, "Enter a faculty name", Toast.LENGTH_SHORT).show();
                return;
            }
            addFaculty(name, etNewFaculty);
        });

        loadFaculties();
    }

    private void addFaculty(String name, TextInputEditText input) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);

        firestore.collection("departments")
                .add(data)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        input.setText("");
                        Toast.makeText(this, "Faculty added", Toast.LENGTH_SHORT).show();
                        loadFaculties();
                    } else {
                        Toast.makeText(this, "Failed to add faculty", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadFaculties() {
        firestore.collection("departments")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        facultyList.clear();
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Faculty faculty = doc.toObject(Faculty.class);
                            faculty.setId(doc.getId());
                            facultyList.add(faculty);
                        }
                        adapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(this, "Failed to load faculties", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** Shows a dialog pre-filled with the current name, and saves the edit to Firestore. */
    private void showRenameDialog(Faculty faculty) {
        EditText input = new EditText(this);
        input.setText(faculty.getName());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("Rename faculty")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (TextUtils.isEmpty(newName)) {
                        Toast.makeText(this, "Name can't be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    renameFaculty(faculty, newName);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renameFaculty(Faculty faculty, String newName) {
        firestore.collection("departments").document(faculty.getId())
                .update("name", newName)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        faculty.setName(newName);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Renamed", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Rename failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDelete(Faculty faculty) {
        new AlertDialog.Builder(this)
                .setTitle("Delete faculty")
                .setMessage("Delete \"" + faculty.getName() + "\"? Subjects already linked to it will "
                        + "no longer show up under any faculty until reassigned.")
                .setPositiveButton("Delete", (dialog, which) -> deleteFaculty(faculty))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteFaculty(Faculty faculty) {
        firestore.collection("departments").document(faculty.getId())
                .delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        facultyList.remove(faculty);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static class FacultyManageAdapter extends RecyclerView.Adapter<FacultyManageAdapter.ViewHolder> {

        interface OnRenameClickListener {
            void onRenameClick(Faculty faculty);
        }

        interface OnDeleteClickListener {
            void onDeleteClick(Faculty faculty);
        }

        private final List<Faculty> faculties;
        private final OnRenameClickListener renameListener;
        private final OnDeleteClickListener deleteListener;

        FacultyManageAdapter(List<Faculty> faculties, OnRenameClickListener renameListener,
                             OnDeleteClickListener deleteListener) {
            this.faculties = faculties;
            this.renameListener = renameListener;
            this.deleteListener = deleteListener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_faculty_manage, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Faculty faculty = faculties.get(position);
            holder.tvName.setText(faculty.getName());
            holder.tvName.setOnClickListener(v -> renameListener.onRenameClick(faculty));
            holder.btnDelete.setOnClickListener(v -> deleteListener.onDeleteClick(faculty));
        }

        @Override
        public int getItemCount() {
            return faculties.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            ImageButton btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_faculty_row_name);
                btnDelete = itemView.findViewById(R.id.btn_delete_faculty);
            }
        }
    }
}