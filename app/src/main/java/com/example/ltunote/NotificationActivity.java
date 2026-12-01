package com.example.ltunote;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NotificationActivity extends AppCompatActivity {

    private LinearLayout notificationContainer;

    private FirebaseFirestore db;

    private SharedPreferences preferences;

    private static final String PREF_NAME =
            "notification_preferences";

    private static final String LAST_SEEN =
            "last_seen_time";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_notifications);

        notificationContainer =
                findViewById(R.id.notification_container);

        db = FirebaseFirestore.getInstance();

        preferences =
                getSharedPreferences(
                        PREF_NAME,
                        MODE_PRIVATE
                );

        loadNotifications();

        /*
         * Opening this screen means the user
         * has seen the notifications.
         */
        markNotificationsAsSeen();
    }

    private void loadNotifications() {

        db.collection("notifications")
                .orderBy(
                        "createdAt",
                        Query.Direction.DESCENDING
                )
                .get()
                .addOnSuccessListener(
                        queryDocumentSnapshots -> {

                            notificationContainer.removeAllViews();

                            for (
                                    DocumentSnapshot document :
                                    queryDocumentSnapshots
                            ) {

                                createNotificationCard(
                                        document
                                );
                            }
                        }
                );
    }

    private void createNotificationCard(
            DocumentSnapshot document
    ) {

        String title =
                document.getString("title");

        String message =
                document.getString("message");

        String type =
                document.getString("type");

        String fileUrl =
                document.getString("fileUrl");

        String fileName =
                document.getString("fileName");

        Boolean hasFileValue =
                document.getBoolean("hasFile");

        boolean hasFile =
                hasFileValue != null
                        && hasFileValue;

        Timestamp timestamp =
                document.getTimestamp("createdAt");

        String dateText = "";

        if (timestamp != null) {

            Date date =
                    timestamp.toDate();

            SimpleDateFormat sdf =
                    new SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                    );

            dateText =
                    sdf.format(date);
        }

        LinearLayout card =
                new LinearLayout(this);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                20,
                18,
                20,
                18
        );

        card.setBackgroundColor(
                0xFFFFFFFF
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(
                0,
                0,
                0,
                15
        );

        card.setLayoutParams(cardParams);

        TextView tvTitle =
                new TextView(this);

        tvTitle.setText(
                title != null
                        ? title
                        : "Notification"
        );

        tvTitle.setTextSize(19);

        tvTitle.setTextColor(
                0xFF111111
        );

        tvTitle.setGravity(
                Gravity.START
        );

        TextView tvType =
                new TextView(this);

        tvType.setText(
                type != null
                        ? type
                        : "General"
        );

        tvType.setTextSize(13);

        tvType.setTextColor(
                0xFF1BA8E9
        );

        tvType.setPadding(
                0,
                5,
                0,
                5
        );

        TextView tvMessage =
                new TextView(this);

        tvMessage.setText(
                message != null
                        ? message
                        : ""
        );

        tvMessage.setTextSize(15);

        tvMessage.setTextColor(
                0xFF444444
        );

        tvMessage.setMaxLines(3);

        TextView tvDate =
                new TextView(this);

        tvDate.setText(dateText);

        tvDate.setTextSize(12);

        tvDate.setTextColor(
                0xFF888888
        );

        card.addView(tvTitle);
        card.addView(tvType);
        card.addView(tvMessage);

        if (hasFile) {

            TextView tvAttachment =
                    new TextView(this);

            tvAttachment.setText(
                    "📎 " +
                            (fileName != null
                                    ? fileName
                                    : "Attachment")
            );

            tvAttachment.setTextSize(13);

            tvAttachment.setTextColor(
                    0xFF1BA8E9
            );

            tvAttachment.setPadding(
                    0,
                    8,
                    0,
                    8
            );

            card.addView(tvAttachment);
        }

        card.addView(tvDate);

        /*
         * Make the entire notification clickable.
         */
        card.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            NotificationActivity.this,
                            NotificationDetailActivity.class
                    );

            intent.putExtra(
                    "title",
                    title
            );

            intent.putExtra(
                    "message",
                    message
            );

            intent.putExtra(
                    "type",
                    type
            );

            intent.putExtra(
                    "fileUrl",
                    fileUrl
            );

            intent.putExtra(
                    "fileName",
                    fileName
            );

            intent.putExtra(
                    "hasFile",
                    hasFile
            );

            startActivity(intent);
        });

        notificationContainer.addView(card);
    }

    private void markNotificationsAsSeen() {

        preferences.edit()
                .putLong(
                        LAST_SEEN,
                        System.currentTimeMillis()
                )
                .apply();
    }
}