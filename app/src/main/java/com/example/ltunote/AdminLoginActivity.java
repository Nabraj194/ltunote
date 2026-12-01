package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminLoginActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    private TextInputEditText etAdminEmail, etAdminPassword;
    private MaterialButton btnAdminLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        etAdminEmail = findViewById(R.id.et_admin_email);
        etAdminPassword = findViewById(R.id.et_admin_password);
        btnAdminLogin = findViewById(R.id.btn_admin_login);

        findViewById(R.id.tv_back_to_student_login).setOnClickListener(v -> finish());

        btnAdminLogin.setOnClickListener(v -> handleAdminLogin());
    }

    private void handleAdminLogin() {
        String email = etAdminEmail.getText() != null ? etAdminEmail.getText().toString().trim() : "";
        String password = etAdminPassword.getText() != null ? etAdminPassword.getText().toString().trim() : "";

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter both email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        btnAdminLogin.setEnabled(false);

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        btnAdminLogin.setEnabled(true);
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Sign in failed.";
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                        return;
                    }
                    verifyIsAdmin();
                });
    }

    // Password was correct, but we still need to confirm this account is
    // actually flagged as admin — otherwise any student could log in here.
    private void verifyIsAdmin() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    btnAdminLogin.setEnabled(true);

                    if (doc.exists() && "admin".equals(doc.getString("role"))) {
                        // TODO: once ready, re-enable OTP here instead of going straight in
                        startActivity(new Intent(this, AdminDashboardActivity.class));
                        finish();
                    } else {
                        // Correct password, but not an admin account — sign them back out
                        // so they don't stay half-authenticated in the wrong context.
                        firebaseAuth.signOut();
                        Toast.makeText(this,
                                "This account isn't authorized for admin access.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    btnAdminLogin.setEnabled(true);
                    firebaseAuth.signOut();
                    Toast.makeText(this, "Couldn't verify account: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}