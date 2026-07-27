package com.example.uniquemessage.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;

public class BinCleanupWorker extends Worker {

    public BinCleanupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Context context = getApplicationContext();
            BinSettingsManager settingsManager = new BinSettingsManager(context);
            int retentionDays = settingsManager.getAutoDeleteDays();

            SmsRepository repo = new SmsRepository(context);
            repo.processExpiredOtpConversations();

            if (retentionDays > 0) {
                long cutoffTime = System.currentTimeMillis() - (retentionDays * 86400000L);
                AppDatabase db = AppDatabase.getDatabase(context);
                if (SmsDeletionManager.isDefaultSmsApp(context)) {
                    List<String> binAddresses = db.smsDao().getBinConversationAddressesSync();
                    SmsDeletionManager.deleteBinConversationsFromSystem(context, binAddresses);
                }
                db.smsDao().deleteExpiredBinMessages(cutoffTime);
                db.smsDao().deleteExpiredBinConversations(cutoffTime);
            }
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.retry();
        }
    }
}
