package com.example.ltunote;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.Timestamp;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class FacultyActivity extends AppCompatActivity {

    // =====================================================
    // FIREBASE
    // =====================================================

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;


    // =====================================================
    // FACULTY
    // =====================================================

    private RecyclerView rvFaculties;
    private FacultyAdapter facultyAdapter;

    private final List<Faculty> facultyList = new ArrayList<>();


    // =====================================================
    // DRAWER
    // =====================================================

    private DrawerLayout drawerLayout;


    // =====================================================
    // NOTIFICATION
    // =====================================================

    private TextView tvNotificationBadge;

    private SharedPreferences notificationPreferences;

    private static final String NOTIFICATION_PREF =
            "notification_preferences";

    private static final String LAST_SEEN =
            "last_seen_time";


    // =====================================================
    // ON CREATE
    // =====================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_faculty);

        // =================================================
        // FIREBASE INITIALIZATION
        // =================================================

        firestore = FirebaseFirestore.getInstance();

        auth = FirebaseAuth.getInstance();


        // =================================================
        // RIGHT SIDE DRAWER
        // =================================================

        drawerLayout = findViewById(R.id.drawer_layout);

        android.view.View btnCloseDrawer = findViewById(R.id.btn_close_drawer);
        if (btnCloseDrawer != null) {
            btnCloseDrawer.setOnClickListener(v -> drawerLayout.closeDrawer(GravityCompat.END));
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.END)) {
                    drawerLayout.closeDrawer(GravityCompat.END);
                } else {
                    showExitConfirmationDialog();
                }
            }
        });

        // Dark mode switch listener
        SwitchCompat switchDarkMode = findViewById(R.id.switch_dark_mode);
        if (switchDarkMode != null) {
            switchDarkMode.setChecked(ThemeManager.isDarkMode(this));
            switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                ThemeManager.setDarkMode(FacultyActivity.this, isChecked);
            });
        }

        // =================================================
        // NOTIFICATION BUTTON
        // =================================================

        TextView btnNotification =
                findViewById(R.id.btn_notification);


        btnNotification.setOnClickListener(v -> {

            Intent intent = new Intent(
                    FacultyActivity.this,
                    NotificationActivity.class
            );

            startActivity(intent);

        });


        // =================================================
        // NOTIFICATION BADGE
        // =================================================

        tvNotificationBadge =
                findViewById(R.id.tv_notification_badge);


        // Notification preferences

        notificationPreferences =
                getSharedPreferences(
                        NOTIFICATION_PREF,
                        MODE_PRIVATE
                );


        // =================================================
        // MENU BUTTON
        // =================================================

        TextView btnMenu =
                findViewById(R.id.btn_menu);


        btnMenu.setOnClickListener(v -> {

            drawerLayout.openDrawer(GravityCompat.END);

        });


        // =================================================
        // DRAWER USER INFORMATION
        // =================================================

        TextView drawerName =
                findViewById(R.id.tv_drawer_name);

        TextView drawerEmail =
                findViewById(R.id.tv_drawer_email);


        if (auth.getCurrentUser() != null) {

            String email =
                    auth.getCurrentUser().getEmail();

            drawerEmail.setText(email);

            drawerName.setText("LTU Student");

        } else {

            drawerName.setText("LTU Student");

            drawerEmail.setText("Not logged in");

        }


        // =================================================
        // PROFILE
        // =================================================

        TextView profile =
                findViewById(R.id.menu_profile);


        profile.setOnClickListener(v -> {

            drawerLayout.closeDrawer(GravityCompat.END);

            Intent intent =
                    new Intent(
                            FacultyActivity.this,
                            ProfileActivity.class
                    );

            startActivity(intent);

        });


        // =================================================
        // ABOUT
        // =================================================
        TextView about = findViewById(R.id.menu_about);

        about.setOnClickListener(v -> {

            drawerLayout.closeDrawer(GravityCompat.END);

            Intent intent =
                    new Intent(FacultyActivity.this, AboutActivity.class);

            startActivity(intent);
        });

        // =================================================
        // EXTRA DOSE
        // =================================================
        View cardExtraDose = findViewById(R.id.card_extra_dose);
        if (cardExtraDose != null) {
            cardExtraDose.setOnClickListener(v -> {
                startActivity(new Intent(FacultyActivity.this, ExtraDoseActivity.class));
            });
        }

        TextView extraDose = findViewById(R.id.menu_extra_dose);
        if (extraDose != null) {
            extraDose.setOnClickListener(v -> {
                drawerLayout.closeDrawer(GravityCompat.END);
                startActivity(new Intent(FacultyActivity.this, ExtraDoseActivity.class));
            });
        }
        // =================================================
        // FEEDBACK
        // =================================================

        TextView feedback = findViewById(R.id.menu_feedback);

        feedback.setOnClickListener(v -> {

            drawerLayout.closeDrawer(GravityCompat.END);

            final EditText feedbackInput =
                    new EditText(FacultyActivity.this);

            feedbackInput.setHint("Write your feedback...");
            feedbackInput.setGravity(Gravity.TOP);
            feedbackInput.setMinLines(5);
            feedbackInput.setPadding(20, 20, 20, 20);

            AlertDialog dialog = new AlertDialog.Builder(
                    FacultyActivity.this
            )
                    .setTitle("Send Feedback")
                    .setMessage(
                            "Tell us what you think about LTU Notes."
                    )
                    .setView(feedbackInput)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Send", null)
                    .create();

            dialog.setOnShowListener(dialogInterface -> {

                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(view -> {

                            String feedbackText =
                                    feedbackInput.getText()
                                            .toString()
                                            .trim();

                            if (feedbackText.isEmpty()) {

                                feedbackInput.setError(
                                        "Please enter your feedback"
                                );

                                return;
                            }

                            FirebaseAuth firebaseAuth =
                                    FirebaseAuth.getInstance();

                            final String userEmail = (firebaseAuth.getCurrentUser() != null
                                    && firebaseAuth.getCurrentUser().getEmail() != null)
                                    ? firebaseAuth.getCurrentUser().getEmail()
                                    : "Unknown";

                            FirebaseFirestore.getInstance()
                                    .collection("feedback")
                                    .add(new java.util.HashMap<String, Object>() {{
                                        put("feedback", feedbackText);
                                        put("email", userEmail);
                                        put(
                                                "timestamp",
                                                com.google.firebase.firestore.FieldValue
                                                        .serverTimestamp()
                                        );
                                    }})
                                    .addOnSuccessListener(documentReference -> {

                                        dialog.dismiss();

                                        new AlertDialog.Builder(
                                                FacultyActivity.this
                                        )
                                                .setTitle("Thank You!")
                                                .setMessage(
                                                        "Your feedback has been submitted successfully."
                                                )
                                                .setPositiveButton("OK", null)
                                                .show();
                                    })
                                    .addOnFailureListener(e -> {

                                        new AlertDialog.Builder(
                                                FacultyActivity.this
                                        )
                                                .setTitle("Submission Failed")
                                                .setMessage(
                                                        e.getMessage()
                                                )
                                                .setPositiveButton("OK", null)
                                                .show();
                                    });
                        });
            });

            dialog.show();
        });


        // =================================================
        // LOGOUT
        // =================================================

        TextView logout =
                findViewById(R.id.menu_logout);


        logout.setOnClickListener(v -> {

            FirebaseAuth.getInstance().signOut();

            drawerLayout.closeDrawer(Gravity.END);


            Intent intent =
                    new Intent(
                            FacultyActivity.this,
                            MainActivity.class
                    );


            // Prevent going back to FacultyActivity

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );


            startActivity(intent);

            finish();

        });


        // =================================================
        // FACULTY RECYCLER VIEW
        // =================================================

        rvFaculties =
                findViewById(R.id.rv_faculties);


        rvFaculties.setLayoutManager(
                new LinearLayoutManager(this)
        );


        // =================================================
        // FACULTY ADAPTER
        // =================================================

        facultyAdapter =
                new FacultyAdapter(
                        facultyList,
                        faculty -> {

                            Intent intent =
                                    new Intent(
                                            FacultyActivity.this,
                                            SemesterActivity.class
                                    );


                            intent.putExtra(
                                    SemesterActivity.EXTRA_FACULTY_ID,
                                    faculty.getId()
                            );


                            intent.putExtra(
                                    SemesterActivity.EXTRA_FACULTY_NAME,
                                    faculty.getName()
                            );


                            startActivity(intent);

                        }
                );


        rvFaculties.setAdapter(facultyAdapter);


        // =================================================
        // LOAD FACULTIES
        // =================================================

        loadFaculties();

    }


    // =====================================================
    // ON RESUME
    // =====================================================

    @Override
    protected void onResume() {

        super.onResume();

        // Update notification badge
        // every time this screen becomes visible

        updateNotificationBadge();

        // Load profile photo in drawer
        loadDrawerProfilePhoto();

    }


    // =====================================================
    // LOAD DRAWER PROFILE PHOTO
    // =====================================================

    private void loadDrawerProfilePhoto() {

        ImageView drawerPhoto =
                findViewById(R.id.drawer_profile_photo);

        if (drawerPhoto == null) return;

        String savedPhoto =
                getSharedPreferences(
                        "profile_data",
                        MODE_PRIVATE
                ).getString("profile_photo", null);

        if (savedPhoto != null) {

            File photoFile = new File(savedPhoto);

            if (photoFile.exists()) {

                drawerPhoto.setImageURI(
                        Uri.fromFile(photoFile)
                );

            } else {

                drawerPhoto.setImageResource(
                        android.R.drawable.ic_menu_camera
                );
            }

        } else {

            drawerPhoto.setImageResource(
                    android.R.drawable.ic_menu_camera
            );
        }
    }


    // =====================================================
    // UPDATE NOTIFICATION BADGE
    // =====================================================

    private void updateNotificationBadge() {

        if (tvNotificationBadge == null) {
            return;
        }


        // Get last time student opened notifications

        long lastSeenTime =
                notificationPreferences.getLong(
                        LAST_SEEN,
                        0
                );


        Timestamp lastSeenTimestamp =
                new Timestamp(
                        new Date(lastSeenTime)
                );


        // =================================================
        // GET NEW NOTIFICATIONS
        // =================================================

        firestore.collection("notifications")
                .whereGreaterThan(
                        "createdAt",
                        lastSeenTimestamp
                )
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    int notificationCount =
                            querySnapshot.size();


                    if (notificationCount > 0) {

                        // Show badge

                        tvNotificationBadge.setVisibility(
                                TextView.VISIBLE
                        );


                        if (notificationCount > 99) {

                            tvNotificationBadge.setText(
                                    "99+"
                            );

                        } else {

                            tvNotificationBadge.setText(
                                    String.valueOf(
                                            notificationCount
                                    )
                            );

                        }

                    } else {

                        // Hide badge

                        tvNotificationBadge.setVisibility(
                                TextView.GONE
                        );

                    }

                })
                .addOnFailureListener(e -> {

                    // Hide badge if query fails

                    tvNotificationBadge.setVisibility(
                            TextView.GONE
                    );

                });

    }


    // =====================================================
    // LOAD FACULTIES FROM FIREBASE
    // =====================================================

    private void loadFaculties() {

        firestore.collection("departments")
                .get()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()
                            && task.getResult() != null) {

                        facultyList.clear();


                        for (QueryDocumentSnapshot doc
                                : task.getResult()) {

                            Faculty faculty =
                                    doc.toObject(
                                            Faculty.class
                                    );


                            faculty.setId(
                                    doc.getId()
                            );


                            facultyList.add(faculty);

                        }


                        facultyAdapter.notifyDataSetChanged();


                        if (facultyList.isEmpty()) {

                            Toast.makeText(
                                    this,
                                    "No faculties yet — ask an admin to add some",
                                    Toast.LENGTH_SHORT
                            ).show();

                        }

                    } else {

                        Toast.makeText(
                                this,
                                "Failed to load faculties",
                                Toast.LENGTH_SHORT
                        ).show();

                    }

                });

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