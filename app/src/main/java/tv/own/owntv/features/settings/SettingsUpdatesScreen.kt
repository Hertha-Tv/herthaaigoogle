package tv.own.owntv.features.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tv.own.owntv.core.model.IptvProviderEntity
import tv.own.owntv.core.model.UserProfileEntity
import tv.own.owntv.core.settings.AppSettings
import tv.own.owntv.core.settings.BufferProfile
import tv.own.owntv.core.sync.ReleaseInfo
import tv.own.owntv.core.sync.UpdateDownloadState
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnElectricBlue
import tv.own.owntv.core.theme.OwnGold
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.FlexibleSplitBar
import tv.own.owntv.ui.components.ProfileAvatars
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvKeyboardDialog
import tv.own.owntv.ui.components.TvPinPad
import tv.own.owntv.ui.components.TvQrDialog

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScopeContent.() -> Unit
) {
    Surface(
        color = OwnSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tv.own.owntv.core.theme.OwnBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = OwnWhite, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            content(ColumnScopeContent)
        }
    }
}

private object ColumnScopeContent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsUpdatesScreen(
    settings: AppSettings,
    activeProfile: UserProfileEntity?,
    providers: List<IptvProviderEntity>,
    releaseInfo: ReleaseInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    downloadState: UpdateDownloadState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onSaveUpdateChannel: (repo: String, manifestUrl: String, autoCheck: Boolean) -> Unit,
    onImportM3uUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onImportM3uFile: (name: String, uri: Uri) -> Unit,
    onImportXtream: (name: String, server: String, user: String, pass: String) -> Unit,
    onImportStalker: (name: String, portal: String, mac: String) -> Unit,
    onImportEpgUrl: (epgUrl: String) -> Unit,
    onRefreshProvider: (IptvProviderEntity) -> Unit,
    onDeleteProvider: (Long) -> Unit,
    onSavePlayerSettings: (useTextureView: Boolean, decoderFallback: Boolean, bufferProfile: BufferProfile) -> Unit,
    onSaveProfileSettings: (showPicker: Boolean, parentalPin: String) -> Unit,
    onSelectProfileAvatar: (String) -> Unit,
    onSaveAutoStartOnBoot: (Boolean) -> Unit,
    onSaveAutoRefreshPlaylists: (Boolean) -> Unit,
    onSavePlayerEngine: (String) -> Unit,
    onSaveReduceAnimations: (Boolean) -> Unit,
    setupUrl: String? = null,
    onExportBackup: () -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    allCategories: List<String> = emptyList(),
    hiddenCategories: List<String> = emptyList(),
    categoryRenames: Map<String, String> = emptyMap(),
    onToggleCategoryHidden: (String, Boolean) -> Unit = { _, _ -> },
    onRenameCategory: (String, String) -> Unit = { _, _ -> },
    onOpenProfilePicker: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onReturnToFireTv: () -> Unit = {}
) {
    var activeSection by remember { mutableStateOf("Updates") }
    val settingsMenuFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { settingsMenuFocus.requestFocus() }
    }

    var repoInput by remember(settings.githubUpdateRepo) { mutableStateOf(settings.githubUpdateRepo) }
    var manifestInput by remember(settings.customManifestUrl) { mutableStateOf(settings.customManifestUrl) }
    var autoCheckUpdates by remember(settings.autoCheckUpdates) { mutableStateOf(settings.autoCheckUpdates) }
    var editingUpdateChannel by remember { mutableStateOf(false) }

    var m3uName by remember { mutableStateOf("Mein IPTV") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpgUrl by remember { mutableStateOf("") }
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUser by remember { mutableStateOf("") }
    var xtreamPass by remember { mutableStateOf("") }
    var stalkerUrl by remember { mutableStateOf("") }
    var stalkerMac by remember { mutableStateOf("00:1A:79:") }
    var standaloneEpgUrl by remember { mutableStateOf("") }

    var useTextureView by remember(settings.useTextureView) { mutableStateOf(settings.useTextureView) }
    var decoderFallback by remember(settings.enableDecoderFallback) { mutableStateOf(settings.enableDecoderFallback) }
    var bufferProfile by remember(settings.bufferProfile) { mutableStateOf(settings.bufferProfile) }
    var playerEngine by remember(settings.playerEngine) { mutableStateOf(settings.playerEngine) }
    var reduceAnimations by remember(settings.reduceAnimations) { mutableStateOf(settings.reduceAnimations) }
    var showProfileOnBoot by remember(settings.showProfilePickerOnLaunch) { mutableStateOf(settings.showProfilePickerOnLaunch) }
    var autoStartOnBoot by remember(settings.autoStartOnBoot) { mutableStateOf(settings.autoStartOnBoot) }
    var autoRefreshPlaylists by remember(settings.autoRefreshPlaylists) { mutableStateOf(settings.autoRefreshPlaylists) }
    var parentalPin by remember(settings.parentalPin) { mutableStateOf(settings.parentalPin) }
    var showQrDialog by remember { mutableStateOf(false) }
    var renamingCategory by remember { mutableStateOf<String?>(null) }
    var showOverscanTest by remember { mutableStateOf(false) }

    val m3uFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportM3uFile("Lokale M3U", uri)
        }
    }

    val backupFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

    if (showOverscanTest) {
        Dialog(
            onDismissRequest = { showOverscanTest = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(
                    Modifier.fillMaxSize().padding(24.dp).border(2.dp, OwnSkyAccent)
                )
                Box(
                    Modifier.fillMaxSize().padding(48.dp).border(2.dp, OwnGold)
                )
                Text(
                    text = "5%-Bereich",
                    color = OwnSkyAccent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.TopStart).padding(30.dp)
                )
                Text(
                    text = "10%-Bereich",
                    color = OwnGold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.TopStart).padding(54.dp)
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Overscan-Test", style = MaterialTheme.typography.headlineMedium, color = OwnWhite, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Beide Rahmen müssen vollständig sichtbar sein. Falls nicht, am TV \u201ENur Scan\u201C/\u201E1:1\u201C einstellen oder die Bildposition anpassen.",
                        color = OwnTextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TvActionButton(label = "Schließen", selected = true, onClick = { showOverscanTest = false })
                }
            }
        }
    }

    renamingCategory?.let { target ->
        TvKeyboardDialog(
            initialValue = categoryRenames[target] ?: target,
            label = "Kategorie umbenennen",
            maxLength = 48,
            onDone = { onRenameCategory(target, it); renamingCategory = null },
            onCancel = { renamingCategory = null }
        )
    }

    if (showQrDialog && setupUrl != null) {
        TvQrDialog(
            url = setupUrl!!,
            title = "Per Handy einrichten",
            hint = "Handy-Kamera auf den QR-Code richten, Formular im Browser ausfüllen und absenden – der Import startet automatisch auf dem Fernseher.",
            onClose = { showQrDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Einstellungen, IPTV & Update-Kanal",
            subtitle = "HomeTV ${tv.own.owntv.BuildConfig.VERSION_NAME} (Code ${tv.own.owntv.BuildConfig.VERSION_CODE}) · ABI: ${android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM"}",
            actionLabel = "Konfigurationsmenü öffnen",
            onActionClick = onOpenSetupWizard
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Updates", "IPTV", "Player", "Profile").forEach { section ->
                TvFilterChip(
                    label = section,
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    modifier = if (section == "Updates") Modifier.focusRequester(settingsMenuFocus) else Modifier
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeSection) {
                "Updates" -> {
                    item {
                        SettingsCard(title = "App-Updates") {
                            Text(
                                text = "Installierte Version: HomeTV ${tv.own.owntv.BuildConfig.VERSION_NAME} (Build ${tv.own.owntv.BuildConfig.VERSION_CODE})",
                                color = OwnTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (isCheckingUpdate) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.height(20.dp), color = OwnElectricBlue)
                                    Text("Suche nach Updates…", color = OwnWhite, style = MaterialTheme.typography.bodyMedium)
                                }
                            } else if (updateStatusMessage != null) {
                                Text(updateStatusMessage!!, color = OwnWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TvActionButton(
                                    label = "Nach Updates suchen",
                                    icon = Icons.Default.Refresh,
                                    selected = true,
                                    onClick = onCheckUpdates
                                )
                                if (releaseInfo?.isUpdateAvailable == true) {
                                    TvActionButton(
                                        label = "Update herunterladen",
                                        icon = Icons.Default.Download,
                                        onClick = onDownloadUpdate
                                    )
                                }
                                TvActionButton(
                                    label = if (editingUpdateChannel) "Kanal schließen" else "Update-Kanal ändern",
                                    compact = true,
                                    onClick = { editingUpdateChannel = !editingUpdateChannel }
                                )
                            }
                            when (val state = downloadState) {
                                is UpdateDownloadState.Downloading -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Download: ${state.percent}% (${"%.1f".format(state.downloadedMb)} MB)",
                                        color = OwnWhite,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                is UpdateDownloadState.ReadyToInstall -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (state.checksumVerified) {
                                            "SHA-256 verifiziert (${state.sha256.take(12)}…)"
                                        } else {
                                            "Download abgeschlossen (${state.sha256.take(12)}…)"
                                        },
                                        color = OwnEmeraldText(),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TvActionButton(
                                        label = "Installationsdialog erneut öffnen",
                                        selected = true,
                                        onClick = onInstallUpdate,
                                        testTag = "btn_install_update"
                                    )
                                }
                                is UpdateDownloadState.Failed -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(state.message, color = OwnLiveRed)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TvActionButton(label = "Erneut herunterladen", onClick = onDownloadUpdate)
                                }
                                UpdateDownloadState.Idle -> Unit
                            }
                            if (releaseInfo != null && releaseInfo.changelog.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Neuigkeiten:", color = OwnSkyAccent, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = releaseInfo.changelog.take(600),
                                    color = OwnTextMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    if (editingUpdateChannel) {
                        item {
                            SettingsCard(title = "Update-Kanal") {
                                OutlinedTextField(
                                    value = repoInput,
                                    onValueChange = { repoInput = it },
                                    label = { Text("GitHub Repository (owner/repo)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = manifestInput,
                                    onValueChange = { manifestInput = it },
                                    label = { Text("Eigene Manifest-URL (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Automatisch nach Updates suchen", color = OwnWhite, modifier = Modifier.weight(1f))
                                    Switch(checked = autoCheckUpdates, onCheckedChange = { autoCheckUpdates = it })
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                TvActionButton(
                                    label = "Update-Kanal speichern",
                                    selected = true,
                                    onClick = { onSaveUpdateChannel(repoInput, manifestInput, autoCheckUpdates) }
                                )
                            }
                        }
                    }
                }

                "IPTV" -> {
                    item {
                        SettingsCard(title = "Sicherung (Backup)") {
                            Text(
                                text = "Exportiert Profile, Anbieter, Favoriten, Fortschritte und Einstellungen in eine Datei (german4k-backup.json im App-Dateibereich). Vor jedem In-App-Update wird die Datenbank zusätzlich automatisch gesichert.",
                                color = OwnTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(
                                    label = "Backup exportieren",
                                    icon = Icons.Default.Download,
                                    selected = true,
                                    onClick = onExportBackup
                                )
                                TvActionButton(
                                    label = "Backup importieren",
                                    icon = Icons.Default.FolderOpen,
                                    onClick = { backupFilePicker.launch(arrayOf("application/json", "*/*")) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Kategorien anpassen") {
                            Text(
                                text = "Kategorien aus deinen Playlists ein-/ausblenden und umbenennen. Änderungen wirken sofort in Live-TV und Mediathek.",
                                color = OwnTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (allCategories.isEmpty()) {
                                Text(
                                    text = "Noch keine Kategorien geladen.",
                                    color = OwnTextMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            allCategories.take(40).forEach { cat ->
                                val display = categoryRenames[cat] ?: cat
                                val hidden = cat in hiddenCategories
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(display, color = if (hidden) OwnTextMuted else OwnWhite, style = MaterialTheme.typography.titleSmall)
                                        if (display != cat) {
                                            Text("Original: $cat", color = OwnTextMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    TvActionButton(
                                        label = if (hidden) "Einblenden" else "Ausblenden",
                                        compact = true,
                                        selected = !hidden,
                                        onClick = { onToggleCategoryHidden(cat, !hidden) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TvActionButton(
                                        label = "Umbenennen",
                                        compact = true,
                                        onClick = { renamingCategory = cat }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "M3U / M3U8 Playlist importieren") {
                            OutlinedTextField(
                                value = m3uName,
                                onValueChange = { m3uName = it },
                                label = { Text("Anbietername") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = m3uUrl,
                                onValueChange = { m3uUrl = it },
                                label = { Text("M3U-URL (http:// oder https://)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = m3uEpgUrl,
                                onValueChange = { m3uEpgUrl = it },
                                label = { Text("Optional: XMLTV EPG-URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(
                                    label = "M3U-URL laden",
                                    icon = Icons.Default.Add,
                                    selected = true,
                                    onClick = { onImportM3uUrl(m3uName, m3uUrl, m3uEpgUrl) }
                                )
                                TvActionButton(
                                    label = "Lokale M3U wählen",
                                    icon = Icons.Default.FolderOpen,
                                    onClick = { m3uFilePicker.launch(arrayOf("*/*")) }
                                )
                                TvActionButton(
                                    label = if (setupUrl != null) "Per Handy einrichten (QR)" else "QR-Server startet…",
                                    selected = setupUrl != null,
                                    onClick = { if (setupUrl != null) showQrDialog = true }
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Xtream Codes API Account") {
                            OutlinedTextField(
                                value = xtreamServer,
                                onValueChange = { xtreamServer = it },
                                label = { Text("Server-URL (z.B. http://provider.tld:8080)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = xtreamUser,
                                    onValueChange = { xtreamUser = it },
                                    label = { Text("Benutzername") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = xtreamPass,
                                    onValueChange = { xtreamPass = it },
                                    label = { Text("Passwort") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            TvActionButton(
                                label = "Xtream laden",
                                icon = Icons.Default.Add,
                                selected = true,
                                onClick = { onImportXtream("Xtream Account", xtreamServer, xtreamUser, xtreamPass) }
                            )
                        }
                    }

                    item {
                        SettingsCard(title = "Stalker Portal & EPG") {
                            OutlinedTextField(
                                value = stalkerUrl,
                                onValueChange = { stalkerUrl = it },
                                label = { Text("Portal-URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = stalkerMac,
                                onValueChange = { stalkerMac = it },
                                label = { Text("MAC-Adresse") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TvActionButton(
                                label = "Stalker laden",
                                icon = Icons.Default.Add,
                                selected = true,
                                onClick = { onImportStalker("Stalker Portal", stalkerUrl, stalkerMac) }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = OwnBorderSubtleColor())
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = standaloneEpgUrl,
                                onValueChange = { standaloneEpgUrl = it },
                                label = { Text("XMLTV EPG-URL laden") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TvActionButton(
                                label = "EPG laden",
                                icon = Icons.Default.Download,
                                onClick = { onImportEpgUrl(standaloneEpgUrl) }
                            )
                        }
                    }

                    item {
                        SettingsCard(title = "Deine Anbieter (${providers.size})") {
                            if (providers.isEmpty()) {
                                Text(
                                    text = "Noch keine Anbieter importiert. Lege oben eine Playlist an oder richte sie per QR vom Handy ein.",
                                    color = OwnTextMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            providers.forEach { provider ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FlexibleSplitBar(
                                        minSplitWidth = 520.dp,
                                        startContent = {
                                            Column {
                                                Text(provider.name, style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                                                Text(
                                                    text = "${provider.type.name} · ${provider.channelCount} Live · ${provider.vodCount} Filme · ${provider.seriesCount} Serien",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = OwnTextMuted
                                                )
                                            }
                                        },
                                        endContent = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TvActionButton(
                                                    label = "Aktualisieren",
                                                    icon = Icons.Default.Refresh,
                                                    compact = true,
                                                    onClick = { onRefreshProvider(provider) }
                                                )
                                                TvActionButton(
                                                    label = "Entfernen",
                                                    icon = Icons.Default.Delete,
                                                    compact = true,
                                                    accentColor = OwnLiveRed.copy(alpha = 0.3f),
                                                    onClick = { onDeleteProvider(provider.id) }
                                                )
                                            }
                                        }
                                    )
                                    HorizontalDivider(color = OwnBorderSubtleColor())
                                }
                            }
                        }
                    }
                }

                "Player" -> {
                    item {
                        SettingsCard(title = "Fire TV Stick Video-Wiedergabe & Puffer") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("TextureView verwenden (Fire TV Fix)", color = OwnWhite, style = MaterialTheme.typography.titleMedium)
                                    Text("Verhindert eingefrorenes Standbild bei laufendem Ton auf Fire OS.", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = useTextureView, onCheckedChange = { useTextureView = it })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Decoder-Fallback aktivieren", color = OwnWhite, style = MaterialTheme.typography.titleMedium)
                                    Text("Wechselt bei inkompatiblen Hardware-Streams automatisch auf Software-Decoder.", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = decoderFallback, onCheckedChange = { decoderFallback = it })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Puffer-Profil:", color = OwnSkyAccent, style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BufferProfile.entries.forEach { bp ->
                                    TvFilterChip(
                                        label = bp.label,
                                        selected = bufferProfile == bp,
                                        onClick = { bufferProfile = bp }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Player-Engine:", color = OwnSkyAccent, style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TvFilterChip(
                                    label = "ExoPlayer (Standard)",
                                    selected = playerEngine == "EXO",
                                    onClick = { playerEngine = "EXO"; onSavePlayerEngine("EXO") }
                                )
                                TvFilterChip(
                                    label = "MPV (FFmpeg, wie Vorlage)",
                                    selected = playerEngine == "MPV",
                                    onClick = { playerEngine = "MPV"; onSavePlayerEngine("MPV") }
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Weniger Animationen", color = OwnWhite, style = MaterialTheme.typography.titleMedium)
                                    Text("Ruhigere, schnellere Menüs auf schwachen Sticks.", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = reduceAnimations, onCheckedChange = {
                                    reduceAnimations = it
                                    onSaveReduceAnimations(it)
                                })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            TvActionButton(
                                label = "TV-Rand testen (Overscan)",
                                compact = true,
                                onClick = { showOverscanTest = true }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            TvActionButton(
                                label = "Player-Einstellungen speichern",
                                selected = true,
                                onClick = { onSavePlayerSettings(useTextureView, decoderFallback, bufferProfile) }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        SettingsCard(title = "Fire TV Autostart, Home-Launcher & Profile") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Beim Fire-TV-Start automatisch öffnen", color = OwnWhite)
                                    Text("Startet HomeTV nach dem Booten automatisch als TV-Zentrale (inkl. HOME-Launcher-Kategorie).", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = autoStartOnBoot, onCheckedChange = {
                                    autoStartOnBoot = it
                                    onSaveAutoStartOnBoot(it)
                                })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Playlists automatisch aktualisieren", color = OwnWhite)
                                    Text("Aktualisiert Anbieter-Playlists beim Start, wenn der letzte Abgleich älter als 24 Stunden ist.", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = autoRefreshPlaylists, onCheckedChange = {
                                    autoRefreshPlaylists = it
                                    onSaveAutoRefreshPlaylists(it)
                                })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Profilauswahl beim App-Start anzeigen", color = OwnWhite, modifier = Modifier.weight(1f))
                                Switch(checked = showProfileOnBoot, onCheckedChange = { showProfileOnBoot = it })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Kindersicherungs-PIN (optional)", color = OwnWhite, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("PIN mit der Fernbedienung über das Ziffernfeld eingeben:", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            TvPinPad(
                                value = parentalPin,
                                onValueChange = { parentalPin = it.filter(Char::isDigit).take(6) },
                                keySize = 52.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(label = "Speichern", selected = true, onClick = { onSaveProfileSettings(showProfileOnBoot, parentalPin) })
                                TvActionButton(label = "Profilauswahl öffnen", icon = Icons.Default.Person, onClick = onOpenProfilePicker)
                                TvActionButton(
                                    label = "Fire TV Hauptmenü öffnen",
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    onClick = onReturnToFireTv,
                                    testTag = "settings_return_firetv_btn"
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Lustige Profilbilder auswählen") {
                            Text(
                                text = "Wähle ein lustiges Bild für dein Profil (${activeProfile?.name ?: "Standard"})",
                                color = OwnTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProfileAvatars.all.forEach { avatar ->
                                    val chosen = activeProfile?.avatarKey == avatar.key
                                    TvActionButton(
                                        label = avatar.label,
                                        compact = true,
                                        selected = chosen,
                                        onClick = { onSelectProfileAvatar(avatar.key) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnEmeraldText(): Color = tv.own.owntv.core.theme.OwnEmerald

@Composable
private fun OwnBorderSubtleColor(): Color = tv.own.owntv.core.theme.OwnBorderSubtle
