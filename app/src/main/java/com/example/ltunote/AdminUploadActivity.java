package com.example.ltunote;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin form to add a new document to the Firestore "resources" collection.
 * Field names here match the app's actual Resource.java exactly:
 * courseId, title, term, fileUrl, type, examType, year, uploadedBy,
 * downloadCount, createdAt.
 */
public class AdminUploadActivity extends AppCompatActivity {

    private FirebaseFirestore firestore;

    private Spinner spFaculty, spSemester, spSubject;
    private TextInputEditText etTitle, etTerm, etFileUrl, etYear;
    private RadioGroup rgType, rgExamType;
    private TextInputLayout tilYear;
    private MaterialButton btnSubmit;

    private final List<Faculty> facultyList = new ArrayList<>();
    private final List<Course> subjectList = new ArrayList<>();
    private final Map<String, String> facultyNameToId = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_upload);

        firestore = FirebaseFirestore.getInstance();

        spFaculty = findViewById(R.id.sp_faculty);
        spSemester = findViewById(R.id.sp_semester);
        spSubject = findViewById(R.id.sp_subject);
        etTitle = findViewById(R.id.et_file_name); // id kept from earlier layout; holds the resource Title
        etTerm = findViewById(R.id.et_term);
        etFileUrl = findViewById(R.id.et_file_url);
        etYear = findViewById(R.id.et_year);
        rgType = findViewById(R.id.rg_type);
        rgExamType = findViewById(R.id.rg_exam_type);
        tilYear = findViewById(R.id.til_year);
        btnSubmit = findViewById(R.id.btn_submit_upload);

        setupSemesterSpinner();
        loadFacultiesIntoSpinner();

        AdapterView.OnItemSelectedListener refreshSubjects = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadSubjectsForCurrentSelection();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spFaculty.setOnItemSelectedListener(refreshSubjects);
        spSemester.setOnItemSelectedListener(refreshSubjects);

        rgType.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isExamPaper = checkedId == R.id.rb_exam_paper;
            rgExamType.setVisibility(isExamPaper ? View.VISIBLE : View.GONE);
            tilYear.setVisibility(isExamPaper ? View.VISIBLE : View.GONE);
        });

        btnSubmit.setOnClickListener(v -> validateAndCheckDuplicate());
    }

    private void setupSemesterSpinner() {
        List<String> semesters = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            semesters.add("Semester " + i);
        }
        semesters.add("Extra Dose");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, semesters);
        spSemester.setAdapter(adapter);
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
                        Toast.makeText(this, "No faculties found — add one in Firestore first",
                                Toast.LENGTH_LONG).show();
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                            android.R.layout.simple_spinner_dropdown_item, names);
                    spFaculty.setAdapter(adapter);
                });
    }

    private void loadSubjectsForCurrentSelection() {
        if (spFaculty.getSelectedItem() == null || spSemester.getSelectedItem() == null) {
            return;
        }

        String facultyName = spFaculty.getSelectedItem().toString();
        String facultyId = facultyNameToId.get(facultyName);
        String semester = spSemester.getSelectedItem().toString();

        if (facultyId == null) return;

        firestore.collection("courses")
                .whereEqualTo("departmentId", facultyId)
                .whereEqualTo("semester", semester)
                .get()
                .addOnCompleteListener(task -> {
                    subjectList.clear();
                    List<String> labels = new ArrayList<>();

                    if (task.isSuccessful() && task.getResult() != null) {
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Course course = doc.toObject(Course.class);
                            course.setId(doc.getId());
                            subjectList.add(course);
                            labels.add(course.getCode() + " - " + course.getTitle());
                        }
                    }

                    if (labels.isEmpty()) {
                        labels.add("No subjects for this faculty/semester");
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                            android.R.layout.simple_spinner_dropdown_item, labels);
                    spSubject.setAdapter(adapter);
                });
    }

    private String getSelectedCourseId() {
        int position = spSubject.getSelectedItemPosition();
        if (position < 0 || position >= subjectList.size()) {
            return null;
        }
        return subjectList.get(position).getId();
    }

    private void validateAndCheckDuplicate() {
        String courseId = getSelectedCourseId();
        String title = textOf(etTitle);
        String fileUrl = textOf(etFileUrl);

        if (courseId == null) {
            Toast.makeText(this, "Please select a valid subject", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(fileUrl)) {
            Toast.makeText(this, "Please fill in Title and Google Drive link", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isExamPaper = rgType.getCheckedRadioButtonId() == R.id.rb_exam_paper;
        String yearText = textOf(etYear);
        if (isExamPaper && TextUtils.isEmpty(yearText)) {
            Toast.makeText(this, "Please enter a year for exam papers", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);

        firestore.collection("resources")
                .whereEqualTo("courseId", courseId)
                .whereEqualTo("title", title)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        btnSubmit.setEnabled(true);
                        new AlertDialog.Builder(this)
                                .setTitle("Possible duplicate")
                                .setMessage("A resource with this exact title already exists for this subject. Upload anyway?")
                                .setPositiveButton("Upload anyway", (dialog, which) -> uploadResource(courseId))
                                .setNegativeButton("Cancel", null)
                                .show();
                    } else {
                        uploadResource(courseId);
                    }
                });
    }

    private void uploadResource(String courseId) {
        btnSubmit.setEnabled(false);

        String title = textOf(etTitle);
        String term = textOf(etTerm);
        String fileUrl = textOf(etFileUrl);

        String type;
        int checkedType = rgType.getCheckedRadioButtonId();
        if (checkedType == R.id.rb_notes) {
            type = "Notes";
        } else if (checkedType == R.id.rb_exam_paper) {
            type = "Exam Paper";
        } else {
            type = "Syllabus";
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

        Map<String, Object> data = new HashMap<>();
        data.put("courseId", courseId);
        data.put("title", title);
        data.put("term", term); // optional free-text, may be blank
        data.put("fileUrl", fileUrl);
        data.put("type", type);
        data.put("uploadedBy", uid);
        data.put("downloadCount", 0L);
        data.put("createdAt", System.currentTimeMillis());

        if ("Exam Paper".equals(type)) {
            String examType = rgExamType.getCheckedRadioButtonId() == R.id.rb_final ? "FINAL" : "PREBOARD";
            data.put("examType", examType);
            data.put("year", Integer.parseInt(textOf(etYear)));
        }

        firestore.collection("resources")
                .add(data)
                .addOnCompleteListener(task -> {
                    btnSubmit.setEnabled(true);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Resource uploaded", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Upload failed", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}