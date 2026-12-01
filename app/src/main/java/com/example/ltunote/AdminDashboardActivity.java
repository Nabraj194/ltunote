package com.example.ltunote;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminDashboardActivity extends AppCompatActivity {

    private TextView tvTotalUsers;
    private TextView tvTotalResources;
    private TextView tvTotalFaculties;
    private TextView tvTotalSubjects;

    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle("Admin Panel");
        }

        firestore = FirebaseFirestore.getInstance();

        tvTotalUsers = findViewById(R.id.tv_total_users);
        tvTotalResources = findViewById(R.id.tv_total_resources);
        tvTotalFaculties = findViewById(R.id.tv_total_faculties);
        tvTotalSubjects = findViewById(R.id.tv_total_subjects);

        findViewById(R.id.btn_manage_notifications).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageNotificationsActivity.class)));

        findViewById(R.id.btn_upload_resource).setOnClickListener(v ->
                startActivity(new Intent(this, AdminUploadActivity.class)));

        findViewById(R.id.btn_manage_resources).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageActivity.class)));

        findViewById(R.id.btn_manage_faculties).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageFacultiesActivity.class)));

        findViewById(R.id.btn_manage_subjects).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageSubjectsActivity.class)));

        findViewById(R.id.btn_manage_extra_dose).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageExtraDoseActivity.class)));

        findViewById(R.id.btn_sign_out).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, AdminLoginActivity.class));
            finish();
        });

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });

        loadRealtimeAnalytics();
    }

    private void loadRealtimeAnalytics() {
        firestore.collection("users").get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot != null) {
                        tvTotalUsers.setText(String.valueOf(snapshot.size()));
                    }
                });

        firestore.collection("resources").get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot != null) {
                        tvTotalResources.setText(String.valueOf(snapshot.size()));
                    }
                });

        firestore.collection("departments").get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot != null) {
                        tvTotalFaculties.setText(String.valueOf(snapshot.size()));
                    }
                });

        firestore.collection("courses").get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot != null) {
                        tvTotalSubjects.setText(String.valueOf(snapshot.size()));
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRealtimeAnalytics();
    }

    private void showExitConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Exit App")
                .setMessage("Do you want to exit?")
                .setPositiveButton("Yes", (dialog, which) -> finishAffinity())
                .setNegativeButton("No", null)
                .show();
    }
}
