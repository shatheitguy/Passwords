package com.hegocre.nextcloudpasswords.databases

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.databases.folderdatabase.FolderDatabaseDao
import com.hegocre.nextcloudpasswords.databases.passworddatabase.PasswordDatabaseDao
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.databases.tagdatabase.TagDatabaseDao
import kotlinx.serialization.json.Json

@Database(
    entities = [Folder::class, Password::class, Tag::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 2, to = 3, spec = AppDatabase.DeleteFaviconsMigration::class),
        AutoMigration(from = 3, to = 4)
    ]
)
@TypeConverters(AppDatabase.Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val passwordDao: PasswordDatabaseDao
    abstract val folderDao: FolderDatabaseDao
    abstract val tagDao: TagDatabaseDao

    class Converters {
        @TypeConverter
        fun fromStringList(value: List<String>?): String? = value?.let { Json.encodeToString(it) }

        @TypeConverter
        fun toStringList(value: String?): List<String>? = value?.let { Json.decodeFromString(it) }
    }

    @DeleteTable(tableName = "favicons")
    class DeleteFaviconsMigration : AutoMigrationSpec

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            synchronized(this) {
                var tempInstance = instance
                if (tempInstance == null) {
                    tempInstance = Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "password.db"
                    )
                        // Only version 1 has no migration. Never erase newer ones, because
                        // without a server this is the only place where the entries are.
                        .fallbackToDestructiveMigrationFrom(true, 1)
                        .build()

                    instance = tempInstance
                }

                return tempInstance
            }
        }
    }
}