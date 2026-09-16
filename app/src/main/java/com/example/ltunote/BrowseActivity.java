package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Subject list for a chosen faculty + semester. Reached via
 * FacultyActivity -> SemesterActivity -> here.
 * The search box filters locally by subject code or title as the user types.
 */
public class BrowseActivity extends AppCompatActivity {

    public static final String EXTRA_FACULTY_ID = "extra_faculty_id";
    public static final String EXTRA_FACULTY_NAME = "extra_faculty_name";
    public static final String EXTRA_SEMESTER = "extra_semester";

    private FirebaseFirestore firestore;
    private RecyclerView rvCourses;
    private CourseAdapter courseAdapter;

    private final List<Course> allCourses = new ArrayList<>();      // everything loaded for this faculty+semester
    private final List<Course> displayedCourses = new ArrayList<>(); // whatever matches the current search text

    private String facultyId;
    private String semester;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse);

        firestore = FirebaseFirestore.getInstance();

        facultyId = getIntent().getStringExtra(EXTRA_FACULTY_ID);
        String facultyName = getIntent().getStringExtra(EXTRA_FACULTY_NAME);
        semester = getIntent().getStringExtra(EXTRA_SEMESTER);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle((facultyName != null ? facultyName : "Subjects")
                + (semester != null ? " · " + semester : ""));

        TextView tvLogout = findViewById(R.id.tv_logout);
        tvLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        rvCourses = findViewById(R.id.rv_courses);
        rvCourses.setLayoutManager(new LinearLayoutManager(this));

        courseAdapter = new CourseAdapter(displayedCourses, course -> {
            Intent intent = new Intent(this, CourseDetailActivity.class);
            intent.putExtra(CourseDetailActivity.EXTRA_COURSE_ID, course.getId());
            intent.putExtra(CourseDetailActivity.EXTRA_COURSE_TITLE,
                    course.getCode() + " — " + course.getTitle());
            startActivity(intent);
        });
        rvCourses.setAdapter(courseAdapter);

        setupSearch();
        loadCourses();
    }

    private void setupSearch() {
        TextInputEditText etSearch = findViewById(R.id.et_search);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCourses(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    /** Filters allCourses down to whatever matches the query in code or title, case-insensitive. */
    private void filterCourses(String query) {
        String q = query.trim().toLowerCase(Locale.getDefault());

        displayedCourses.clear();
        if (q.isEmpty()) {
            displayedCourses.addAll(allCourses);
        } else {
            for (Course course : allCourses) {
                String code = course.getCode() != null ? course.getCode().toLowerCase(Locale.getDefault()) : "";
                String title = course.getTitle() != null ? course.getTitle().toLowerCase(Locale.getDefault()) : "";
                if (code.contains(q) || title.contains(q)) {
                    displayedCourses.add(course);
                }
            }
        }
        courseAdapter.notifyDataSetChanged();
    }

    private void loadCourses() {
        if (facultyId == null || semester == null) {
            // Fallback: if opened without faculty/semester (e.g. during testing),
            // show every course so the screen still works.
            firestore.collection("courses").get().addOnCompleteListener(this::handleResult);
            return;
        }

        firestore.collection("courses")
                .whereEqualTo("departmentId", facultyId)
                .whereEqualTo("semester", semester)
                .get()
                .addOnCompleteListener(this::handleResult);
    }

    private void handleResult(com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot> task) {
        if (task.isSuccessful() && task.getResult() != null) {
            allCourses.clear();
            for (QueryDocumentSnapshot doc : task.getResult()) {
                Course course = doc.toObject(Course.class);
                course.setId(doc.getId());
                allCourses.add(course);
            }
            // Show everything until the user actually types something
            displayedCourses.clear();
            displayedCourses.addAll(allCourses);
            courseAdapter.notifyDataSetChanged();

            if (allCourses.isEmpty()) {
                Toast.makeText(this, "No subjects yet for this semester",
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Failed to load subjects", Toast.LENGTH_SHORT).show();
        }
    }
}