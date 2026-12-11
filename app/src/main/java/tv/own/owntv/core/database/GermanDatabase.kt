package tv.own.owntv.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.ContentType
import tv.own.owntv.core.model.EpgProgramEntity
import tv.own.owntv.core.model.IptvProviderEntity
import tv.own.owntv.core.model.ProfileFavoriteEntity
import tv.own.owntv.core.model.ProfileWatchProgressEntity
import tv.own.owntv.core.model.ProviderType
import tv.own.owntv.core.model.RecordingEntity
import tv.own.owntv.core.model.RecordingStatus
import tv.own.owntv.core.model.UserProfileEntity

class GermanTypeConverters {
    @TypeConverter fun fromProviderType(value: ProviderType): String = value.name
    @TypeConverter fun toProviderType(value: String): ProviderType =
        runCatching { ProviderType.valueOf(value) }.getOrDefault(ProviderType.M3U)

    @TypeConverter fun fromContentType(value: ContentType): String = value.name
    @TypeConverter fun toContentType(value: String): ContentType =
        runCatching { ContentType.valueOf(value) }.getOrDefault(ContentType.LIVE)

    @TypeConverter fun fromRecordingStatus(value: RecordingStatus): String = value.name
    @TypeConverter fun toRecordingStatus(value: String): RecordingStatus =
        runCatching { RecordingStatus.valueOf(value) }.getOrDefault(RecordingStatus.SCHEDULED)
}

@Dao
interface GermanDao {
    // Profiles
    @Query("SELECT * FROM user_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)

    @Query("UPDATE user_profiles SET isActive = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun setActiveProfile(profileId: Long)

    @Query("UPDATE user_profiles SET avatarKey = :avatarKey WHERE id = :profileId")
    suspend fun updateProfileAvatar(profileId: Long, avatarKey: String)

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    // Providers
    @Query("SELECT * FROM iptv_providers ORDER BY id DESC")
    fun observeProviders(): Flow<List<IptvProviderEntity>>

    @Query("SELECT * FROM iptv_providers")
    suspend fun getProvidersOnce(): List<IptvProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: IptvProviderEntity): Long

    @Update
    suspend fun updateProvider(provider: IptvProviderEntity)

    @Query("DELETE FROM iptv_providers WHERE id = :providerId")
    suspend fun deleteProvider(providerId: Long)

    // Channels / movies / series (bounded queries keep the stick fast)
    @Query("SELECT * FROM channels WHERE contentType = 'LIVE' ORDER BY name ASC")
    fun observeLiveChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType = 'MOVIE' ORDER BY addedAtMillis DESC, name ASC")
    fun observeMovies(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType = 'SERIES' ORDER BY addedAtMillis DESC, seriesName ASC, seasonNumber ASC, episodeNumber ASC")
    fun observeSeriesEpisodes(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType IN ('MOVIE', 'SERIES') ORDER BY addedAtMillis DESC LIMIT 1000")
    fun observeStreamingPlatformItems(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType IN ('MOVIE', 'SERIES') ORDER BY addedAtMillis DESC, id DESC LIMIT 30")
    fun observeNewestMedia(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType = 'MOVIE' ORDER BY addedAtMillis DESC, id DESC LIMIT 25")
    fun observeNewestMovies(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE contentType = 'SERIES' ORDER BY addedAtMillis DESC, id DESC LIMIT 25")
    fun observeNewestSeries(): Flow<List<ChannelEntity>>

    @Query("SELECT DISTINCT groupTitle FROM channels WHERE contentType = 'LIVE' AND groupTitle != ''")
    fun observeLiveCategories(): Flow<List<String>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Query("SELECT * FROM channels WHERE contentType = 'LIVE'")
    suspend fun getLiveChannelsOnce(): List<ChannelEntity>

    @Query("SELECT * FROM channels")
    suspend fun getAllChannelsOnce(): List<ChannelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE providerId = :providerId")
    suspend fun deleteChannelsByProvider(providerId: Long)

    @Query("UPDATE channels SET imdbId = CASE WHEN :imdbId != '' THEN :imdbId ELSE imdbId END, imdbRating = CASE WHEN :imdbRating != '' THEN :imdbRating ELSE imdbRating END, logoUrl = CASE WHEN :posterUrl != '' THEN :posterUrl ELSE logoUrl END, plot = CASE WHEN :plot != '' THEN :plot ELSE plot END, releaseYear = CASE WHEN :year != '' THEN :year ELSE releaseYear END WHERE id = :channelId")
    suspend fun updateChannelMetadata(channelId: Long, imdbId: String, imdbRating: String, posterUrl: String, plot: String, year: String)

    @Query("""
        UPDATE channels
        SET lastWatchedMillis = :timestamp,
            resumePositionMs = CASE
                WHEN :durationMs > 60000 AND :positionMs >= :durationMs - 60000 THEN 0
                WHEN :durationMs > 0 AND :durationMs <= 60000 AND :positionMs >= :durationMs * 0.95 THEN 0
                WHEN :positionMs > 0 THEN :positionMs
                ELSE resumePositionMs
            END,
            durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END
        WHERE id = :channelId
    """)
    suspend fun updateWatchProgress(channelId: Long, timestamp: Long, positionMs: Long, durationMs: Long)

    // Per-profile favorites & progress
    @Query("SELECT c.* FROM channels c JOIN profile_favorites f ON f.channelId = c.id WHERE f.profileId = :profileId ORDER BY c.name ASC")
    fun observeFavoriteChannels(profileId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT channelId FROM profile_favorites WHERE profileId = :profileId")
    fun observeFavoriteChannelIds(profileId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfileFavorite(favorite: ProfileFavoriteEntity)

    @Query("DELETE FROM profile_favorites WHERE profileId = :profileId AND channelId = :channelId")
    suspend fun deleteProfileFavorite(profileId: Long, channelId: Long)

    @Query("SELECT * FROM profile_watch_progress WHERE profileId = :profileId AND channelId = :channelId LIMIT 1")
    suspend fun getProfileProgress(profileId: Long, channelId: Long): ProfileWatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfileProgress(progress: ProfileWatchProgressEntity)

    @Query("SELECT c.* FROM channels c JOIN profile_watch_progress p ON p.channelId = c.id WHERE p.profileId = :profileId AND p.lastWatchedMillis > 0 AND p.resumePositionMs > 0 AND c.contentType IN ('MOVIE', 'SERIES') AND (p.durationMs <= 0 OR (p.durationMs <= 60000 AND p.resumePositionMs < p.durationMs * 0.95) OR (p.durationMs > 60000 AND p.resumePositionMs < p.durationMs - 60000)) ORDER BY p.lastWatchedMillis DESC LIMIT 20")
    fun observeRecentlyWatchedMediaForProfile(profileId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT c.* FROM channels c JOIN profile_watch_progress p ON p.channelId = c.id WHERE p.profileId = :profileId AND p.lastWatchedMillis > 0 ORDER BY p.lastWatchedMillis DESC LIMIT 20")
    fun observeRecentlyWatchedForProfile(profileId: Long): Flow<List<ChannelEntity>>

    @Query("DELETE FROM profile_favorites WHERE profileId = :profileId")
    suspend fun deleteProfileFavorites(profileId: Long)

    @Query("DELETE FROM profile_watch_progress WHERE profileId = :profileId")
    suspend fun deleteProfileProgress(profileId: Long)

    @Query("DELETE FROM profile_favorites WHERE channelId NOT IN (SELECT id FROM channels)")
    suspend fun deleteOrphanProfileFavorites()

    @Query("DELETE FROM profile_watch_progress WHERE channelId NOT IN (SELECT id FROM channels)")
    suspend fun deleteOrphanProfileProgress()

    @Query("SELECT * FROM profile_favorites")
    suspend fun getAllProfileFavorites(): List<ProfileFavoriteEntity>

    @Query("SELECT * FROM profile_watch_progress")
    suspend fun getAllProfileProgress(): List<ProfileWatchProgressEntity>

    @Query("SELECT * FROM channels WHERE id IN (SELECT channelId FROM profile_favorites UNION SELECT channelId FROM profile_watch_progress)")
    suspend fun getBackupChannels(): List<ChannelEntity>

    // EPG (bounded retention handled by the repository/ViewModel)
    @Query("SELECT * FROM epg_programs WHERE endTimeMillis > :nowMillis ORDER BY startTimeMillis ASC")
    fun observeUpcomingEpg(nowMillis: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE epgChannelId = :epgChannelId AND endTimeMillis > :nowMillis ORDER BY startTimeMillis ASC LIMIT 24")
    fun observeEpgForChannel(epgChannelId: String, nowMillis: Long): Flow<List<EpgProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpgPrograms(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE endTimeMillis < :cutoffMillis")
    suspend fun deleteOldEpg(cutoffMillis: Long)

    @Query("DELETE FROM epg_programs WHERE startTimeMillis > :afterMillis")
    suspend fun deleteFutureEpg(afterMillis: Long)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAllEpg()

    // Recordings
    @Query("SELECT * FROM recordings ORDER BY startTimeMillis DESC")
    fun observeRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Update
    suspend fun updateRecording(recording: RecordingEntity)

    @Query("UPDATE recordings SET status = :status, fileSizeBytes = :bytes WHERE id = :id")
    suspend fun updateRecordingStatus(id: Long, status: RecordingStatus, bytes: Long)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Long)

    @Query("SELECT * FROM recordings WHERE status = 'SCHEDULED' AND programTitle = :title AND startTimeMillis = :startMillis LIMIT 1")
    suspend fun findScheduledRecording(title: String, startMillis: Long): RecordingEntity?

    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    suspend fun findRecordingById(id: Long): RecordingEntity?
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_epg_programs_epgChannelId_startTimeMillis` ON `epg_programs` (`epgChannelId`, `startTimeMillis`)")
    }
}

@Database(
    entities = [
        UserProfileEntity::class,
        IptvProviderEntity::class,
        ChannelEntity::class,
        EpgProgramEntity::class,
        RecordingEntity::class,
        ProfileFavoriteEntity::class,
        ProfileWatchProgressEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(GermanTypeConverters::class)
abstract class GermanDatabase : RoomDatabase() {
    abstract fun dao(): GermanDao

    companion object {
        @Volatile
        private var INSTANCE: GermanDatabase? = null

        fun getInstance(context: Context): GermanDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GermanDatabase::class.java,
                    "hertha_one_db"
                )
                    .addMigrations(MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
