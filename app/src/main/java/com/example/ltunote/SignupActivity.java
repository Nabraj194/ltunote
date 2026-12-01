package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    private TextInputEditText etName, etStudentId, etEmail, etPassword, etConfirmPassword;
    private MaterialButton btnCreateAccount;
    private TextView tvBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.et_name);
        etStudentId = findViewById(R.id.et_student_id);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnCreateAccount = findViewById(R.id.btn_create_account);
        tvBackToLogin = findViewById(R.id.tv_back_to_login);

        btnCreateAccount.setOnClickListener(v -> handleSignup());
        tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void handleSignup() {
        String name = textOf(etName);
        String studentId = textOf(etStudentId);
        String email = textOf(etEmail);
        String password = textOf(etPassword);
        String confirmPassword = textOf(etConfirmPassword);

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(studentId)
                || TextUtils.isEmpty(email) || TextUtils.isEmpty(password)
                || TextUtils.isEmpty(confirmPassword)) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        btnCreateAccount.setEnabled(false);

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            saveUserProfile(name, studentId, email);
                        } else {
                            btnCreateAccount.setEnabled(true);
                            String errorMessage = task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Account creation failed";

                            if (errorMessage != null && errorMessage.contains("already in use")) {
                                Toast.makeText(SignupActivity.this,
                                        "An account already exists for this email. Try signing in instead.",
                                        Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(SignupActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                });
    }

    private void saveUserProfile(String name, String studentId, String email) {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            btnCreateAccount.setEnabled(true);
            return;
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put("name", name);
        userData.put("studentId", studentId);
        userData.put("email", email);
        userData.put("role", "student");

        firestore.collection("users")
                .document(currentUser.getUid())
                .set(userData)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        sendVerificationEmail(currentUser);
                    } else {
                        btnCreateAccount.setEnabled(true);
                        Toast.makeText(this, "Account created, but profile save failed. "
                                + "You can still log in.", Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    // Sends Firebase's built-in verification link to the email the student just entered.
    // Until they click it, MainActivity's login flow will block them from continuing.
    private void sendVerificationEmail(FirebaseUser currentUser) {
        currentUser.sendEmailVerification()
                .addOnCompleteListener(task -> {
                    btnCreateAccount.setEnabled(true);

                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Account created! Check your email for a verification link before signing in.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this,
                                "Account created, but the verification email couldn't be sent. "
                                        + "You can request one again from the login screen.",
                                Toast.LENGTH_LONG).show();
                    }

                    // Sign out here — they shouldn't be treated as logged in until verified.
                    firebaseAuth.signOut();
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}