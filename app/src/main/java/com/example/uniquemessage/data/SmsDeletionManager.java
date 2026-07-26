package com.example.uniquemessage.data;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Telephony;
import android.util.Log;

import java.util.List;

public class SmsDeletionManager {

    private static final String TAG = "SmsDeletionManager";

    public static boolean isDefaultSmsApp(Context context) {
        if (context == null) {
            logDebug("isDefaultSmsApp check failed: Context is null.");
            return false;
        }

        String currentAppPackage = context.getPackageName();
        String defaultSmsPackage = "";
        boolean isDefault = false;

        try {
            defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(context);
            if (defaultSmsPackage == null) defaultSmsPackage = "";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                RoleManager roleManager = (RoleManager) context.getSystemService(Context.ROLE_SERVICE);
                if (roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                    isDefault = true;
                }
            }

            if (!isDefault && !defaultSmsPackage.isEmpty()) {
                if (currentAppPackage.equalsIgnoreCase(defaultSmsPackage.trim())) {
                    isDefault = true;
                }
            }
        } catch (Throwable e) {
            logError("Error checking default SMS app", e);
        }

        logDebug("Current default SMS package: '" + defaultSmsPackage + "' | Current app package: '" + currentAppPackage + "' | Is default SMS app? " + isDefault);
        return isDefault;
    }

    public static void promptSetDefaultSmsApp(Activity activity, int requestCode) {
        if (activity == null) return;
        logDebug("Default SMS request launched for Activity: " + activity.getClass().getSimpleName());
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                RoleManager roleManager = (RoleManager) activity.getSystemService(Context.ROLE_SERVICE);
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS);
                    activity.startActivityForResult(intent, requestCode);
                    return;
                }
            }
            Intent intent = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
            intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, activity.getPackageName());
            activity.startActivityForResult(intent, requestCode);
        } catch (Throwable e) {
            logError("Error prompting default SMS app screen", e);
        }
    }

    public static void promptSetDefaultSmsApp(Activity activity) {
        promptSetDefaultSmsApp(activity, 101);
    }

    public static int deleteConversationFromSystem(Context context, String address) {
        if (context == null || address == null || address.trim().isEmpty()) {
            logDebug("Deletion failed: Invalid arguments (context or address null/empty).");
            return 0;
        }

        logDebug("Deletion started for address: " + address);
        if (!isDefaultSmsApp(context)) {
            logWarning("Deletion failed: Reason: App is not default SMS app.");
            return 0;
        }

        try {
            ContentResolver cr = context.getContentResolver();
            String cleanAddress = address.trim();
            int deletedCount = cr.delete(Telephony.Sms.CONTENT_URI, Telephony.Sms.ADDRESS + " = ?", new String[]{cleanAddress});
            logDebug("Deletion successful: Deleted " + deletedCount + " SMS messages from system provider for address: " + cleanAddress);
            return deletedCount;
        } catch (Throwable e) {
            logError("Deletion failed for address '" + address + "'. Reason: " + e.getMessage(), e);
            return 0;
        }
    }

    public static int deleteBinConversationsFromSystem(Context context, List<String> binAddresses) {
        logDebug("Empty Bin requested for " + (binAddresses != null ? binAddresses.size() : 0) + " Bin addresses.");
        if (context == null || binAddresses == null || binAddresses.isEmpty()) {
            logDebug("Empty Bin cancelled: No Bin addresses to delete.");
            return 0;
        }
        if (!isDefaultSmsApp(context)) {
            logWarning("Empty Bin failed: Reason: App is not default SMS app.");
            return 0;
        }

        int totalDeleted = 0;
        for (String addr : binAddresses) {
            if (addr != null && !addr.trim().isEmpty()) {
                totalDeleted += deleteConversationFromSystem(context, addr);
            }
        }
        logDebug("Deletion successful: Empty Bin total " + totalDeleted + " SMS messages deleted from system provider.");
        return totalDeleted;
    }

    private static void logDebug(String message) {
        try {
            Log.d(TAG, message);
        } catch (Throwable ignored) {}
    }

    private static void logWarning(String message) {
        try {
            Log.w(TAG, message);
        } catch (Throwable ignored) {}
    }

    private static void logError(String message, Throwable t) {
        try {
            Log.e(TAG, message, t);
        } catch (Throwable ignored) {}
    }
}
