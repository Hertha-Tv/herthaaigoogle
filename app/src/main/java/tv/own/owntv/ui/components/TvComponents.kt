package tv.own.owntv.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import tv.own.owntv.R
import tv.own.owntv.core.content.StreamingWorlds
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.settings.LocalReduceAnimations
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnBorderSubtle
import tv.own.owntv.core.theme.OwnElectricBlue
import tv.own.owntv.core.theme.OwnFocusGlow
import tv.own.owntv.core.theme.OwnGold
import tv.own.owntv.core.theme.OwnNavy
import tv.own.owntv.core.theme.OwnRoyalBlue
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnSurfaceBright
import tv.own.owntv.core.theme.OwnSurfaceElevated
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite

@Composable
fun TvFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    containerColor: Color = OwnSurface,
    focusedContainerColor: Color = OwnSurfaceElevated,
    shape: Shape = RoundedCornerShape(16.dp),
    focusScale: Float = 1.03f,
    content: @Composable ColumnScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val reduceAnimations = LocalReduceAnimations.current
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reduceAnimations) focusScale else 1f,
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) focusedContainerColor else containerColor,
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) OwnFocusGlow else OwnBorderSubtle.copy(alpha = 0.75f),
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvCardBorder"
    )
    val borderWidth: Dp = if (isFocused) 2.dp else 1.dp

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = OwnFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable(),
        shape = shape,
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isFocused) 10.dp else 3.dp,
        shadowElevation = if (isFocused) 12.dp else 2.dp
    ) {
        Column(content = { content(isFocused) })
    }
}

@Composable
fun TvActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accentColor: Color = OwnRoyalBlue,
    compact: Boolean = false,
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    val reduceAnimations = LocalReduceAnimations.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            reduceAnimations -> 1f
            isPressed -> 0.96f
            isFocused -> 1.05f
            else -> 1f
        },
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvButtonScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isPressed -> OwnElectricBlue
            isFocused && selected -> OwnElectricBlue
            isFocused -> OwnSurfaceBright
            selected -> accentColor
            else -> OwnSurfaceElevated.copy(alpha = 0.92f)
        },
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvButtonBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) OwnWhite else if (selected) OwnFocusGlow else OwnBorderSubtle,
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvButtonBorder"
    )

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = OwnFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isFocused || selected) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 9.dp else 11.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (label.isBlank()) "Aktion" else null,
                    tint = OwnWhite,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                if (label.isNotBlank()) {
                    Spacer(modifier = Modifier.width(7.dp))
                }
            }
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = OwnWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
fun TvFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    TvActionButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        selected = selected,
        compact = true,
        testTag = testTag
    )
}

@Composable
fun SectionTitleRow(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TvActionButton(label = actionLabel, compact = true, onClick = onActionClick)
        }
    }
}

@Composable
fun FlexibleSplitBar(
    minSplitWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    startContent: @Composable () -> Unit,
    endContent: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) { startContent() }
        endContent()
    }
}

@Composable
fun RichMediaCard(
    item: ChannelEntity,
    showProgress: Boolean = false,
    onClick: () -> Unit
) {
    val imdbBadge = item.imdbRating.ifBlank { item.rating }
    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(170.dp).testTag("media_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OwnNavy),
                contentAlignment = Alignment.Center
            ) {
                if (item.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.logoUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Movie, contentDescription = item.name, tint = OwnSkyAccent, modifier = Modifier.size(40.dp))
                }
                if (item.isFavorite) {
                    Surface(
                        color = OwnAbyss.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "Favorit", tint = OwnGold, modifier = Modifier.padding(4.dp).size(16.dp))
                    }
                }
                Surface(
                    color = OwnAbyss.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Text(
                        text = StreamingWorlds.detectLanguage(item).shortTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = OwnSkyAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (showProgress && item.durationMs > 0L && item.resumePositionMs > 0L) {
                    val pct = ((item.resumePositionMs * 100L) / item.durationMs).coerceIn(0L, 100L).toFloat() / 100f
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(5.dp)
                            .background(OwnSurfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pct)
                                .height(5.dp)
                                .background(OwnElectricBlue)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = OwnWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (item.releaseYear.isNotBlank()) {
                    Text(item.releaseYear, style = MaterialTheme.typography.bodySmall, color = OwnTextMuted)
                }
                if (imdbBadge.isNotBlank()) {
                    Text("IMDb $imdbBadge", style = MaterialTheme.typography.labelSmall, color = OwnGold, fontWeight = FontWeight.Bold)
                }
            }
            if (item.seriesName.isNotBlank()) {
                Text(
                    text = "S${item.seasonNumber} · E${item.episodeNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = OwnTextMuted
                )
            }
        }
    }
}

object ProfileAvatars {
    data class Avatar(val key: String, @androidx.annotation.DrawableRes val drawableRes: Int, val label: String)

    val all = listOf(
        Avatar("bear", R.drawable.img_avatar_bear, "Bär"),
        Avatar("cat", R.drawable.img_avatar_cat, "Katze"),
        Avatar("pug", R.drawable.img_avatar_pug, "Hund"),
        Avatar("alien", R.drawable.img_avatar_alien, "Alien"),
        Avatar("robot", R.drawable.img_avatar_robot, "Roboter")
    )

    fun drawableForKey(key: String?): Int =
        all.firstOrNull { it.key.equals(key, ignoreCase = true) }?.drawableRes ?: R.drawable.img_avatar_bear

    fun randomKey(): String = all.random().key
}

@Composable
fun ProfileAvatarBadge(
    avatarKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    testTag: String = ""
) {
    Box(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(ProfileAvatars.drawableForKey(avatarKey)),
            contentDescription = "Profil",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * D-pad friendly PIN pad for Fire TV: on-screen digit grid (1-9, delete, 0, OK),
 * because Fire TV remotes have no keyboard for text fields.
 */
@Composable
fun TvPinPad(
    value: String,
    onValueChange: (String) -> Unit,
    maxLength: Int = 6,
    onConfirm: (() -> Unit)? = null,
    keySize: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val firstKeyFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstKeyFocus.requestFocus() } }

    fun digitPressed(digit: String) {
        if (value.length < maxLength) onValueChange(value + digit)
    }

    Column(
        modifier = modifier.onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) {
                false
            } else {
                val digit = when (event.key) {
                    Key.One -> "1"
                    Key.Two -> "2"
                    Key.Three -> "3"
                    Key.Four -> "4"
                    Key.Five -> "5"
                    Key.Six -> "6"
                    Key.Seven -> "7"
                    Key.Eight -> "8"
                    Key.Nine -> "9"
                    Key.Zero -> "0"
                    else -> null
                }
                when {
                    digit != null -> {
                        digitPressed(digit)
                        true
                    }
                    event.key == Key.Backspace -> {
                        onValueChange(value.dropLast(1))
                        true
                    }
                    event.key == Key.Enter || event.key == Key.DirectionCenter -> {
                        onConfirm?.invoke()
                        true
                    }
                    else -> false
                }
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(maxLength) { index ->
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (index < value.length) OwnWhite else OwnTextMuted.copy(alpha = 0.35f))
                )
            }
        }
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("DEL", "0", "OK")
        )
        rows.forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { colIndex, key ->
                    TvPinKey(
                        label = key,
                        size = keySize,
                        modifier = if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstKeyFocus) else Modifier,
                        onClick = {
                            when (key) {
                                "DEL" -> onValueChange(value.dropLast(1))
                                "OK" -> onConfirm?.invoke()
                                else -> digitPressed(key)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvPinKey(label: String, size: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .size(size)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = OwnFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable(),
        shape = RoundedCornerShape(14.dp),
        color = if (focused) OwnSurfaceElevated else OwnSurface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) OwnFocusGlow else OwnBorderSubtle.copy(alpha = 0.75f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (label) {
                "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Löschen", tint = OwnWhite, modifier = Modifier.size(22.dp))
                "OK" -> Icon(Icons.Default.Check, contentDescription = "Bestätigen", tint = OwnWhite, modifier = Modifier.size(24.dp))
                else -> Text(label, style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** QR code dialog (e.g. for the phone-based setup server). */
@Composable
fun TvQrDialog(url: String, title: String, hint: String, onClose: () -> Unit) {
    val bitmap = remember(url) {
        runCatching {
            val size = 512
            val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, size, size)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bmp.asImageBitmap()
        }.getOrNull()
    }
    BackHandler { onClose() }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(20.dp), color = OwnSurface) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "QR-Code",
                        modifier = Modifier.size(260.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    )
                }
                Text(url, style = MaterialTheme.typography.bodyMedium, color = OwnSkyAccent)
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                TvActionButton(label = "Schließen", selected = true, onClick = onClose)
            }
        }
    }
}

/**
 * D-pad on-screen keyboard for text entry on Fire TV (search, profile names).
 */
@Composable
fun TvKeyboardDialog(
    initialValue: String = "",
    label: String = "",
    maxLength: Int = 40,
    onDone: (String) -> Unit,
    onCancel: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    var shifted by remember { mutableStateOf(true) }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    BackHandler { onCancel() }

    val rows = if (shifted) {
        listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    } else {
        listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm")
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = OwnSurface,
            modifier = Modifier.widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (label.isNotBlank()) {
                    Text(label, style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OwnAbyss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = text.ifBlank { "…" },
                        style = MaterialTheme.typography.titleMedium,
                        color = OwnWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                rows.forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEachIndexed { colIndex, ch ->
                            TvKeyboardKey(
                                label = ch.toString(),
                                width = 56.dp,
                                modifier = if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstFocus) else Modifier,
                                onClick = { if (text.length < maxLength) text += ch }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TvKeyboardKey(label = if (shifted) "abc" else "ABC", width = 80.dp) { shifted = !shifted }
                    TvKeyboardKey(label = "Leertaste", width = 200.dp) { if (text.length < maxLength) text += " " }
                    TvKeyboardKey(label = "DEL", width = 80.dp, isDelete = true) { text = text.dropLast(1) }
                    TvKeyboardKey(label = "OK", width = 76.dp, isConfirm = true) { onDone(text.trim()) }
                    TvKeyboardKey(label = "Abbrechen", width = 120.dp) { onCancel() }
                }
            }
        }
    }
}

@Composable
private fun TvKeyboardKey(
    label: String,
    width: Dp,
    modifier: Modifier = Modifier,
    isDelete: Boolean = false,
    isConfirm: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .width(width)
            .height(52.dp)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = OwnFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable(),
        shape = RoundedCornerShape(10.dp),
        color = if (focused) OwnSurfaceElevated else OwnSurface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) OwnFocusGlow else OwnBorderSubtle.copy(alpha = 0.75f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                isDelete -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Löschen", tint = OwnWhite, modifier = Modifier.size(22.dp))
                isConfirm -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = "Bestätigen", tint = OwnWhite, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OK", style = MaterialTheme.typography.titleMedium, color = OwnWhite, fontWeight = FontWeight.Bold)
                }
                else -> Text(label, style = MaterialTheme.typography.titleMedium, color = OwnWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}
