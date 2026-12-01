package com.example.ltunote;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private ImageView profilePhoto;
    private TextView tvProfileName;
    private TextView tvProfileEmail;

    private TextView tvInfoName;
    private TextView tvInfoEmail;
    private TextView tvInfoRole;
    private TextView tvMemberSince;

    private ImageView btnBack;
    private Button btnEditProfile;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_profile);

        profilePhoto = findViewById(R.id.profile_photo);
        loadProfilePhoto();

        tvProfileName =
                findViewById(R.id.tv_profile_name);

        tvProfileEmail =
                findViewById(R.id.tv_profile_email);

        tvInfoName =
                findViewById(R.id.tv_info_name);

        tvInfoEmail =
                findViewById(R.id.tv_info_email);

        tvInfoRole =
                findViewById(R.id.tv_info_role);

        tvMemberSince =
                findViewById(R.id.tv_member_since);

        btnBack =
                findViewById(R.id.btn_back);

        btnEditProfile =
                findViewById(R.id.btn_edit_profile);

        auth = FirebaseAuth.getInstance();

        loadProfile();

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Edit Profile
        btnEditProfile.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ProfileActivity.this,
                    EditProfileActivity.class
            );

            startActivity(intent);
        });
    }

    private void loadProfilePhoto() {

        String savedPhoto =
                getSharedPreferences(
                        "profile_data",
                        MODE_PRIVATE
                ).getString("profile_photo", null);

        if (savedPhoto != null) {

            File photoFile = new File(savedPhoto);

            if (photoFile.exists()) {

                profilePhoto.setImageURI(
                        Uri.fromFile(photoFile)
                );

            } else {

                profilePhoto.setImageResource(
                        android.R.drawable.ic_menu_camera
                );
            }

        } else {

            profilePhoto.setImageResource(
                    android.R.drawable.ic_menu_camera
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfilePhoto();
        // Refresh profile when returning
        // from Edit Profile
        loadProfile();
    }

    private void loadProfile() {

        FirebaseUser user =
                auth.getCurrentUser();

        if (user == null) {

            tvProfileName.setText("LTU Student");
            tvProfileEmail.setText("Not logged in");

            tvInfoName.setText("LTU Student");
            tvInfoEmail.setText("Not logged in");

            tvInfoRole.setText("Student");
            tvMemberSince.setText("Unknown");

            return;
        }

        // -------------------------
        // NAME
        // -------------------------

        String name =
                user.getDisplayName();

        if (name == null || name.isEmpty()) {
            name = "LTU Student";
        }

        tvProfileName.setText(name);
        tvInfoName.setText(name);

        // -------------------------
        // EMAIL
        // -------------------------

        String email =
                user.getEmail();

        if (email != null) {

            tvProfileEmail.setText(email);
            tvInfoEmail.setText(email);

        } else {

            tvProfileEmail.setText("No email");
            tvInfoEmail.setText("No email");
        }

        // -------------------------
        // ROLE
        // -------------------------

        tvInfoRole.setText("Student");

        // -------------------------
        // MEMBER SINCE
        // -------------------------

        if (user.getMetadata() != null) {

            long creationTime =
                    user.getMetadata()
                            .getCreationTimestamp();

            Date creationDate =
                    new Date(creationTime);

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            "MMMM yyyy",
                            Locale.getDefault()
                    );

            tvMemberSince.setText(
                    formatter.format(creationDate)
            );
        }
    }
}
