package com.example.ltunote;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.net.Uri;

import java.io.File;

import java.io.FileOutputStream;
import java.io.InputStream;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EditProfileActivity extends AppCompatActivity {

    private EditText editName;
    private EditText editEmail;

    private TextView tvRole;
    private TextView tvMemberSince;
    private ImageView btnBack;

    private Button btnSave;

    private ImageView editProfilePhoto;

    private FirebaseAuth auth;

    private Handler verificationHandler =
            new Handler(Looper.getMainLooper());

    private String pendingEmail = "";

    // Selected profile photo
    private Uri selectedPhotoUri = null;

    // Photo picker
    private ActivityResultLauncher<String> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            savePhotoToInternalStorage(uri);
                        }
                    });

    private void savePhotoToInternalStorage(Uri sourceUri) {

        try {

            InputStream inputStream =
                    getContentResolver().openInputStream(sourceUri);

            if (inputStream == null) {
                Toast.makeText(
                        this,
                        "Unable to open selected photo",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            File photoFile = new File(
                    getFilesDir(),
                    "profile_photo.jpg"
            );

            FileOutputStream outputStream =
                    new FileOutputStream(photoFile);

            byte[] buffer = new byte[4096];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.close();
            inputStream.close();

            // Save the local file path
            getSharedPreferences(
                    "profile_data",
                    MODE_PRIVATE
            )
                    .edit()
                    .putString(
                            "profile_photo",
                            photoFile.getAbsolutePath()
                    )
                    .apply();

            // Display photo
            editProfilePhoto.setImageURI(
                    Uri.fromFile(photoFile)
            );

            // Keep selected URI
            selectedPhotoUri = Uri.fromFile(photoFile);

            Toast.makeText(
                    this,
                    "Photo selected successfully",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            e.printStackTrace();

            Toast.makeText(
                    this,
                    "Failed to save photo",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_edit_profile);
        // -----------------------------
        // Connect XML views
        // -----------------------------

        editProfilePhoto =
                findViewById(R.id.edit_profile_photo);

        editName =
                findViewById(R.id.edit_name);

        editEmail =
                findViewById(R.id.edit_email);

        tvRole =
                findViewById(R.id.tv_role);

        tvMemberSince =
                findViewById(R.id.tv_member_since);

        btnBack =
                findViewById(R.id.btn_back);

        btnSave =
                findViewById(R.id.btn_save);


        // Firebase
        auth = FirebaseAuth.getInstance();


        // -----------------------------
        // Load current user
        // -----------------------------

        String savedPhoto =
                getSharedPreferences(
                        "profile_data",
                        MODE_PRIVATE
                )
                        .getString("profile_photo", null);

        if (savedPhoto != null) {

            File photoFile = new File(savedPhoto);

            if (photoFile.exists()) {

                selectedPhotoUri = Uri.fromFile(photoFile);

                editProfilePhoto.setImageURI(
                        selectedPhotoUri
                );

            } else {

                editProfilePhoto.setImageResource(
                        android.R.drawable.ic_menu_camera
                );
            }
        }


        // -----------------------------
        // Profile photo click
        // -----------------------------

        editProfilePhoto.setOnClickListener(v -> {

            photoPicker.launch("image/*");

        });


        // -----------------------------
        // Back
        // -----------------------------

        btnBack.setOnClickListener(v -> finish());


        // -----------------------------
        // Save
        // -----------------------------

        btnSave.setOnClickListener(v -> saveProfile());

        // Load initial data
        loadUserData();
    }


    // =========================================================
    // LOAD USER DATA
    // =========================================================

    private void loadUserData() {

        FirebaseUser user =
                auth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "User not logged in",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }


        // -----------------------------
        // Load saved profile photo
        // -----------------------------

        String savedPhoto =
                getSharedPreferences(
                        "profile_data",
                        MODE_PRIVATE
                ).getString(
                        "profile_photo",
                        null
                );

        if (savedPhoto != null) {
            File photoFile = new File(savedPhoto);
            if (photoFile.exists()) {
                selectedPhotoUri = Uri.fromFile(photoFile);
                editProfilePhoto.setImageURI(selectedPhotoUri);
            } else {
                selectedPhotoUri = null;
            }
        }


        // -----------------------------
        // Name
        // -----------------------------

        String name =
                user.getDisplayName();

        if (name != null &&
                !name.isEmpty()) {

            editName.setText(name);
        }


        // -----------------------------
        // Email
        // -----------------------------

        String email =
                user.getEmail();

        if (email != null) {

            editEmail.setText(email);
        }


        // -----------------------------
        // Role
        // -----------------------------

        tvRole.setText("Student");


        // -----------------------------
        // Member Since
        // -----------------------------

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


    // =========================================================
    // SAVE PHOTO LOCALLY
    // =========================================================

    private void savePhotoLocally() {

        if (selectedPhotoUri == null) {
            return;
        }

        getSharedPreferences(
                "profile_data",
                MODE_PRIVATE
        )
                .edit()
                .putString(
                        "profile_photo",
                        selectedPhotoUri.getPath()
                )
                .apply();
    }


    // =========================================================
    // SAVE PROFILE
    // =========================================================

    private void saveProfile() {

        FirebaseUser user =
                auth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "User not logged in",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        String newName =
                editName.getText()
                        .toString()
                        .trim();

        String newEmail =
                editEmail.getText()
                        .toString()
                        .trim();


        // -----------------------------
        // Validate name
        // -----------------------------

        if (TextUtils.isEmpty(newName)) {

            editName.setError(
                    "Enter your name"
            );

            editName.requestFocus();

            return;
        }


        // -----------------------------
        // Validate email
        // -----------------------------

        if (TextUtils.isEmpty(newEmail)) {

            editEmail.setError(
                    "Enter your email"
            );

            editEmail.requestFocus();

            return;
        }


        if (!Patterns.EMAIL_ADDRESS
                .matcher(newEmail)
                .matches()) {

            editEmail.setError(
                    "Enter a valid email"
            );

            editEmail.requestFocus();

            return;
        }


        String oldEmail =
                user.getEmail();


        // =====================================================
        // EMAIL HAS NOT CHANGED
        // =====================================================

        if (oldEmail != null &&
                newEmail.equalsIgnoreCase(oldEmail)) {

            updateNameOnly(
                    user,
                    newName
            );

        } else {

            // =================================================
            // EMAIL HAS CHANGED
            // =================================================

            showPasswordDialog(
                    user,
                    newName,
                    newEmail
            );
        }
    }


    // =========================================================
    // PASSWORD DIALOG
    // =========================================================

    private void showPasswordDialog(
            FirebaseUser user,
            String newName,
            String newEmail) {

        EditText passwordInput =
                new EditText(this);

        passwordInput.setHint(
                "Current password"
        );

        passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        passwordInput.setPadding(
                40,
                20,
                40,
                10
        );


        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(
                                "Verify Your Account"
                        )
                        .setMessage(
                                "Enter your current password to change your email."
                        )
                        .setView(passwordInput)
                        .setNegativeButton(
                                "Cancel",
                                null
                        )
                        .setPositiveButton(
                                "Verify",
                                null
                        )
                        .create();


        dialog.setOnShowListener(d -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String password =
                        passwordInput
                                .getText()
                                .toString();

                if (password.isEmpty()) {

                    passwordInput.setError(
                            "Enter your current password"
                    );

                    return;
                }

                dialog.dismiss();

                reAuthenticateUser(
                        user,
                        password,
                        newName,
                        newEmail
                );
            });
        });

        dialog.show();
    }


    // =========================================================
    // RE-AUTHENTICATE USER
    // =========================================================

    private void reAuthenticateUser(
            FirebaseUser user,
            String password,
            String newName,
            String newEmail) {

        String currentEmail =
                user.getEmail();

        if (currentEmail == null) {

            Toast.makeText(
                    this,
                    "Current email not available",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        btnSave.setEnabled(false);
        btnSave.setText("Verifying...");


        auth.signInWithEmailAndPassword(
                        currentEmail,
                        password
                )
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        updateNameAndSendEmailVerification(
                                user,
                                newName,
                                newEmail
                        );

                    } else {

                        btnSave.setEnabled(true);
                        btnSave.setText(
                                "Save Changes"
                        );

                        String error =
                                "Verification failed";

                        if (task.getException() != null) {

                            error =
                                    task.getException()
                                            .getMessage();
                        }

                        Toast.makeText(
                                EditProfileActivity.this,
                                error,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }


    // =========================================================
    // UPDATE NAME + SEND EMAIL VERIFICATION
    // =========================================================

    private void updateNameAndSendEmailVerification(
            FirebaseUser user,
            String newName,
            String newEmail) {

        btnSave.setText("Saving...");


        UserProfileChangeRequest profileUpdate =
                new UserProfileChangeRequest.Builder()
                        .setDisplayName(newName)
                        .build();


        user.updateProfile(profileUpdate)
                .addOnCompleteListener(nameTask -> {

                    if (!nameTask.isSuccessful()) {

                        btnSave.setEnabled(true);
                        btnSave.setText(
                                "Save Changes"
                        );

                        Toast.makeText(
                                this,
                                "Failed to update name",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }


                    // Save photo too
                    savePhotoLocally();


                    // -----------------------------------------
                    // Send email verification
                    // -----------------------------------------

                    btnSave.setText(
                            "Sending verification..."
                    );


                    user.verifyBeforeUpdateEmail(newEmail)
                            .addOnCompleteListener(
                                    emailTask -> {

                                        if (emailTask.isSuccessful()) {

                                            pendingEmail =
                                                    newEmail;

                                            btnSave.setEnabled(
                                                    false
                                            );

                                            btnSave.setText(
                                                    "Verification Pending"
                                            );

                                            editEmail.setText(
                                                    newEmail
                                            );


                                            new AlertDialog.Builder(
                                                    EditProfileActivity.this
                                            )
                                                    .setTitle(
                                                            "Check Your Email"
                                                    )
                                                    .setMessage(
                                                            "A verification link has been sent to:\n\n"
                                                                    + newEmail
                                                                    + "\n\n"
                                                                    + "Open your email and click the verification link "
                                                                    + "to complete the email change."
                                                    )
                                                    .setPositiveButton(
                                                            "OK",
                                                            null
                                                    )
                                                    .setCancelable(
                                                            false
                                                    )
                                                    .show();


                                            startVerificationCheck();


                                        } else {

                                            btnSave.setEnabled(
                                                    true
                                            );

                                            btnSave.setText(
                                                    "Save Changes"
                                            );


                                            String error =
                                                    emailTask.getException() != null
                                                            ? emailTask
                                                            .getException()
                                                            .getMessage()
                                                            : "Email verification failed";


                                            new AlertDialog.Builder(
                                                    EditProfileActivity.this
                                            )
                                                    .setTitle(
                                                            "Email Change Failed"
                                                    )
                                                    .setMessage(
                                                            error
                                                    )
                                                    .setPositiveButton(
                                                            "OK",
                                                            null
                                                    )
                                                    .show();
                                        }
                                    });
                });
    }


    // =========================================================
    // UPDATE NAME ONLY / PHOTO
    // =========================================================

    private void updateNameOnly(
            FirebaseUser user,
            String newName) {

        String oldName =
                user.getDisplayName();


        // -----------------------------
        // Check whether anything changed
        // -----------------------------

        boolean nameChanged =
                oldName == null ||
                        !newName.equals(oldName);

        boolean photoChanged =
                selectedPhotoUri != null;


        if (!nameChanged &&
                !photoChanged) {

            Toast.makeText(
                    this,
                    "No changes made",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        btnSave.setEnabled(false);
        btnSave.setText("Saving...");


        // -----------------------------
        // If only photo changed
        // -----------------------------

        if (!nameChanged &&
                photoChanged) {

            savePhotoLocally();

            Toast.makeText(
                    this,
                    "Profile photo updated successfully",
                    Toast.LENGTH_SHORT
            ).show();

            setResult(RESULT_OK);
            finish();

            return;
        }


        // -----------------------------
        // Update name
        // -----------------------------

        UserProfileChangeRequest profileUpdate =
                new UserProfileChangeRequest.Builder()
                        .setDisplayName(newName)
                        .build();


        user.updateProfile(profileUpdate)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        // Save selected photo too
                        savePhotoLocally();


                        Toast.makeText(
                                this,
                                "Profile updated successfully",
                                Toast.LENGTH_SHORT
                        ).show();


                        setResult(RESULT_OK);

                        finish();

                    } else {

                        btnSave.setEnabled(true);

                        btnSave.setText(
                                "Save Changes"
                        );


                        String error =
                                task.getException() != null
                                        ? task.getException()
                                        .getMessage()
                                        : "Failed to update profile";


                        Toast.makeText(
                                this,
                                error,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }


    // =========================================================
    // EMAIL VERIFICATION CHECK
    // =========================================================

    private void startVerificationCheck() {

        verificationHandler.postDelayed(
                new Runnable() {

                    @Override
                    public void run() {

                        FirebaseUser user =
                                auth.getCurrentUser();

                        if (user == null) {
                            return;
                        }


                        user.reload()
                                .addOnCompleteListener(task -> {

                                    if (task.isSuccessful()) {

                                        FirebaseUser updatedUser =
                                                auth.getCurrentUser();


                                        if (updatedUser != null) {

                                            String currentEmail =
                                                    updatedUser.getEmail();


                                            if (currentEmail != null
                                                    && pendingEmail != null
                                                    && currentEmail
                                                    .trim()
                                                    .equalsIgnoreCase(
                                                            pendingEmail
                                                                    .trim()
                                                    )) {

                                                editEmail.setText(
                                                        currentEmail
                                                );


                                                btnSave.setEnabled(
                                                        true
                                                );

                                                btnSave.setText(
                                                        "Save Changes"
                                                );


                                                pendingEmail = "";


                                                new AlertDialog.Builder(
                                                        EditProfileActivity.this
                                                )
                                                        .setTitle(
                                                                "Email Updated Successfully"
                                                        )
                                                        .setMessage(
                                                                "Your email has been successfully changed to:\n\n"
                                                                        + currentEmail
                                                        )
                                                        .setPositiveButton(
                                                                "OK",
                                                                null
                                                        )
                                                        .show();


                                                return;
                                            }
                                        }
                                    }


                                    verificationHandler.postDelayed(
                                            this,
                                            3000
                                    );
                                });
                    }

                },
                3000
        );
    }


    // =========================================================
    // DESTROY
    // =========================================================

    @Override
    protected void onDestroy() {

        verificationHandler
                .removeCallbacksAndMessages(null);

        super.onDestroy();
    }
}