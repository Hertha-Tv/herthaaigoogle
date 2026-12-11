package com.example.features.shell

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.ChannelEntity
import com.example.core.database.ContentType
import com.example.core.database.EpgProgramEntity
import com.example.core.database.HerthaDatabase
import com.example.core.database.IptvProviderEntity
import com.example.core.database.ProfileFavoriteEntity
import com.example.core.database.ProfileWatchProgressEntity
import com.example.core.database.RecordingEntity
import com.example.core.database.RecordingStatus
import com.example.core.database.UserProfileEntity
import com.example.core.content.HerthaMatchcenterData
import com.example.core.content.HerthaRepository
import com.example.core.content.IptvRepository
import com.example.core.content.LinkedStreamingPlatform
import com.example.core.content.StreamingWorlds
import com.example.core.content.BerlinWeather
import com.example.core.content.WeatherRepository
import com.example.core.content.YouTubeRepository
import com.example.core.content.YouTubeHistoryItem
import com.example.core.content.YouTubeVideoItem
import com.example.core.settings.AppPreferences
import com.example.core.settings.AppSettings
import com.example.core.settings.BufferProfile
import com.example.core.recording.RecordingAlarmReceiver
import com.example.core.recording.ReminderReceiver
import com.example.core.recording.StreamRecordingService
import com.example.core.settings.AdGuardManager
import com.example.core.settings.AdGuardVpnStatus
import com.example.core.sync.ReleaseInfo
import com.example.core.sync.UpdateDownloadState
import com.example.core.sync.UpdateManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HerthaOneViewModel(application: Application) : AndroidViewModel(application) {

    private val db = HerthaDatabase.getInstance(application)
    private val dao = db.dao()
    private val prefs = AppPreferences(application)
    private val iptvRepo = IptvRepository(application, dao)
    private val herthaRepo = HerthaRepository()
    private val youTubeRepo = YouTubeRepository()
    private val weatherRepo = WeatherRepository()
    val adGuardManager = AdGuardManager(application)
    val updateManager = UpdateManager(application)

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .catch { emit(AppSettings()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val profiles: StateFlow<List<UserProfileEntity>> = dao.observeProfiles()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<UserProfileEntity?> = dao.observeActiveProfile()
        .catch { emit(null) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Favorites are stored per profile; these ids drive the star flags in all lists.
    private val favoriteIds: StateFlow<Set<Long>> = activeProfile
        .flatMapLatest { profile -> dao.observeFavoriteChannelIds(profile?.id ?: -1L) }
        .catch { emit(emptyList()) }
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private fun kotlinx.coroutines.flow.Flow<List<ChannelEntity>>.withProfileFavorites(): kotlinx.coroutines.flow.Flow<List<ChannelEntity>> =
        combine(this, favoriteIds) { channels, ids ->
            channels.map { channel ->
                val fav = channel.id in ids
                if (channel.isFavorite == fav) channel else channel.copy(isFavorite = fav)
            }
        }

    val providers: StateFlow<List<IptvProviderEntity>> = dao.observeProviders()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = dao.observeStreamingPlatformItems()
        .map { StreamingWorlds.filterStreamingPlatformItems(it) }
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val linkedStreamingPlatforms: StateFlow<List<LinkedStreamingPlatform>> = allChannels
        .map { StreamingWorlds.linkWithIptvDatabase(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StreamingWorlds.linkWithIptvDatabase(emptyList())
        )

    val liveChannels: StateFlow<List<ChannelEntity>> = dao.observeLiveChannels()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategories: StateFlow<List<String>> = dao.observeLiveCategories()
        .map { StreamingWorlds.sortedCategories(it) }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<ChannelEntity>> = dao.observeMovies()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesEpisodes: StateFlow<List<ChannelEntity>> = dao.observeSeriesEpisodes()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMedia: StateFlow<List<ChannelEntity>> = dao.observeNewestMedia()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMovies: StateFlow<List<ChannelEntity>> = dao.observeNewestMovies()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestSeries: StateFlow<List<ChannelEntity>> = dao.observeNewestSeries()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile -> dao.observeFavoriteChannels(profile?.id ?: -1L) }
        .map { list -> list.map { it.copy(isFavorite = true) } }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatched: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile ->
            val pid = profile?.id ?: -1L
            dao.observeRecentlyWatchedForProfile(pid).map { list ->
                list.map { ch ->
                    val prog = dao.getProfileProgress(pid, ch.id)
                    if (prog != null) ch.copy(resumePositionMs = prog.resumePositionMs, durationMs = prog.durationMs) else ch
                }
            }
        }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatchedMedia: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile ->
            val pid = profile?.id ?: -1L
            dao.observeRecentlyWatchedMediaForProfile(pid).map { list ->
                list.map { ch ->
                    val prog = dao.getProfileProgress(pid, ch.id)
                    if (prog != null) ch.copy(resumePositionMs = prog.resumePositionMs, durationMs = prog.durationMs) else ch
                }
            }
        }
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingEpg: StateFlow<List<EpgProgramEntity>> =
        dao.observeUpcomingEpg(System.currentTimeMillis() - 3_600_000L)
            .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = dao.observeRecordings()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adGuardStatus: StateFlow<AdGuardVpnStatus> = settings
        .flatMapLatest { s -> adGuardManager.observeStatus(s.adGuardPackageName) }
        .catch { emit(AdGuardVpnStatus()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdGuardVpnStatus())

    private val _showProfilePicker = MutableStateFlow(false)
    val showProfilePicker: StateFlow<Boolean> = _showProfilePicker.asStateFlow()

    private val _showSetupWizard = MutableStateFlow(false)
    val showSetupWizard: StateFlow<Boolean> = _showSetupWizard.asStateFlow()

    private val _selectedHomeCategory = MutableStateFlow("Alle")
    val selectedHomeCategory: StateFlow<String> = _selectedHomeCategory.asStateFlow()

    private val _herthaData = MutableStateFlow<HerthaMatchcenterData?>(null)
    val herthaData: StateFlow<HerthaMatchcenterData?> = _herthaData.asStateFlow()

    private val _isLoadingHertha = MutableStateFlow(false)
    val isLoadingHertha: StateFlow<Boolean> = _isLoadingHertha.asStateFlow()

    private val _youTubeQuery = MutableStateFlow("")
    val youTubeQuery: StateFlow<String> = _youTubeQuery.asStateFlow()

    private val _youTubeCategory = MutableStateFlow("Empfohlen")
    val youTubeCategory: StateFlow<String> = _youTubeCategory.asStateFlow()

    private val _youTubeVideos = MutableStateFlow<List<YouTubeVideoItem>>(emptyList())
    val youTubeVideos: StateFlow<List<YouTubeVideoItem>> = _youTubeVideos.asStateFlow()

    val seriesRecordTitles: StateFlow<List<String>> = settings
        .map { it.seriesRecordTitles }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSeriesRecording(title: String) {
        viewModelScope.launch {
            val current = prefs.settingsFlow.first().seriesRecordTitles
            val updated = if (title in current) {
                _bannerMessage.value = "Serien-Aufnahme für \u201E$title\u201C deaktiviert"
                current - title
            } else {
                _bannerMessage.value = "Serien-Aufnahme für \u201E$title\u201C aktiviert"
                current + title
            }
            prefs.updateSeriesRecordTitles(updated)
        }
    }

    val youTubeHistory: StateFlow<List<YouTubeHistoryItem>> = settings
        .map { it.youTubeHistory }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _youTubeHistoryRecommendations = MutableStateFlow<List<YouTubeVideoItem>>(emptyList())
    val youTubeHistoryRecommendations: StateFlow<List<YouTubeVideoItem>> = _youTubeHistoryRecommendations.asStateFlow()

    private val _isLoadingYouTube = MutableStateFlow(false)
    val isLoadingYouTube: StateFlow<Boolean> = _isLoadingYouTube.asStateFlow()

    private val _releaseInfo = MutableStateFlow<ReleaseInfo?>(null)
    val releaseInfo: StateFlow<ReleaseInfo?> = _releaseInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    private val _multiviewChannels = MutableStateFlow<List<ChannelEntity>>(emptyList())
    val multiviewChannels: StateFlow<List<ChannelEntity>> = _multiviewChannels.asStateFlow()

    private val _berlinWeather = MutableStateFlow<BerlinWeather?>(null)
    val berlinWeather: StateFlow<BerlinWeather?> = _berlinWeather.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            iptvRepo.ensureInitialData()
            val existingProfiles = dao.observeProfiles().first()
            if (existingProfiles.isEmpty()) {
                iptvRepo.ensureDefaultProfile()
            }
            val currentSettings = prefs.settingsFlow.first()
            // Beim jedem Start der App nach dem Profil fragen
            _showProfilePicker.value = true
            if (!currentSettings.hasCompletedSetup) {
                _showSetupWizard.value = true
            }
            if (currentSettings.autoLaunchAdGuard) {
                val vpn = adGuardManager.readCurrentStatus(currentSettings.adGuardPackageName)
                if (!vpn.isVpnActive && vpn.isAdGuardInstalled) {
                    adGuardManager.launchAdGuardOrVpnSettings(currentSettings.adGuardPackageName)
                }
            }
            if (currentSettings.autoCheckUpdates) {
                checkForUpdates(silent = true)
            }
            // Recommendations load separately so network delays cannot hold up the local TV catalog.
            launch {
                _isLoadingYouTube.value = true
                try {
                    _youTubeVideos.value = youTubeRepo.searchOrRecommend(
                        query = "",
                        category = "Empfohlen",
                        recentSearches = currentSettings.youTubeRecentSearches
                    )
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                } finally {
                    _isLoadingYouTube.value = false
                }
            }
            // Keep the first screen responsive: catalog enrichment and remote recommendations
            // must never delay local IPTV data becoming visible.
            launch {
                runCatching {
                    val currentMedia = (
                        dao.observeRecentlyWatchedMedia().first() +
                            dao.observeNewestMedia().first()
                        ).distinctBy { it.id }
                    iptvRepo.enrichMissingMetadata(currentMedia)
                }
            }
        }
        // Background housekeeping: bound EPG retention, drop orphaned per-profile
        // rows, and auto-refresh playlists that are older than a day.
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                dao.deleteOldEpg(now - 86_400_000L)
                dao.deleteFutureEpg(now + 2 * 86_400_000L)
                dao.deleteOrphanProfileFavorites()
                dao.deleteOrphanProfileProgress()
                // Series recording: schedule upcoming EPG programmes matching configured titles.
                val seriesTitles = prefs.settingsFlow.first().seriesRecordTitles
                if (seriesTitles.isNotEmpty()) {
                    val liveByEpgId = dao.getLiveChannelsOnce().associateBy { it.epgChannelId }
                    dao.observeUpcomingEpg(now).first()
                        .filter { it.startTimeMillis in (now + 1) until (now + 7 * 86_400_000L) }
                        .forEach { prog ->
                            val ch = liveByEpgId[prog.epgChannelId] ?: return@forEach
                            val names = listOf(ch.seriesName, ch.name)
                            val matches = seriesTitles.any { t -> names.any { n -> n.contains(t, ignoreCase = true) || t.contains(n, ignoreCase = true) } }
                            if (matches && dao.findScheduledRecording(prog.title, prog.startTimeMillis) == null) {
                                scheduleTimedRecording(ch, prog)
                            }
                        }
                }
                if (prefs.settingsFlow.first().autoRefreshPlaylists) {
                    dao.getProvidersOnce()
                        .filter { it.isEnabled && now - it.lastSyncMillis > 86_400_000L }
                        .forEach { provider -> runCatching { iptvRepo.refreshProvider(provider) } }
                }
            }
        }
        viewModelScope.launch { runCatching { refreshYouTubeHistoryRecommendations() } }
        refreshBerlinWeather()
        refreshHerthaMatchcenter()
    }

    fun refreshBerlinWeather() {
        viewModelScope.launch {
            // A failed weather request must never crash the app (Fire TV sticks restart on crash).
            runCatching { _berlinWeather.value = weatherRepo.fetchBerlinWeather() }
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun selectHomeCategory(category: String) {
        _selectedHomeCategory.value = category
    }

    fun openProfilePicker() {
        _showProfilePicker.value = true
    }

    fun closeProfilePicker() {
        _showProfilePicker.value = false
    }

    fun openSetupWizard() {
        _showSetupWizard.value = true
    }

    fun closeSetupWizard(markCompleted: Boolean = true) {
        _showSetupWizard.value = false
        if (markCompleted) {
            viewModelScope.launch {
                prefs.setSetupCompleted(true)
            }
        }
    }

    fun selectProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            dao.setActiveProfile(profile.id)
            prefs.updateUseTextureView(profile.useTextureView)
            _showProfilePicker.value = false
            _bannerMessage.value = "Profil aktiv: ${profile.name}"
        }
    }

    fun createProfile(
        name: String,
        pinCode: String,
        useTextureView: Boolean,
        avatarKey: String = com.example.ui.components.ProfileAvatars.randomKey(),
        defaultLanguage: String = "Alle"
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val colors = listOf(0xFF005CA9, 0xFF1E88E5, 0xFF1FD18B, 0xFFFFB020, 0xFFE53935)
            val newId = dao.insertProfile(
                UserProfileEntity(
                    name = name.trim(),
                    avatarColorHex = colors.random(),
                    avatarKey = avatarKey,
                    pinCode = pinCode.trim(),
                    defaultLanguage = defaultLanguage.takeIf { it == "Alle" || it == "Deutsch" || it == "Polnisch" } ?: "Alle",
                    isActive = true,
                    useTextureView = useTextureView
                )
            )
            dao.setActiveProfile(newId)
            _showProfilePicker.value = false
            _bannerMessage.value = "Profil '${name.trim()}' erstellt"
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            dao.deleteProfileFavorites(profileId)
            dao.deleteProfileProgress(profileId)
            dao.deleteProfile(profileId)
            val remaining = profiles.value
            if (remaining.isNotEmpty()) {
                dao.setActiveProfile(remaining.first().id)
            }
            _bannerMessage.value = "Profil gelöscht"
        }
    }

    fun updateActiveProfileAvatar(avatarKey: String) {
        viewModelScope.launch {
            val active = activeProfile.value ?: profiles.value.firstOrNull() ?: return@launch
            dao.updateProfileAvatar(active.id, avatarKey)
            _bannerMessage.value = "Profilbild aktualisiert"
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            val profileId = activeProfile.value?.id ?: return@launch
            if (channel.isFavorite) {
                dao.deleteProfileFavorite(profileId, channel.id)
            } else {
                dao.insertProfileFavorite(ProfileFavoriteEntity(profileId, channel.id))
            }
        }
    }

    fun setChannelFavorite(channel: ChannelEntity, favorite: Boolean) {
        viewModelScope.launch {
            val profileId = activeProfile.value?.id ?: return@launch
            if (favorite) {
                dao.insertProfileFavorite(ProfileFavoriteEntity(profileId, channel.id))
            } else {
                dao.deleteProfileFavorite(profileId, channel.id)
            }
        }
    }

    fun markChannelWatched(channelId: Long, positionMs: Long = 0L, durationMs: Long = 0L) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            dao.updateWatchProgress(
                channelId = channelId,
                timestamp = now,
                positionMs = positionMs,
                durationMs = durationMs
            )
            val profileId = activeProfile.value?.id ?: return@launch
            val existing = dao.getProfileProgress(profileId, channelId)
            val resume = when {
                durationMs > 60000 && positionMs >= durationMs - 60000 -> 0L
                durationMs > 0 && durationMs <= 60000 && positionMs >= durationMs * 0.95 -> 0L
                positionMs > 0 -> positionMs
                else -> existing?.resumePositionMs ?: 0L
            }
            dao.upsertProfileProgress(
                ProfileWatchProgressEntity(
                    profileId = profileId,
                    channelId = channelId,
                    resumePositionMs = resume,
                    durationMs = if (durationMs > 0) durationMs else existing?.durationMs ?: 0L,
                    lastWatchedMillis = now
                )
            )
        }
    }

    suspend fun getChannelById(id: Long): ChannelEntity? = dao.getChannelById(id)

    /** Channel with the active profile's resume position applied (for the player). */
    suspend fun getChannelForPlayer(id: Long): ChannelEntity? {
        val channel = dao.getChannelById(id) ?: return null
        val profileId = activeProfile.value?.id ?: return channel
        val progress = dao.getProfileProgress(profileId, id) ?: return channel
        return channel.copy(
            resumePositionMs = progress.resumePositionMs,
            durationMs = progress.durationMs
        )
    }

    fun ensureMultiviewSeeded(desiredCount: Int = 2) {
        val current = _multiviewChannels.value
        val available = StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels.value)
        if (available.isEmpty()) return
        if (current.size >= desiredCount) return
        val updated = current.toMutableList()
        for (ch in available) {
            if (updated.size >= desiredCount) break
            if (updated.none { it.id == ch.id }) {
                updated.add(ch)
            }
        }
        _multiviewChannels.value = updated.take(4)
    }

    fun addToMultiview(channel: ChannelEntity) {
        val current = _multiviewChannels.value.toMutableList()
        if (current.any { it.id == channel.id }) {
            _bannerMessage.value = "${channel.name} ist bereits im Multiview"
            return
        }
        if (current.size >= 4) {
            current.removeAt(0)
        }
        current.add(channel)
        _multiviewChannels.value = current
        _bannerMessage.value = "${channel.name} zum Multiview hinzugefügt (${current.size}/4)"
    }

    fun removeFromMultiview(channelId: Long) {
        _multiviewChannels.value = _multiviewChannels.value.filterNot { it.id == channelId }
    }

    fun setMultiviewSlot(index: Int, channel: ChannelEntity) {
        val available = StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels.value)
        val list = _multiviewChannels.value.toMutableList()
        while (list.size <= index) {
            val filler = available.firstOrNull { cand -> list.none { it.id == cand.id } } ?: channel
            list.add(filler)
        }
        list[index] = channel
        _multiviewChannels.value = list.take(4)
    }

    fun startRecording(channel: ChannelEntity, durationMinutes: Int = 60) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val durationMs = durationMinutes.coerceIn(5, 240) * 60_000L
            val recId = dao.insertRecording(
                RecordingEntity(
                    channelName = channel.name,
                    programTitle = "Aufnahme: ${channel.name}",
                    streamUrl = channel.streamUrl,
                    status = RecordingStatus.RECORDING,
                    startTimeMillis = now,
                    endTimeMillis = now + durationMs
                )
            )
            StreamRecordingService.start(
                context = getApplication(),
                recordingId = recId,
                channelName = channel.name,
                streamUrl = channel.streamUrl,
                durationMs = durationMs
            )
            _bannerMessage.value = "Aufnahme gestartet: ${channel.name}"
        }
    }

    fun stopRecording(recordingId: Long) {
        StreamRecordingService.stop(getApplication(), recordingId)
        _bannerMessage.value = "Aufnahme wird gestoppt…"
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (recording.filePath.isNotBlank()) {
                runCatching { java.io.File(recording.filePath).delete() }
            }
            dao.deleteRecording(recording.id)
        }
    }

    private fun scheduleAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val alarmManager = getApplication<Application>().getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent) }
        }
    }

    fun scheduleProgramReminder(channel: ChannelEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            val trigger = program.startTimeMillis - 120_000L
            if (trigger <= System.currentTimeMillis()) {
                _bannerMessage.value = "Diese Sendung läuft bereits"
                return@launch
            }
            val context = getApplication<Application>()
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_CHANNEL_NAME, channel.name)
                putExtra(ReminderReceiver.EXTRA_PROGRAM_TITLE, program.title)
            }
            val requestCode = (channel.id * 31 + program.startTimeMillis).toInt()
            val pendingIntent = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarm(trigger, pendingIntent)
            _bannerMessage.value = "Erinnerung an \u201E${program.title}\u201C um ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY).format(java.util.Date(program.startTimeMillis))} Uhr"
        }
    }

    fun scheduleTimedRecording(channel: ChannelEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (program.endTimeMillis <= now) {
                _bannerMessage.value = "Diese Sendung ist bereits vorbei"
                return@launch
            }
            val start = maxOf(program.startTimeMillis, now)
            val end = program.endTimeMillis
            val recId = dao.insertRecording(
                RecordingEntity(
                    channelName = channel.name,
                    programTitle = program.title,
                    streamUrl = channel.streamUrl,
                    status = RecordingStatus.SCHEDULED,
                    startTimeMillis = start,
                    endTimeMillis = end
                )
            )
            val context = getApplication<Application>()
            val startIntent = Intent(context, RecordingAlarmReceiver::class.java).apply {
                putExtra(RecordingAlarmReceiver.EXTRA_MODE, RecordingAlarmReceiver.MODE_START)
                putExtra(StreamRecordingService.EXTRA_RECORDING_ID, recId)
                putExtra(RecordingAlarmReceiver.EXTRA_CHANNEL_NAME, channel.name)
                putExtra(RecordingAlarmReceiver.EXTRA_STREAM_URL, channel.streamUrl)
                putExtra(RecordingAlarmReceiver.EXTRA_DURATION_MS, end - start)
            }
            val stopIntent = Intent(context, RecordingAlarmReceiver::class.java).apply {
                putExtra(RecordingAlarmReceiver.EXTRA_MODE, RecordingAlarmReceiver.MODE_STOP)
                putExtra(StreamRecordingService.EXTRA_RECORDING_ID, recId)
            }
            scheduleAlarm(
                start,
                PendingIntent.getBroadcast(context, (recId * 2).toInt(), startIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            scheduleAlarm(
                end,
                PendingIntent.getBroadcast(context, (recId * 2 + 1).toInt(), stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            _bannerMessage.value = "Aufnahme geplant: \u201E${program.title}\u201C"
        }
    }

    fun refreshHerthaMatchcenter() {
        viewModelScope.launch {
            _isLoadingHertha.value = true
            try {
                _herthaData.value = herthaRepo.fetchMatchcenter()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                _isLoadingHertha.value = false
            }
        }
    }

    suspend fun findTrailer(item: ChannelEntity): YouTubeVideoItem? = runCatching {
        val query = "${item.name} ${item.releaseYear} Trailer".trim()
        youTubeRepo.searchVideos(query, "Empfohlen").firstOrNull()
    }.getOrNull()

    fun recordYouTubeWatch(video: YouTubeVideoItem) {
        viewModelScope.launch {
            prefs.addYouTubeHistory(
                YouTubeHistoryItem(video.videoId, video.title, video.channelName, video.thumbnailUrl)
            )
            refreshYouTubeHistoryRecommendations()
        }
    }

    private suspend fun refreshYouTubeHistoryRecommendations() {
        val history = prefs.settingsFlow.first().youTubeHistory
        if (history.isEmpty()) {
            _youTubeHistoryRecommendations.value = emptyList()
            return
        }
        val terms = history
            .flatMap { listOf(it.channelName, it.title) }
            .map { it.lowercase() }
            .flatMap { it.split(Regex("[^\\p{L}0-9 ]")) }
            .map { it.trim() }
            .filter { it.length > 3 }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
        val query = terms.joinToString(" ").ifBlank { "Empfohlen" }
        val watchedIds = history.mapTo(mutableSetOf()) { it.videoId }
        _youTubeHistoryRecommendations.value = runCatching {
            youTubeRepo.searchOrRecommend(query, "Empfohlen", emptyList())
        }.getOrDefault(emptyList())
            .filter { it.videoId !in watchedIds }
            .take(12)
    }

    fun updateYouTubeQuery(query: String) {
        _youTubeQuery.value = query
    }

    fun searchYouTube(query: String = _youTubeQuery.value, category: String = _youTubeCategory.value) {
        _youTubeQuery.value = query
        _youTubeCategory.value = category
        viewModelScope.launch {
            _isLoadingYouTube.value = true
            if (query.isNotBlank()) {
                prefs.addYouTubeSearch(query)
            }
            try {
                val recent = prefs.settingsFlow.first().youTubeRecentSearches
                _youTubeVideos.value = youTubeRepo.searchOrRecommend(
                    query = query,
                    category = category,
                    recentSearches = recent
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                _isLoadingYouTube.value = false
            }
        }
    }

    fun importM3uUrl(name: String, url: String, epgUrl: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Importiere M3U-Playlist…"
            iptvRepo.importM3uFromUrl(name, url, epgUrl)
                .onSuccess { count -> _bannerMessage.value = "$count Einträge erfolgreich importiert!" }
                .onFailure { err -> _bannerMessage.value = "Fehler: ${err.message}" }
        }
    }

    fun importM3uFile(name: String, uri: Uri) {
        viewModelScope.launch {
            _bannerMessage.value = "Lese lokale M3U-Datei…"
            iptvRepo.importM3uFromUri(name, uri)
                .onSuccess { count -> _bannerMessage.value = "$count Einträge aus Datei importiert!" }
                .onFailure { err -> _bannerMessage.value = "Fehler: ${err.message}" }
        }
    }

    fun importXtream(name: String, server: String, user: String, pass: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Verbinde mit Xtream-Codes-Server…"
            iptvRepo.importXtreamAccount(name, server, user, pass)
                .onSuccess { count -> _bannerMessage.value = "Xtream: $count Kanäle/VODs geladen!" }
                .onFailure { err -> _bannerMessage.value = "Xtream-Fehler: ${err.message}" }
        }
    }

    fun importStalker(name: String, portalUrl: String, mac: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Verbinde mit Stalker-Portal…"
            iptvRepo.importStalkerPortal(name, portalUrl, mac)
                .onSuccess { count -> _bannerMessage.value = "Stalker: $count Sender geladen!" }
                .onFailure { err -> _bannerMessage.value = "Stalker-Fehler: ${err.message}" }
        }
    }

    fun importEpgUrl(epgUrl: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Lade XMLTV-EPG…"
            iptvRepo.importXmlTvFromUrl(epgUrl)
                .onSuccess { count -> _bannerMessage.value = "$count EPG-Sendungen importiert!" }
                .onFailure { err -> _bannerMessage.value = "EPG-Fehler: ${err.message}" }
        }
    }

    fun refreshProvider(provider: IptvProviderEntity) {
        viewModelScope.launch {
            _bannerMessage.value = "Aktualisiere ${provider.name}…"
            iptvRepo.refreshProvider(provider)
                .onSuccess { count -> _bannerMessage.value = "${provider.name}: $count Einträge aktualisiert" }
                .onFailure { err -> _bannerMessage.value = "Aktualisierung fehlgeschlagen: ${err.message}" }
        }
    }

    fun deleteProvider(providerId: Long) {
        viewModelScope.launch {
            iptvRepo.deleteProvider(providerId)
            _bannerMessage.value = "Anbieter entfernt"
        }
    }

    fun launchAdGuard() {
        val ok = adGuardManager.launchAdGuardOrVpnSettings(settings.value.adGuardPackageName)
        if (!ok) {
            _bannerMessage.value = "VPN-Einstellungen konnten nicht geöffnet werden."
        }
    }

    fun openVpnSettings() {
        if (!adGuardManager.openVpnSettings()) {
            _bannerMessage.value = "Dieses Fire-TV-Gerät bietet keinen direkten VPN-Einstellungsbildschirm."
        }
    }

    fun savePlayerSettings(useTextureView: Boolean, decoderFallback: Boolean, bufferProfile: BufferProfile) {
        viewModelScope.launch {
            prefs.updateUseTextureView(useTextureView)
            prefs.updateDecoderFallback(decoderFallback)
            prefs.updateBufferProfile(bufferProfile)
            activeProfile.value?.let { p ->
                dao.updateProfile(p.copy(useTextureView = useTextureView))
            }
            _bannerMessage.value = "Player-Einstellungen gespeichert"
        }
    }

    fun saveUpdateChannelSettings(repo: String, customManifestUrl: String, autoCheck: Boolean) {
        viewModelScope.launch {
            prefs.updateUpdateChannel(repo, customManifestUrl, autoCheck)
            _bannerMessage.value = "Update-Kanal gespeichert"
        }
    }

    fun saveAdGuardSettings(autoLaunch: Boolean, packageName: String) {
        viewModelScope.launch {
            prefs.updateAdGuardSettings(autoLaunch, packageName)
            _bannerMessage.value = "AdGuard-/VPN-Einstellungen gespeichert"
        }
    }

    fun saveProfileSettings(showPicker: Boolean, parentalPin: String) {
        viewModelScope.launch {
            prefs.updateProfileSettings(showPicker, parentalPin)
            _bannerMessage.value = "Profil- & Kindersicherungs-Einstellungen gespeichert"
        }
    }

    fun saveAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateAutoStartOnBoot(enabled)
            _bannerMessage.value = if (enabled) {
                "Fire-TV Autostart aktiviert"
            } else {
                "Fire-TV Autostart deaktiviert"
            }
        }
    }

    fun saveAutoRefreshPlaylists(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateAutoRefreshPlaylists(enabled)
            _bannerMessage.value = if (enabled) {
                "Automatische Playlist-Aktualisierung aktiviert"
            } else {
                "Automatische Playlist-Aktualisierung deaktiviert"
            }
        }
    }

    fun savePlayerEngine(engine: String) {
        viewModelScope.launch {
            prefs.updatePlayerEngine(engine)
            _bannerMessage.value = if (engine == "MPV") {
                "Player-Engine: MPV (FFmpeg)"
            } else {
                "Player-Engine: ExoPlayer"
            }
        }
    }

    fun saveReduceAnimations(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateReduceAnimations(enabled)
            _bannerMessage.value = if (enabled) {
                "Weniger Animationen aktiviert"
            } else {
                "Animationen aktiviert"
            }
        }
    }

    fun savePlayerZoomMode(mode: Int) {
        viewModelScope.launch {
            prefs.updatePlayerZoomMode(mode)
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (!silent) _updateStatusMessage.value = "Suche nach HomeTV-Updates…"
            val current = prefs.settingsFlow.first()
            updateManager.checkForUpdate(current.githubUpdateRepo, current.customManifestUrl)
                .onSuccess { info ->
                    _releaseInfo.value = info
                    _updateStatusMessage.value = if (info.isUpdateAvailable) {
                        "Neue Version ${info.versionName} verfügbar!"
                    } else {
                        "HomeTV ${com.example.BuildConfig.VERSION_NAME} ist aktuell."
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        _updateStatusMessage.value = err.message ?: "Update-Prüfung fehlgeschlagen."
                    }
                }
            _isCheckingUpdate.value = false
        }
    }

    fun downloadLatestUpdate() {
        val info = _releaseInfo.value ?: return
        _downloadState.value = UpdateDownloadState.Idle
        viewModelScope.launch {
            try {
                updateManager.downloadApk(info).collect { state ->
                    _downloadState.value = state
                    if (state is UpdateDownloadState.ReadyToInstall) {
                        requestUpdateInstallation(state)
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _downloadState.value = UpdateDownloadState.Failed(
                    error.message ?: "APK-Download fehlgeschlagen."
                )
            }
        }
    }

    fun installDownloadedUpdate() {
        val ready = _downloadState.value as? UpdateDownloadState.ReadyToInstall ?: return
        requestUpdateInstallation(ready)
    }

    private fun requestUpdateInstallation(ready: UpdateDownloadState.ReadyToInstall) {
        if (!updateManager.canRequestPackageInstalls()) {
            _bannerMessage.value = "Bitte HomeTV einmalig die Installation unbekannter Apps erlauben."
            updateManager.openInstallPermissionSettings()
            return
        }
        if (!updateManager.launchApkInstaller(ready.apkFile)) {
            _bannerMessage.value = "Installationsdialog konnte nicht gestartet werden."
        }
    }

    fun findMatchingLiveChannelsForHertha(): List<ChannelEntity> {
        val keywords = listOf("sky", "sport", "bundesliga", "ard", "erste", "zdf", "rtl", "nitro", "dazn", "hertha")
        return liveChannels.value.filter { ch ->
            val hay = "${ch.name} ${ch.groupTitle}".lowercase()
            keywords.any { hay.contains(it) }
        }.ifEmpty { liveChannels.value.take(4) }
    }
}
