package com.example.ltunote;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.facebook.CallbackManager;
import com.facebook.FacebookCallback;
import com.facebook.FacebookException;
import com.facebook.login.LoginManager;
import com.facebook.login.LoginResult;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FacebookAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn, btnFacebookSignIn;
    private TextView tvForgotPassword, tvSignup, tvAdminLogin;

    private GoogleSignInClient googleSignInClient;
    private CallbackManager facebookCallbackManager;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    firebaseAuthWithGoogle(account.getIdToken());
                } catch (ApiException e) {
                    Toast.makeText(this, "Google sign-in failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnGoogleSignIn = findViewById(R.id.btn_google_signin);
        btnFacebookSignIn = findViewById(R.id.btn_facebook_signin);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
        tvSignup = findViewById(R.id.tv_signup);
        tvAdminLogin = findViewById(R.id.tv_admin_login);

        btnLogin.setOnClickListener(v -> handleLogin());
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        tvSignup.setOnClickListener(v -> startActivity(new Intent(this, SignupActivity.class)));
        tvAdminLogin.setOnClickListener(v -> startActivity(new Intent(this, AdminLoginActivity.class)));

        setupGoogleSignIn();
        setupFacebookSignIn();

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null && user.isEmailVerified()) {
            startActivity(new Intent(this, FacultyActivity.class));
            finish();
        }
    }

    // ---------------- EMAIL / PASSWORD LOGIN ----------------

    private void handleLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter both email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnLogin.setEnabled(true);

                    if (!task.isSuccessful()) {
                        String errorMessage = task.getException() != null
                                ? task.getException().getMessage() : "Login failed";
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        return;
                    }

                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user == null) return;

                    if (!user.isEmailVerified()) {
                        user.reload().addOnCompleteListener(reloadTask -> {
                            if (firebaseAuth.getCurrentUser() != null
                                    && firebaseAuth.getCurrentUser().isEmailVerified()) {
                                startActivity(new Intent(this, FacultyActivity.class));
                                finish();
                            } else {
                                showUnverifiedDialog(user);
                            }
                        });
                    } else {
                        startActivity(new Intent(this, FacultyActivity.class));
                        finish();
                    }
                });
    }

    private void showUnverifiedDialog(FirebaseUser user) {
        new AlertDialog.Builder(this)
                .setTitle("Email not verified")
                .setMessage("Please verify your email before signing in. Check your inbox for the link we sent, or resend it below.")
                .setPositiveButton("Resend email", (dialog, which) -> {
                    user.sendEmailVerification().addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Verification email sent.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Couldn't send email. Try again shortly.", Toast.LENGTH_LONG).show();
                        }
                        firebaseAuth.signOut();
                    });
                })
                .setNegativeButton("Cancel", (dialog, which) -> firebaseAuth.signOut())
                .setCancelable(false)
                .show();
    }

    private void showForgotPasswordDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter your account email");
        input.setText(etEmail.getText() != null ? etEmail.getText().toString().trim() : "");

        new AlertDialog.Builder(this)
                .setTitle("Reset your password")
                .setMessage("We'll send a password reset link to your email.")
                .setView(input)
                .setPositiveButton("Send link", (dialog, which) -> {
                    String email = input.getText().toString().trim();
                    if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        Toast.makeText(this, "Enter a valid email address.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    firebaseAuth.sendPasswordResetEmail(email)
                            .addOnCompleteListener(task -> Toast.makeText(this,
                                    "If an account exists for that email, a reset link has been sent.",
                                    Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------- GOOGLE SIGN-IN ----------------

    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);

        btnGoogleSignIn.setOnClickListener(v ->
                googleSignInLauncher.launch(googleSignInClient.getSignInIntent()));
    }

    private void firebaseAuthWithGoogle(String idToken) {
        com.google.firebase.auth.AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        onSocialLoginSuccess();
                    } else {
                        Toast.makeText(this, "Google sign-in failed: "
                                        + (task.getException() != null ? task.getException().getMessage() : ""),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ---------------- FACEBOOK LOGIN ----------------

    private void setupFacebookSignIn() {
        facebookCallbackManager = CallbackManager.Factory.create();

        btnFacebookSignIn.setOnClickListener(v ->
                LoginManager.getInstance().logInWithReadPermissions(this, Arrays.asList("email", "public_profile")));

        LoginManager.getInstance().registerCallback(facebookCallbackManager, new FacebookCallback<LoginResult>() {
            @Override
            public void onSuccess(LoginResult loginResult) {
                firebaseAuthWithFacebook(loginResult.getAccessToken().getToken());
            }

            @Override
            public void onCancel() {
                Toast.makeText(MainActivity.this, "Facebook sign-in cancelled.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(FacebookException error) {
                Toast.makeText(MainActivity.this, "Facebook sign-in failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void firebaseAuthWithFacebook(String token) {
        com.google.firebase.auth.AuthCredential credential = FacebookAuthProvider.getCredential(token);
        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        onSocialLoginSuccess();
                    } else {
                        Toast.makeText(this, "Facebook sign-in failed: "
                                        + (task.getException() != null ? task.getException().getMessage() : ""),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        facebookCallbackManager.onActivityResult(requestCode, resultCode, data);
    }

    // ---------------- SHARED: first-time social sign-in profile creation ----------------

    private void onSocialLoginSuccess() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return;

        String uid = user.getUid();
        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        goToFaculty();
                    } else {
                        createProfileForSocialUser(user);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Signed in, but couldn't check profile: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    goToFaculty();
                });
    }

    private void createProfileForSocialUser(FirebaseUser user) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("name", user.getDisplayName() != null ? user.getDisplayName() : "");
        userData.put("email", user.getEmail() != null ? user.getEmail() : "");
        userData.put("studentId", "");
        userData.put("role", "student");

        firestore.collection("users").document(user.getUid())
                .set(userData)
                .addOnCompleteListener(task -> goToFaculty());
    }

    private void goToFaculty() {
        startActivity(new Intent(this, FacultyActivity.class));
        finish();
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