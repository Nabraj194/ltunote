package com.example.ltunote;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView btnGithub;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        btnBack = findViewById(R.id.btn_back);
        btnGithub = findViewById(R.id.btn_github);

        btnBack.setOnClickListener(v -> {
            finish();
        });

        btnGithub.setOnClickListener(v -> {

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/Nabraj194")
            );

            startActivity(intent);
        });
    }
}