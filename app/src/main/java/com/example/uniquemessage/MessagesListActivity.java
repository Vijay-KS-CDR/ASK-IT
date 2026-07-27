package com.example.uniquemessage;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.uniquemessage.data.BinSettingsManager;
import com.example.uniquemessage.data.MessagesListViewModel;
import com.example.uniquemessage.data.SmsDeletionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MessagesListActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int REQUEST_CODE_SET_DEFAULT_SMS = 101;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CONTACTS
    };

    private MessagesListViewModel viewModel;
    private List<Conversation> currentImportantConversations = new ArrayList<>();
    private List<Conversation> currentBinConversations = new ArrayList<>();

    private ConversationAdapter importantAdapter;
    private ConversationAdapter binAdapter;

    private RecyclerView rvConversations;
    private RecyclerView rvBinMessages;

    private TextView tabImportant;
    private TextView tabBin;
    private View containerEmptyBin;

    private TextView tvUnreadCount;
    private ProgressBar progressBar;
    private TextView tvEmptyState;

    public enum PendingAction {
        NONE,
        DELETE_CONVERSATION,
        EMPTY_BIN
    }

    private String currentQuery = "";
    private boolean isBinTabSelected = false;
    private PendingAction pendingAction = PendingAction.NONE;
    private String pendingAddress = null;

    private BinSettingsManager settingsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messages_list);

        settingsManager = new BinSettingsManager(this);

        tvUnreadCount = findViewById(R.id.tvUnreadCount);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        tabImportant = findViewById(R.id.tabImportant);
        tabBin = findViewById(R.id.tabBin);
        containerEmptyBin = findViewById(R.id.containerEmptyBin);

        rvConversations = findViewById(R.id.rvConversations);
        rvConversations.setLayoutManager(new LinearLayoutManager(this));

        // Important Conversation Adapter with Long Click Menu
        importantAdapter = new ConversationAdapter(
                conversation -> openChatActivity(conversation),
                conversation -> showConversationOptionsDialog(conversation, false)
        );
        rvConversations.setAdapter(importantAdapter);

        rvBinMessages = findViewById(R.id.rvBinMessages);
        rvBinMessages.setLayoutManager(new LinearLayoutManager(this));

        // Bin Conversation Adapter with Long Click Menu
        binAdapter = new ConversationAdapter(
                conversation -> openChatActivity(conversation),
                conversation -> showConversationOptionsDialog(conversation, true)
        );
        rvBinMessages.setAdapter(binAdapter);

        tabImportant.setOnClickListener(v -> selectTab(false));
        tabBin.setOnClickListener(v -> selectTab(true));

        findViewById(R.id.btnSettings).setOnClickListener(v -> showBinSettingsDialog());
        findViewById(R.id.btnAdd).setOnClickListener(v -> showNewMessageDialog());
        
        View btnEmptyBin = findViewById(R.id.btnEmptyBin);
        if (btnEmptyBin != null) {
            btnEmptyBin.setOnClickListener(v -> showEmptyBinConfirmationDialog());
        }

        EditText etSearch = findViewById(R.id.etSearchConversations);
        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    currentQuery = s != null ? s.toString() : "";
                    filter(currentQuery);
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        if (checkPermissions()) {
            initViewModel();
        } else {
            requestPermissions();
        }
    }

    private void openChatActivity(Conversation conversation) {
        if (conversation == null) return;
        Intent intent = new Intent(MessagesListActivity.this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_ADDRESS, conversation.address);
        intent.putExtra(ChatActivity.EXTRA_NAME, conversation.name);
        intent.putExtra(ChatActivity.EXTRA_INITIALS, conversation.initials);
        intent.putExtra(ChatActivity.EXTRA_AVATAR_COLOR, conversation.avatarColor);
        startActivity(intent);
    }

    private void showConversationOptionsDialog(Conversation conversation, boolean isBin) {
        if (conversation == null || conversation.address == null) return;

        String[] options;
        if (isBin) {
            options = new String[]{"Restore to Important", "Delete Conversation"};
        } else {
            options = new String[]{"Move to Bin", "Delete Conversation"};
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(conversation.name != null ? conversation.name : conversation.address);
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                if (isBin) {
                    viewModel.restoreConversationToImportant(conversation.address);
                    Toast.makeText(this, "Restored to Important", Toast.LENGTH_SHORT).show();
                } else {
                    viewModel.moveConversationToBin(conversation.address);
                    Toast.makeText(this, "Moved to Bin", Toast.LENGTH_SHORT).show();
                }
            } else if (which == 1) {
                showDeleteConversationDialog(conversation.address);
            }
        });
        builder.show();
    }

    private void showDeleteConversationDialog(String address) {
        android.util.Log.d("MessagesListActivity", "Delete requested for address: " + address);
        if (SmsDeletionManager.isDefaultSmsApp(this)) {
            android.util.Log.d("MessagesListActivity", "App is already default SMS app. Proceeding directly with deletion prompt.");
            new AlertDialog.Builder(this)
                    .setTitle("Delete Conversation")
                    .setMessage("Are you sure you want to delete this conversation and all its SMS messages from your device?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        if (viewModel != null) {
                            viewModel.deleteConversation(address);
                            Toast.makeText(this, "Conversation deleted", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            android.util.Log.d("MessagesListActivity", "App is NOT default SMS app. Launching system default SMS prompt directly...");
            pendingAction = PendingAction.DELETE_CONVERSATION;
            pendingAddress = address;
            SmsDeletionManager.promptSetDefaultSmsApp(this, REQUEST_CODE_SET_DEFAULT_SMS);
        }
    }

    private void showEmptyBinConfirmationDialog() {
        android.util.Log.d("MessagesListActivity", "Empty Bin requested");
        if (SmsDeletionManager.isDefaultSmsApp(this)) {
            android.util.Log.d("MessagesListActivity", "App is already default SMS app. Proceeding directly with Empty Bin prompt.");
            new AlertDialog.Builder(this)
                    .setTitle("Empty Bin")
                    .setMessage("Are you sure you want to permanently delete all SMS messages in Bin from your device?")
                    .setPositiveButton("Empty Bin", (dialog, which) -> {
                        if (viewModel != null) {
                            viewModel.emptyBin();
                            Toast.makeText(this, "Bin emptied", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            android.util.Log.d("MessagesListActivity", "App is NOT default SMS app. Launching system default SMS prompt directly...");
            pendingAction = PendingAction.EMPTY_BIN;
            pendingAddress = null;
            SmsDeletionManager.promptSetDefaultSmsApp(this, REQUEST_CODE_SET_DEFAULT_SMS);
        }
    }

    private void selectTab(boolean showBin) {
        this.isBinTabSelected = showBin;
        if (showBin) {
            tabBin.setBackgroundResource(R.drawable.bg_tab_selected);
            tabBin.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tabImportant.setBackgroundResource(R.drawable.bg_tab_unselected);
            tabImportant.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            if (containerEmptyBin != null) containerEmptyBin.setVisibility(View.VISIBLE);

            rvConversations.setVisibility(View.GONE);
            rvBinMessages.setVisibility(View.VISIBLE);
        } else {
            tabImportant.setBackgroundResource(R.drawable.bg_tab_selected);
            tabImportant.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tabBin.setBackgroundResource(R.drawable.bg_tab_unselected);
            tabBin.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            if (containerEmptyBin != null) containerEmptyBin.setVisibility(View.GONE);

            rvBinMessages.setVisibility(View.GONE);
            rvConversations.setVisibility(View.VISIBLE);
        }
        filter(currentQuery);
    }

    private void showBinSettingsDialog() {
        String[] settingsOptions = new String[]{
                "OTP Auto Move to Bin (" + settingsManager.getOtpAutoMoveLabel() + ")",
                "Bin Auto Delete (" + settingsManager.getAutoDeleteDaysLabel() + ")"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Settings");
        builder.setItems(settingsOptions, (dialog, whichOption) -> {
            if (whichOption == 0) {
                showOtpAutoMoveSettingDialog();
            } else if (whichOption == 1) {
                showBinAutoDeleteSettingDialog();
            }
        });
        builder.setNegativeButton("Close", null);
        builder.show();
    }

    private void showOtpAutoMoveSettingDialog() {
        int currentMins = settingsManager.getOtpAutoMoveMinutes();
        int currentIndex = BinSettingsManager.getOtpOptionIndex(currentMins);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("OTP Auto Move to Bin");
        builder.setSingleChoiceItems(BinSettingsManager.OTP_AUTO_MOVE_LABELS, currentIndex, (dialog, which) -> {
            int selectedMins = BinSettingsManager.OTP_AUTO_MOVE_OPTIONS[which];
            settingsManager.setOtpAutoMoveMinutes(selectedMins);
            Toast.makeText(this, "OTP Auto Move set to " + BinSettingsManager.OTP_AUTO_MOVE_LABELS[which], Toast.LENGTH_SHORT).show();
            dialog.dismiss();

            // Re-evaluate existing OTP conversations live with new setting
            if (viewModel != null) {
                viewModel.syncSmsDatabase();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showBinAutoDeleteSettingDialog() {
        int currentDays = settingsManager.getAutoDeleteDays();
        int currentIndex = BinSettingsManager.getOptionIndex(currentDays);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Bin Auto Delete");
        builder.setSingleChoiceItems(BinSettingsManager.AUTO_DELETE_LABELS, currentIndex, (dialog, which) -> {
            int selectedDays = BinSettingsManager.AUTO_DELETE_OPTIONS[which];
            settingsManager.setAutoDeleteDays(selectedDays);
            Toast.makeText(this, "Auto Delete set to " + BinSettingsManager.AUTO_DELETE_LABELS[which], Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showNewMessageDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("New Message");

        final EditText input = new EditText(this);
        input.setHint("Enter phone number");
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        input.setPadding(48, 32, 48, 32);
        builder.setView(input);

        builder.setPositiveButton("Start Chat", (dialog, which) -> {
            String address = input.getText().toString().trim();
            if (!address.isEmpty()) {
                String contactName = viewModel != null ? viewModel.getContactName(address) : address;
                String initials = (!contactName.isEmpty() && !contactName.startsWith("+") && !contactName.matches(".*\\d.*"))
                        ? String.valueOf(contactName.charAt(0)).toUpperCase()
                        : "#";
                int avatarColor = android.graphics.Color.parseColor("#9C27B0");

                Intent intent = new Intent(MessagesListActivity.this, ChatActivity.class);
                intent.putExtra(ChatActivity.EXTRA_ADDRESS, address);
                intent.putExtra(ChatActivity.EXTRA_NAME, contactName);
                intent.putExtra(ChatActivity.EXTRA_INITIALS, initials);
                intent.putExtra(ChatActivity.EXTRA_AVATAR_COLOR, avatarColor);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Please enter a phone number", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private boolean checkPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        boolean shouldShowRationale = false;
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
                shouldShowRationale = true;
                break;
            }
        }

        if (shouldShowRationale) {
            new AlertDialog.Builder(this)
                    .setTitle("Permissions Required")
                    .setMessage("This app needs SMS and Contacts permissions to function as a messaging app. Please grant them.")
                    .setPositiveButton("OK", (dialog, which) ->
                            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE))
                    .setNegativeButton("Cancel", (dialog, which) ->
                            Toast.makeText(this, "Permissions denied. App cannot function.", Toast.LENGTH_LONG).show())
                    .show();
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
                if (viewModel == null) {
                    initViewModel();
                } else {
                    viewModel.syncSmsDatabase();
                }
            } else {
                Toast.makeText(this, "READ_SMS permission is required to display SMS.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SET_DEFAULT_SMS) {
            android.util.Log.d("MessagesListActivity", "Default SMS request result: resultCode=" + resultCode);
            boolean isGranted = (resultCode == RESULT_OK) || SmsDeletionManager.isDefaultSmsApp(this);
            if (isGranted) {
                executePendingDeletion();
            } else {
                // Check once more with a 500ms delay in case system Telephony cache is propagating
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    if (SmsDeletionManager.isDefaultSmsApp(this)) {
                        executePendingDeletion();
                    } else if (pendingAction != PendingAction.NONE) {
                        android.util.Log.d("MessagesListActivity", "Default SMS role DECLINED / CANCELLED. Reason: User did not grant default SMS role.");
                        pendingAction = PendingAction.NONE;
                        pendingAddress = null;
                        Toast.makeText(this, "Deletion cancelled. Askit must be set as default SMS app to delete messages from your device.", Toast.LENGTH_LONG).show();
                    }
                }, 500);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            if (viewModel == null) {
                initViewModel();
            } else {
                viewModel.syncSmsDatabase();
            }
        }
        // In onResume, ONLY execute if default role is active. NEVER cancel pending actions in onResume!
        if (pendingAction != PendingAction.NONE && SmsDeletionManager.isDefaultSmsApp(this)) {
            executePendingDeletion();
        }
    }

    private void executePendingDeletion() {
        if (pendingAction == PendingAction.NONE) return;

        android.util.Log.d("MessagesListActivity", "Default SMS role GRANTED. Executing pending action: " + pendingAction);
        if (pendingAction == PendingAction.DELETE_CONVERSATION && pendingAddress != null) {
            String addressToDelete = pendingAddress;
            pendingAction = PendingAction.NONE;
            pendingAddress = null;
            if (viewModel != null) {
                viewModel.deleteConversation(addressToDelete);
                Toast.makeText(this, "Conversation deleted!", Toast.LENGTH_SHORT).show();
            }
        } else if (pendingAction == PendingAction.EMPTY_BIN) {
            pendingAction = PendingAction.NONE;
            pendingAddress = null;
            if (viewModel != null) {
                viewModel.emptyBin();
                Toast.makeText(this, "Bin emptied!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void initViewModel() {
        viewModel = new ViewModelProvider(this).get(MessagesListViewModel.class);

        progressBar.setVisibility(View.VISIBLE);
        viewModel.syncSmsDatabase();

        viewModel.getImportantConversations().observe(this, conversations -> {
            progressBar.setVisibility(View.GONE);
            currentImportantConversations = conversations != null ? conversations : new ArrayList<>();

            new Thread(() -> {
                boolean updated = false;
                for (Conversation c : currentImportantConversations) {
                    if (c != null && (c.name == null || c.name.equals(c.address))) {
                        String realName = viewModel.getContactName(c.address);
                        if (realName != null && !realName.equals(c.address)) {
                            c.name = realName;
                            updated = true;
                        }
                    }
                }
                if (updated) {
                    runOnUiThread(() -> filter(currentQuery));
                }
            }).start();

            filter(currentQuery);
            updateUnreadCount(currentImportantConversations);
            android.util.Log.d("MessagesListActivity", "[SMS_SYNC] UI refresh completed. Displayed conversations count = " + currentImportantConversations.size());
        });

        viewModel.getBinConversations().observe(this, conversations -> {
            currentBinConversations = conversations != null ? conversations : new ArrayList<>();

            new Thread(() -> {
                boolean updated = false;
                for (Conversation c : currentBinConversations) {
                    if (c != null && (c.name == null || c.name.equals(c.address))) {
                        String realName = viewModel.getContactName(c.address);
                        if (realName != null && !realName.equals(c.address)) {
                            c.name = realName;
                            updated = true;
                        }
                    }
                }
                if (updated) {
                    runOnUiThread(() -> filter(currentQuery));
                }
            }).start();

            filter(currentQuery);
        });
    }

    private void filter(String query) {
        String q = query != null ? query.toLowerCase(Locale.getDefault()).trim() : "";

        if (isBinTabSelected) {
            List<Conversation> filteredBin = new ArrayList<>();
            if (currentBinConversations != null) {
                for (Conversation c : currentBinConversations) {
                    if (q.isEmpty() ||
                            (c.name != null && c.name.toLowerCase(Locale.getDefault()).contains(q)) ||
                            (c.address != null && c.address.toLowerCase(Locale.getDefault()).contains(q)) ||
                            (c.lastMessage != null && c.lastMessage.toLowerCase(Locale.getDefault()).contains(q))) {
                        filteredBin.add(c);
                    }
                }
            }
            binAdapter.submitList(filteredBin);
            if (filteredBin.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
            }
        } else {
            List<Conversation> filteredConversations = new ArrayList<>();
            if (currentImportantConversations != null) {
                for (Conversation c : currentImportantConversations) {
                    if (q.isEmpty() ||
                            (c.name != null && c.name.toLowerCase(Locale.getDefault()).contains(q)) ||
                            (c.address != null && c.address.toLowerCase(Locale.getDefault()).contains(q)) ||
                            (c.lastMessage != null && c.lastMessage.toLowerCase(Locale.getDefault()).contains(q))) {
                        filteredConversations.add(c);
                    }
                }
            }
            importantAdapter.submitList(filteredConversations);
            if (filteredConversations.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
            }
        }
    }

    private void updateUnreadCount(List<Conversation> conversations) {
        if (tvUnreadCount == null || conversations == null) return;
        int totalUnread = 0;
        for (Conversation c : conversations) {
            totalUnread += c.unreadCount;
        }
        tvUnreadCount.setText(totalUnread + " unread");
    }
}
