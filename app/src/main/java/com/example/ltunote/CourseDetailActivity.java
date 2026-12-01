package com.example.ltunote;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class CourseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_COURSE_ID = "extra_course_id";
    public static final String EXTRA_COURSE_TITLE = "extra_course_title";

    private TabLayout tabLayout;
    private RecyclerView recyclerView;
    private TextView emptyState;
    private ChipGroup chipGroupExamType;
    private ChipGroup chipGroupYear;

    private ResourceAdapter adapter;
    private final List<Resource> allCourseResources = new ArrayList<>(); // everything for this course
    private final List<Resource> currentTabResources = new ArrayList<>();

    private FirebaseFirestore firestore;
    private FirebaseAuth firebaseAuth;
    private String courseId;

    // Normalized (UPPER_SNAKE_CASE) — always compare types in this form on both
    // sides, since Firestore data may be stored as "Exam Paper", "EXAM_PAPER", etc.
    private String activeType = "SYLLABUS";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course_detail);

        firestore = FirebaseFirestore.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();
        courseId = getIntent().getStringExtra(EXTRA_COURSE_ID);

        if (courseId == null) {
            Toast.makeText(this, "No course selected.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tabLayout = findViewById(R.id.tab_layout);
        recyclerView = findViewById(R.id.rv_resources);
        emptyState = findViewById(R.id.resourceEmptyState);
        chipGroupExamType = findViewById(R.id.chip_group_exam_type);
        chipGroupYear = findViewById(R.id.chip_group_year);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        String courseTitle = getIntent().getStringExtra(EXTRA_COURSE_TITLE);
        TextView tvCourseName = findViewById(R.id.tv_course_name);
        if (tvCourseName != null && courseTitle != null) {
            tvCourseName.setText(courseTitle);
        }

        adapter = new ResourceAdapter(currentTabResources, this::openDriveLink, this::showReportDialog);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        chipGroupExamType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            rebuildYearChips();
            applyCurrentTabFilter();
        });
        chipGroupYear.setOnCheckedStateChangeListener((group, checkedIds) -> applyCurrentTabFilter());

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                activeType = tabLabelToType(tab.getText().toString());
                boolean isExamPapers = "EXAM_PAPER".equals(activeType);
                chipGroupExamType.setVisibility(isExamPapers ? View.VISIBLE : View.GONE);
                chipGroupYear.setVisibility(isExamPapers ? View.VISIBLE : View.GONE);
                if (isExamPapers) rebuildYearChips();
                applyCurrentTabFilter();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        loadCourseHeader();
        loadAllResourcesForCourse();

        View btnReportIssue = findViewById(R.id.btn_report_issue);
        if (btnReportIssue != null) {
            btnReportIssue.setOnClickListener(v -> showGeneralReportDialog());
        }
    }

    // General, course-level report — not tied to one specific file.
    // e.g. "this course is missing its syllabus entirely".
    private void showGeneralReportDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. missing syllabus, wrong subject info");

        new AlertDialog.Builder(this)
                .setTitle("Report an issue with this course")
                .setView(input)
                .setPositiveButton("Submit", (dialog, which) -> {
                    String reason = input.getText().toString().trim();
                    if (TextUtils.isEmpty(reason)) {
                        Toast.makeText(this, "Please describe the issue.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    submitGeneralReport(reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void submitGeneralReport(String reason) {
        String uid = firebaseAuth.getCurrentUser() != null ? firebaseAuth.getCurrentUser().getUid() : "";

        Map<String, Object> report = new HashMap<>();
        report.put("resourceId", "");           // not tied to a specific file
        report.put("resourceTitle", "General course issue");
        report.put("courseId", courseId);
        report.put("reportedBy", uid);
        report.put("reason", reason);
        report.put("status", "open");
        report.put("createdAt", System.currentTimeMillis());

        firestore.collection("resource_reports")
                .add(report)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Thanks — this has been flagged for admin review.",
                                Toast.LENGTH_LONG).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't submit report: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Normalizes any casing/spacing ("Exam Paper", "exam_paper", "EXAM PAPER", ...)
    // down to one consistent form, so stored data and tab labels always compare equal
    // regardless of exactly how each was typed when the resource was uploaded.
    private static String normalizeType(String raw) {
        if (raw == null) return "";
        return raw.trim().toUpperCase().replace(" ", "_");
    }

    private String tabLabelToType(String label) {
        String cleaned = label.split(" \\(")[0].trim().toLowerCase();
        if (cleaned.contains("syllabus")) return "SYLLABUS";
        if (cleaned.contains("notes")) return "NOTES";
        if (cleaned.contains("exam")) return "EXAM_PAPER";
        return normalizeType(cleaned);
    }

    private void loadCourseHeader() {
        firestore.collection("courses").document(courseId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    TextView titleView = findViewById(R.id.tv_course_name);
                    if (titleView != null) {
                        titleView.setText(doc.getString("code") + " — " + doc.getString("title"));
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't load course info: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    /** Loads every resource for this course once; filtering afterwards is done locally. */
    private void loadAllResourcesForCourse() {
        firestore.collection("resources")
                .whereEqualTo("courseId", courseId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    allCourseResources.clear();
                    for (var doc : snapshot) {
                        Resource r = doc.toObject(Resource.class);
                        r.setId(doc.getId());
                        allCourseResources.add(r);
                    }
                    applyCurrentTabFilter();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't load resources: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void rebuildYearChips() {
        String selectedExamType = chipGroupExamType.getCheckedChipId() == R.id.chip_final ? "FINAL" : "PREBOARD";

        TreeSet<Integer> years = new TreeSet<>();
        for (Resource r : allCourseResources) {
            if ("EXAM_PAPER".equals(normalizeType(r.getType()))
                    && selectedExamType.equalsIgnoreCase(r.getExamType())) {
                years.add(r.getYear());
            }
        }

        Integer previouslySelectedYear = getSelectedYear();

        chipGroupYear.removeAllViews();
        Chip firstChip = null;
        for (int year : years) {
            Chip chip = new Chip(this);
            chip.setText(String.valueOf(year));
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chip.setTag(year);
            chipGroupYear.addView(chip);
            if (firstChip == null) firstChip = chip;
            if (previouslySelectedYear != null && previouslySelectedYear == year) {
                chip.setChecked(true);
            }
        }

        if (chipGroupYear.getCheckedChipId() == View.NO_ID && firstChip != null) {
            firstChip.setChecked(true);
        }
    }

    private Integer getSelectedYear() {
        int checkedId = chipGroupYear.getCheckedChipId();
        if (checkedId == View.NO_ID) return null;
        Chip checkedChip = findViewById(checkedId);
        return checkedChip != null ? (Integer) checkedChip.getTag() : null;
    }

    private void applyCurrentTabFilter() {
        boolean isExamPapers = "EXAM_PAPER".equals(activeType);
        String selectedExamType = isExamPapers
                ? (chipGroupExamType.getCheckedChipId() == R.id.chip_final ? "FINAL" : "PREBOARD")
                : null;
        Integer selectedYear = isExamPapers ? getSelectedYear() : null;

        currentTabResources.clear();
        for (Resource r : allCourseResources) {
            String rType = normalizeType(r.getType());
            if (!activeType.equals(rType)) continue;

            if (isExamPapers) {
                boolean examTypeMatches = selectedExamType == null
                        || selectedExamType.equalsIgnoreCase(r.getExamType());
                boolean yearMatches = selectedYear == null || selectedYear == r.getYear();
                if (!examTypeMatches || !yearMatches) continue;
            }

            currentTabResources.add(r);
        }

        adapter.updateList(new ArrayList<>(currentTabResources));
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = currentTabResources.isEmpty();
        if (emptyState != null) emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void openDriveLink(Resource resource) {
        if (resource.getFileUrl() == null || resource.getFileUrl().isEmpty()) {
            Toast.makeText(this, "No file link available for this resource.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(resource.getFileUrl()));
        startActivity(intent);
    }

    private void showReportDialog(Resource resource) {
        EditText input = new EditText(this);
        input.setHint("e.g. wrong file, broken link, outdated content");

        new AlertDialog.Builder(this)
                .setTitle("Report an issue")
                .setMessage("What's wrong with \"" + resource.getTitle() + "\"?")
                .setView(input)
                .setPositiveButton("Submit", (dialog, which) -> {
                    String reason = input.getText().toString().trim();
                    if (TextUtils.isEmpty(reason)) {
                        Toast.makeText(this, "Please describe the issue.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    submitReport(resource, reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void submitReport(Resource resource, String reason) {
        String uid = firebaseAuth.getCurrentUser() != null ? firebaseAuth.getCurrentUser().getUid() : "";

        Map<String, Object> report = new HashMap<>();
        report.put("resourceId", resource.getId());
        report.put("resourceTitle", resource.getTitle());
        report.put("courseId", courseId);
        report.put("reportedBy", uid);
        report.put("reason", reason);
        report.put("status", "open");
        report.put("createdAt", System.currentTimeMillis());

        firestore.collection("resource_reports")
                .add(report)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Thanks — this has been flagged for admin review.",
                                Toast.LENGTH_LONG).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't submit report: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }
}
