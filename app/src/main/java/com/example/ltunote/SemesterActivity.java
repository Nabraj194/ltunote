package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a fixed grid of semesters (1-8) for the chosen faculty.
 * No Firestore query needed since semesters are fixed, not admin-managed.
 * Tapping one moves to BrowseActivity (subject list) filtered by
 * faculty + semester.
 */
public class SemesterActivity extends AppCompatActivity {

    public static final String EXTRA_FACULTY_ID = "extra_faculty_id";
    public static final String EXTRA_FACULTY_NAME = "extra_faculty_name";

    private String facultyId;
    private String facultyName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_semester);

        facultyId = getIntent().getStringExtra(EXTRA_FACULTY_ID);
        facultyName = getIntent().getStringExtra(EXTRA_FACULTY_NAME);

        TextView tvFacultyTitle = findViewById(R.id.tv_faculty_title);
        tvFacultyTitle.setText(facultyName != null ? facultyName : "Faculty");

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        RecyclerView rvSemesters = findViewById(R.id.rv_semesters);
        rvSemesters.setLayoutManager(new GridLayoutManager(this, 2));

        List<String> semesters = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            semesters.add("Semester " + i);
        }

        rvSemesters.setAdapter(new SemesterAdapter(semesters, semester -> {
            Intent intent = new Intent(this, BrowseActivity.class);
            intent.putExtra(BrowseActivity.EXTRA_FACULTY_ID, facultyId);
            intent.putExtra(BrowseActivity.EXTRA_FACULTY_NAME, facultyName);
            intent.putExtra(BrowseActivity.EXTRA_SEMESTER, semester);
            startActivity(intent);
        }));
    }

    /** Small inline adapter since the data is just a fixed list of strings. */
    private static class SemesterAdapter extends RecyclerView.Adapter<SemesterAdapter.ViewHolder> {

        interface OnSemesterClickListener {
            void onSemesterClick(String semester);
        }

        private final List<String> semesters;
        private final OnSemesterClickListener listener;

        SemesterAdapter(List<String> semesters, OnSemesterClickListener listener) {
            this.semesters = semesters;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_semester, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String semester = semesters.get(position);
            holder.tvLabel.setText(semester);
            holder.itemView.setOnClickListener(v -> listener.onSemesterClick(semester));
        }

        @Override
        public int getItemCount() {
            return semesters.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvLabel;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvLabel = itemView.findViewById(R.id.tv_semester_label);
            }
        }
    }
}