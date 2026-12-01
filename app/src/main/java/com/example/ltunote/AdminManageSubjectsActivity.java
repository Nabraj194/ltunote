package com.example.ltunote;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Spinner;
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
 * Lets an admin add or delete subjects (Firestore "courses" collection)
 * for a chosen faculty + semester, directly from the app.
 */
public class AdminManageSubjectsActivity extends AppCompatActivity {

    private FirebaseFirestore firestore;

    private Spinner spFaculty, spSemester;
    private TextInputEditText etCode, etTitle;
    private final List<Faculty> facultyList = new ArrayList<>();
    private final Map<String, String> facultyNameToId = new HashMap<>();

    private final List<Course> subjectList = new ArrayList<>();
    private SubjectManageAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage_subjects);

        firestore = FirebaseFirestore.getInstance();

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        spFaculty = findViewById(R.id.sp_faculty);
        spSemester = findViewById(R.id.sp_semester);
        etCode = findViewById(R.id.et_code);
        etTitle = findViewById(R.id.et_title);
        MaterialButton btnAdd = findViewById(R.id.btn_add_subject);

        RecyclerView rv = findViewById(R.id.rv_subjects);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SubjectManageAdapter(subjectList, this::confirmDelete);
        rv.setAdapter(adapter);

        setupSemesterSpinner();
        loadFacultiesIntoSpinner();

        AdapterView.OnItemSelectedListener refresh = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadSubjectsForCurrentSelection();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spFaculty.setOnItemSelectedListener(refresh);
        spSemester.setOnItemSelectedListener(refresh);

        btnAdd.setOnClickListener(v -> addSubject());
    }

    private void setupSemesterSpinner() {
        List<String> semesters = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            semesters.add("Semester " + i);
        }
        semesters.add("Extra Dose");
        spSemester.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, semesters));
    }

    private void loadFacultiesIntoSpinner() {
        firestore.collection("departments")
                .get()
                .addOnCompleteListener(task -> {
                    facultyList.clear();
                    facultyNameToId.clear();
                    List<String> names = new ArrayList<>();

                    if (task.isSuccessful() && task.getResult() != null) {
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Faculty faculty = doc.toObject(Faculty.class);
                            faculty.setId(doc.getId());
                            facultyList.add(faculty);
                            facultyNameToId.put(faculty.getName(), faculty.getId());
                            names.add(faculty.getName());
                        }
                    }

                    if (names.isEmpty()) {
                        Toast.makeText(this, "No faculties yet — add one first", Toast.LENGTH_LONG).show();
                    }

                    spFaculty.setAdapter(new ArrayAdapter<>(this,
                            android.R.layout.simple_spinner_dropdown_item, names));
                });
    }

    private String getSelectedFacultyId() {
        if (spFaculty.getSelectedItem() == null) return null;
        return facultyNameToId.get(spFaculty.getSelectedItem().toString());
    }

    private void loadSubjectsForCurrentSelection() {
        String facultyId = getSelectedFacultyId();
        if (facultyId == null || spSemester.getSelectedItem() == null) return;

        String semester = spSemester.getSelectedItem().toString();

        firestore.collection("courses")
                .whereEqualTo("departmentId", facultyId)
                .whereEqualTo("semester", semester)
                .get()
                .addOnCompleteListener(task -> {
                    subjectList.clear();
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Course course = doc.toObject(Course.class);
                            course.setId(doc.getId());
                            subjectList.add(course);
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void addSubject() {
        String facultyId = getSelectedFacultyId();
        String facultyName = spFaculty.getSelectedItem() != null ? spFaculty.getSelectedItem().toString() : null;
        String semester = spSemester.getSelectedItem() != null ? spSemester.getSelectedItem().toString() : null;
        String code = etCode.getText() != null ? etCode.getText().toString().trim() : "";
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";

        if (facultyId == null || semester == null) {
            Toast.makeText(this, "Please select a faculty and semester", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(code) || TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Please fill in code and title", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("code", code);
        data.put("title", title);
        data.put("departmentId", facultyId);
        data.put("departmentName", facultyName);
        data.put("semester", semester);

        firestore.collection("courses")
                .add(data)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        etCode.setText("");
                        etTitle.setText("");
                        Toast.makeText(this, "Subject added", Toast.LENGTH_SHORT).show();
                        loadSubjectsForCurrentSelection();
                    } else {
                        Toast.makeText(this, "Failed to add subject", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDelete(Course course) {
        new AlertDialog.Builder(this)
                .setTitle("Delete subject")
                .setMessage("Delete \"" + course.getCode() + " - " + course.getTitle()
                        + "\"? Any resources uploaded under it will be orphaned.")
                .setPositiveButton("Delete", (dialog, which) -> deleteSubject(course))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteSubject(Course course) {
        firestore.collection("courses").document(course.getId())
                .delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        subjectList.remove(course);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static class SubjectManageAdapter extends RecyclerView.Adapter<SubjectManageAdapter.ViewHolder> {

        interface OnDeleteClickListener {
            void onDeleteClick(Course course);
        }

        private final List<Course> courses;
        private final OnDeleteClickListener listener;

        SubjectManageAdapter(List<Course> courses, OnDeleteClickListener listener) {
            this.courses = courses;
            this.listener = listener;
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
            Course course = courses.get(position);
            holder.tvName.setText(course.getCode() + " - " + course.getTitle());
            holder.btnDelete.setOnClickListener(v -> listener.onDeleteClick(course));
        }

        @Override
        public int getItemCount() {
            return courses.size();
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