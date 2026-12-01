package com.example.ltunote;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.FirebaseFunctionsException;

import java.util.HashMap;
import java.util.Map;

public class AdminOtpActivity extends AppCompatActivity {

    private TextInputEditText etOtpCode;
    private MaterialButton btnVerifyOtp;
    private TextView tvResendCode;

    private FirebaseFunctions functions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_otp);

        functions = FirebaseFunctions.getInstance();

        etOtpCode = findViewById(R.id.et_otp_code);
        btnVerifyOtp = findViewById(R.id.btn_verify_otp);
        tvResendCode = findViewById(R.id.tv_resend_code);

        // A code was already sent by MainActivity right before opening this screen.
        btnVerifyOtp.setOnClickListener(v -> verifyCode());
        tvResendCode.setOnClickListener(v -> sendCode());
    }

    private void sendCode() {
        tvResendCode.setEnabled(false);
        functions.getHttpsCallable("sendAdminOtp").call()
                .addOnCompleteListener(task -> {
                    tvResendCode.setEnabled(true);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "A new code was sent to your email.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Couldn't send code: " + describeError(task.getException()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void verifyCode() {
        String code = etOtpCode.getText() != null ? etOtpCode.getText().toString().trim() : "";

        if (TextUtils.isEmpty(code) || code.length() != 6) {
            Toast.makeText(this, "Enter the 6-digit code.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnVerifyOtp.setEnabled(false);

        Map<String, Object> data = new HashMap<>();
        data.put("code", code);

        functions.getHttpsCallable("verifyAdminOtp").call(data)
                .addOnCompleteListener(task -> {
                    btnVerifyOtp.setEnabled(true);

                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Verified. Welcome, admin.", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(this, AdminDashboardActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, describeError(task.getException()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String describeError(Exception e) {
        if (e instanceof FirebaseFunctionsException) {
            FirebaseFunctionsException fe = (FirebaseFunctionsException) e;
            switch (fe.getCode()) {
                case DEADLINE_EXCEEDED: return "That code expired. Tap Resend for a new one.";
                case RESOURCE_EXHAUSTED: return "Too many wrong attempts. Please sign in again.";
                case INVALID_ARGUMENT: return "That code isn't correct. Try again.";
                default: return fe.getMessage() != null ? fe.getMessage() : "Verification failed.";
            }
        }
        return e != null && e.getMessage() != null ? e.getMessage() : "Something went wrong.";
    }
}