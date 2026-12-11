package tv.own.owntv.features.setup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tv.own.owntv.R
import tv.own.owntv.core.model.UserProfileEntity
import tv.own.owntv.core.settings.AppSettings
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnSurfaceElevated
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.ProfileAvatars
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvKeyboardDialog
import tv.own.owntv.ui.components.TvPinPad
import androidx.compose.foundation.Image

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupWizardOverlay(
    settings: AppSettings,
    profiles: List<UserProfileEntity>,
    providers: List<tv.own.owntv.core.model.IptvProviderEntity>,
    onCreateProfile: (name: String, pin: String, useTextureView: Boolean, avatarKey: String) -> Unit,
    onImportM3uUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onImportM3uFile: (name: String, uri: Uri) -> Unit,
    onImportXtream: (name: String, server: String, user: String, pass: String) -> Unit,
    onImportStalker: (name: String, portal: String, mac: String) -> Unit,
    onFinish: () -> Unit
) {
    var profileName by remember { mutableStateOf("") }
    var profilePin by remember { mutableStateOf("") }
    var defaultLanguage by remember { mutableStateOf("Alle") }
    var useTextureView by remember { mutableStateOf(settings.useTextureView) }
    var selectedAvatarKey by remember { mutableStateOf("bear") }
    var showNameKeyboard by remember { mutableStateOf(false) }
    var createdProfile by remember { mutableStateOf(false) }

    var m3uName by remember { mutableStateOf("Mein IPTV") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpgUrl by remember { mutableStateOf("") }
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUser by remember { mutableStateOf("") }
    var xtreamPass by remember { mutableStateOf("") }
    var stalkerUrl by remember { mutableStateOf("") }
    var stalkerMac by remember { mutableStateOf("00:1A:79:") }

    val finishFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { finishFocus.requestFocus() } }

    val m3uFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportM3uFile("Lokale M3U", uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss.copy(alpha = 0.97f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = OwnSurface,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Willkommen bei German4K",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OwnWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lege zuerst ein Profil an und füge dann deine IPTV-Playlist hinzu. Alles Weitere lässt sich später in den Einstellungen ändern.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OwnTextMuted
                )

                Text("1) Profil", style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
                TvActionButton(
                    label = profileName.ifBlank { "Profilname eingeben (z.B. Wohnzimmer, Gast)" },
                    icon = Icons.Default.Edit,
                    selected = profileName.isNotBlank(),
                    onClick = { showNameKeyboard = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showNameKeyboard) {
                    TvKeyboardDialog(
                        initialValue = profileName,
                        label = "Profilname",
                        maxLength = 24,
                        onDone = { profileName = it; showNameKeyboard = false },
                        onCancel = { showNameKeyboard = false }
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Optionaler PIN-Schutz", style = MaterialTheme.typography.labelLarge, color = OwnSkyAccent)
                TvPinPad(
                    value = profilePin,
                    onValueChange = { profilePin = it.filter(Char::isDigit).take(6) },
                    keySize = 52.dp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Standard-Sprache:", style = MaterialTheme.typography.labelLarge, color = OwnSkyAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvFilterChip(label = "🌍 Alle", selected = defaultLanguage == "Alle", onClick = { defaultLanguage = "Alle" })
                    TvFilterChip(label = "🇩🇪 Deutsch", selected = defaultLanguage == "Deutsch", onClick = { defaultLanguage = "Deutsch" })
                    TvFilterChip(label = "🇵🇱 Polnisch", selected = defaultLanguage == "Polnisch", onClick = { defaultLanguage = "Polnisch" })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileAvatars.all.forEach { avatar ->
                        val chosen = selectedAvatarKey == avatar.key
                        Surface(
                            onClick = { selectedAvatarKey = avatar.key },
                            shape = CircleShape,
                            color = OwnSurfaceElevated,
                            modifier = Modifier
                                .size(54.dp)
                                .border(
                                    width = if (chosen) 2.5.dp else 1.dp,
                                    color = if (chosen) OwnWhite else OwnTextMuted.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                        ) {
                            Image(
                                painter = painterResource(avatar.drawableRes),
                                contentDescription = avatar.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Fire-TV TextureView verwenden", style = MaterialTheme.typography.bodyLarge, color = OwnWhite)
                    Switch(checked = useTextureView, onCheckedChange = { useTextureView = it })
                }
                TvActionButton(
                    label = if (createdProfile) "Profil gespeichert ✓" else "Profil speichern",
                    selected = true,
                    onClick = {
                        if (profileName.isNotBlank()) {
                            onCreateProfile(profileName, profilePin, useTextureView, selectedAvatarKey)
                            createdProfile = true
                        }
                    }
                )

                Text("2) IPTV-Playlist hinzufügen", style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = m3uName,
                    onValueChange = { m3uName = it },
                    label = { Text("Anbietername") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = m3uUrl,
                    onValueChange = { m3uUrl = it },
                    label = { Text("M3U-URL (http:// oder https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = m3uEpgUrl,
                    onValueChange = { m3uEpgUrl = it },
                    label = { Text("Optional: XMLTV EPG-URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                }

                Text("Oder Xtream Codes", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                OutlinedTextField(
                    value = xtreamServer,
                    onValueChange = { xtreamServer = it },
                    label = { Text("Server-URL (z.B. http://provider.tld:8080)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                TvActionButton(
                    label = "Xtream laden",
                    icon = Icons.Default.Add,
                    onClick = { onImportXtream("Xtream Account", xtreamServer, xtreamUser, xtreamPass) }
                )

                Text("Oder Stalker Portal", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                OutlinedTextField(
                    value = stalkerUrl,
                    onValueChange = { stalkerUrl = it },
                    label = { Text("Portal-URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stalkerMac,
                    onValueChange = { stalkerMac = it },
                    label = { Text("MAC-Adresse") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TvActionButton(
                    label = "Stalker laden",
                    icon = Icons.Default.Add,
                    onClick = { onImportStalker("Stalker Portal", stalkerUrl, stalkerMac) }
                )

                if (providers.isNotEmpty()) {
                    Text(
                        text = "Anbieter geladen: ${providers.joinToString { it.name }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OwnSkyAccent
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                TvActionButton(
                    label = "Fertig – zum Start",
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    selected = true,
                    onClick = onFinish,
                    modifier = Modifier.focusRequester(finishFocus)
                )
            }
        }
    }
}
