package com.example.uniquemessage;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class ComposeSmsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        String address = "";

        if (intent != null) {
            Uri data = intent.getData();
            if (data != null) {
                address = data.getSchemeSpecificPart();
            }
            if ((address == null || address.isEmpty()) && intent.hasExtra(Intent.EXTRA_PHONE_NUMBER)) {
                address = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
            }
        }

        if (address != null && !address.trim().isEmpty()) {
            Intent chatIntent = new Intent(this, ChatActivity.class);
            chatIntent.putExtra(ChatActivity.EXTRA_ADDRESS, address.trim());
            chatIntent.putExtra(ChatActivity.EXTRA_NAME, address.trim());
            chatIntent.putExtra(ChatActivity.EXTRA_INITIALS, "#");
            chatIntent.putExtra(ChatActivity.EXTRA_AVATAR_COLOR, android.graphics.Color.parseColor("#9C27B0"));
            startActivity(chatIntent);
        } else {
            Intent listIntent = new Intent(this, MessagesListActivity.class);
            startActivity(listIntent);
        }

        finish();
    }
}
