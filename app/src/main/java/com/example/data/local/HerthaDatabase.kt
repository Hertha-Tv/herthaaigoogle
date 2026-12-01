package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class HerthaTypeConverters {
    @TypeConverter
    fun fromProviderType(value: ProviderType): String = value.name

    @TypeConverter
    fun toProviderType(value: String): ProviderType =
        runCatching { ProviderType.valueOf(value) }.getOrDefault(ProviderType.M3U)

    @TypeConverter
    fun fromContentType(value: ContentType): String = value.name

    @TypeConverter
    fun toContentType(value: String): ContentType =
        runCatching { ContentType.valueOf(value) }.getOrDefault(ContentType.LIVE)

    @TypeConverter
    fun fromRecordingStatus(value: RecordingStatus): String = value.name

    @TypeConverter
    fun toRecordingStatus(value: String): RecordingStatus =
        runCatching { RecordingStatus.valueOf(value) }.getOrDefault(RecordingStatus.SCHEDULED)
}

@Database(
    entities = [
        UserProfileEntity::class,
        IptvProviderEntity::class,
        ChannelEntity::class,
        EpgProgramEntity::class,
        RecordingEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(HerthaTypeConverters::class)
abstract class HerthaDatabase : RoomDatabase() {
    abstract fun dao(): HerthaDao

    companion object {
        @Volatile
        private var INSTANCE: HerthaDatabase? = null

        fun getInstance(context: Context): HerthaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HerthaDatabase::class.java,
                    "hertha_one_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
