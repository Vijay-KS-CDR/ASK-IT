package com.example.uniquemessage;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.uniquemessage.ai.TranslationRepository;
import com.example.uniquemessage.ai.TranslationService;
import com.example.uniquemessage.data.ChatViewModel;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_ADDRESS = "extra_address";
    public static final String EXTRA_NAME = "extra_name";
    public static final String EXTRA_INITIALS = "extra_initials";
    public static final String EXTRA_AVATAR_COLOR = "extra_avatar_color";

    private static final int REQUEST_IMAGE_PICK = 1001;

    private MessageAdapter adapter;
    private RecyclerView rvMessages;
    private ChatViewModel viewModel;

    private Message pendingMessageForAction;
    private int pendingMessagePosition = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        String address = getIntent().getStringExtra(EXTRA_ADDRESS);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        String initials = getIntent().getStringExtra(EXTRA_INITIALS);
        int avatarColor = getIntent().getIntExtra(EXTRA_AVATAR_COLOR, R.color.avatar_purple);

        TextView tvName = findViewById(R.id.tvHeaderName);
        TextView tvHandle = findViewById(R.id.tvHeaderHandle);
        TextView tvAvatar = findViewById(R.id.tvHeaderAvatar);

        if (!TextUtils.isEmpty(name)) {
            tvName.setText(name);
            tvHandle.setText(address != null ? address : "");
            tvAvatar.setText(initials != null ? initials : "");
            ConversationAdapter.tintAvatar(tvAvatar, this, avatarColor);
        } else if (!TextUtils.isEmpty(address)) {
            tvName.setText(address);
            tvHandle.setText(address);
            tvAvatar.setText(initials != null ? initials : "");
            ConversationAdapter.tintAvatar(tvAvatar, this, avatarColor);
        }

        rvMessages = findViewById(R.id.rvMessages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        // Stack from end to keep latest messages at the bottom
        lm.setStackFromEnd(true);
        rvMessages.setLayoutManager(lm);

        adapter = new MessageAdapter((message, position) -> showMessageActions(message, position));
        rvMessages.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        if (address != null) {
            viewModel.init(address);
            viewModel.getMessages().observe(this, messages -> {
                adapter.submitList(messages);
                if (messages != null && !messages.isEmpty()) {
                    rvMessages.scrollToPosition(messages.size() - 1);
                }
            });
        }

        EditText etMessage = findViewById(R.id.etMessage);
        findViewById(R.id.btnSend).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    viewModel.sendMessage(this, text);
                    etMessage.setText("");
                } else {
                    androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.SEND_SMS}, 101);
                }
            }
        });

        findViewById(R.id.btnPlus).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            String[] mimetypes = {"image/*", "video/*", "audio/*"};
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimetypes);
            startActivityForResult(Intent.createChooser(intent, "Select Attachment"), REQUEST_IMAGE_PICK);
        });

        initTts();
    }

    private android.speech.tts.TextToSpeech tts;
    private void initTts() {
        tts = new android.speech.tts.TextToSpeech(this, status -> {
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                int res = tts.setLanguage(new java.util.Locale("ta", "IN"));
                if (res == android.speech.tts.TextToSpeech.LANG_MISSING_DATA || res == android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(new java.util.Locale("ta"));
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == REQUEST_IMAGE_PICK) {
                Uri uri = data.getData();
                if (uri != null) {
                    Toast.makeText(this, "Attachment selected: " + uri.getLastPathSegment(), Toast.LENGTH_SHORT).show();
                    viewModel.sendAttachmentMessage(uri.toString(), "attachment");
                }
            }
        }
    }

    private void explainMessageVoice(String smsText) {
        if (TextUtils.isEmpty(smsText)) return;

        Toast.makeText(this, "செயற்கை நுண்ணறிவு விளக்குகிறது...", Toast.LENGTH_SHORT).show();

        TranslationRepository.getInstance(this).explainInTamil(smsText, new TranslationService.TranslationCallback() {
            @Override
            public void onLoading() {
            }

            @Override
            public void onSuccess(String explainedText) {
                if (isDestroyed() || isFinishing()) return;
                Toast.makeText(ChatActivity.this, "🔊 " + explainedText, Toast.LENGTH_LONG).show();
                if (tts != null) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        tts.speak(explainedText, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "explain_voice");
                    } else {
                        tts.speak(explainedText, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null);
                    }
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isDestroyed() || isFinishing()) return;
                String err = !TextUtils.isEmpty(errorMessage) ? errorMessage : "விளக்கம் பெற முடியவில்லை.";
                Toast.makeText(ChatActivity.this, err, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMessageActions(Message message, int position) {
        pendingMessageForAction = message;
        pendingMessagePosition = position;

        MessageActionsBottomSheet sheet = new MessageActionsBottomSheet();
        if (message != null) {
            sheet.setCurrentClassification(message.classification);
        }
        sheet.setListener(new MessageActionsBottomSheet.Listener() {
            @Override
            public void onExplain() {
                if (pendingMessageForAction != null && pendingMessageForAction.text != null) {
                    explainMessageVoice(pendingMessageForAction.text);
                }
            }

            @Override
            public void onTranslate() {
                if (pendingMessageForAction != null) {
                    viewModel.translateMessage(pendingMessageForAction);
                }
            }

            @Override
            public void onMoveToBin() {
                if (pendingMessageForAction != null) {
                    viewModel.moveToBin(pendingMessageForAction);
                    Toast.makeText(ChatActivity.this, "Moved to Bin", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onRestoreToImportant() {
                if (pendingMessageForAction != null) {
                    viewModel.restoreToImportant(pendingMessageForAction);
                    Toast.makeText(ChatActivity.this, "Restored to Important", Toast.LENGTH_SHORT).show();
                }
            }
        });
        sheet.show(getSupportFragmentManager(), "message_actions");
    }
}
