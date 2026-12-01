package com.example.ltunote;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class NotificationDetailActivity extends AppCompatActivity {

    private TextView tvTitle;
    private TextView tvType;
    private TextView tvMessage;
    private TextView tvFileName;

    private Button btnOpenFile;

    private String fileUrl;
    private boolean hasFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_notification_detail);

        tvTitle = findViewById(R.id.tv_detail_title);
        tvType = findViewById(R.id.tv_detail_type);
        tvMessage = findViewById(R.id.tv_detail_message);
        tvFileName = findViewById(R.id.tv_detail_file_name);

        btnOpenFile = findViewById(R.id.btn_open_file);

        String title =
                getIntent().getStringExtra("title");

        String type =
                getIntent().getStringExtra("type");

        String message =
                getIntent().getStringExtra("message");

        fileUrl =
                getIntent().getStringExtra("fileUrl");

        String fileName =
                getIntent().getStringExtra("fileName");

        hasFile =
                getIntent().getBooleanExtra(
                        "hasFile",
                        false
                );

        tvTitle.setText(
                title != null ? title : "Notification"
        );

        tvType.setText(
                type != null ? type : "General"
        );

        tvMessage.setText(
                message != null ? message : ""
        );

        if (hasFile
                && fileUrl != null
                && !fileUrl.isEmpty()) {

            tvFileName.setVisibility(View.VISIBLE);

            tvFileName.setText(
                    "📎 " +
                            (fileName != null
                                    ? fileName
                                    : "Attachment")
            );

            btnOpenFile.setVisibility(View.VISIBLE);

            btnOpenFile.setOnClickListener(v -> {

                try {

                    Intent intent =
                            new Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(fileUrl)
                            );

                    startActivity(intent);

                } catch (Exception e) {

                    Toast.makeText(
                            this,
                            "Cannot open this file",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });

        } else {

            tvFileName.setVisibility(View.GONE);
            btnOpenFile.setVisibility(View.GONE);
        }
    }
}