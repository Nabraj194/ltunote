package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class AdminDashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        Button btnNotifications =
                findViewById(R.id.btn_manage_notifications);

        btnNotifications.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminManageNotificationsActivity.class
            );

            startActivity(intent);
        });

        findViewById(R.id.btn_upload_resource).setOnClickListener(v ->
                startActivity(new Intent(this, AdminUploadActivity.class)));

        findViewById(R.id.btn_manage_resources).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageActivity.class)));

        findViewById(R.id.btn_manage_faculties).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageFacultiesActivity.class)));

        findViewById(R.id.btn_manage_subjects).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageSubjectsActivity.class)));

        findViewById(R.id.btn_sign_out).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, AdminLoginActivity.class));
            finish();
        });
    }
}