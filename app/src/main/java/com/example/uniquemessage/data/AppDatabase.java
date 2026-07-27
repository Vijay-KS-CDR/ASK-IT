package com.example.uniquemessage.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.uniquemessage.Message;

@Database(entities = {Message.class, ConversationEntity.class}, version = 6, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract SmsDao smsDao();

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE messages ADD COLUMN classification TEXT DEFAULT 'IMPORTANT'");
            database.execSQL("ALTER TABLE messages ADD COLUMN movedToBinTime INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE messages ADD COLUMN isOtp INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS conversations (" +
                    "address TEXT NOT NULL PRIMARY KEY, " +
                    "threadId INTEGER NOT NULL DEFAULT 0, " +
                    "displayName TEXT, " +
                    "classification TEXT, " +
                    "userOverride INTEGER NOT NULL DEFAULT 0, " +
                    "lastUpdated INTEGER NOT NULL DEFAULT 0, " +
                    "movedToBinTime INTEGER NOT NULL DEFAULT 0)");
        }
    };

    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE conversations ADD COLUMN primaryCategory TEXT DEFAULT 'General'");
            database.execSQL("ALTER TABLE conversations ADD COLUMN confidenceScore INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE conversations ADD COLUMN explanation TEXT DEFAULT ''");
        }
    };

    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE conversations ADD COLUMN isImportant INTEGER NOT NULL DEFAULT 1");
            database.execSQL("ALTER TABLE conversations ADD COLUMN matchedSender TEXT DEFAULT ''");
            database.execSQL("ALTER TABLE conversations ADD COLUMN matchedKeywords TEXT DEFAULT ''");
            database.execSQL("ALTER TABLE conversations ADD COLUMN regexMatches TEXT DEFAULT ''");
        }
    };

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "sms_database")
                            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
