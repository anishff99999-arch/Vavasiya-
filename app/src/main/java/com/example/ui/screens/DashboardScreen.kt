package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.AssistantEmotion
import com.example.data.local.AvatarStyle
import com.example.ui.components.BhavishyaPresence
import com.example.ui.components.GlassCard
import com.example.ui.components.ModuleTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.LocalBhavishyaColors
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SolarAmber
import com.example.voice.VoiceState

@Composable
fun DashboardScreen(
    settings: AppSettings,
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    memoryCount: Int,
    paytmCount: Int,
    notificationCount: Int,
    onNavigate: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleAvatarStyle: () -> Unit,
    onQuickAction: (String) -> Unit,
    onQuickFlashlight: (Boolean) -> Unit,
    onQuickVolumeUp: () -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    var torchOn by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BHAVISHYA AI",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (settings.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = ext.cyanGlow,
                            )
                        }
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier.testTag("open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            // Hero Command Card with Nebula Artwork + Animated Avatar/Orb
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_nebula)
                } else {
                    null
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onNavigate("voice") }
                        .testTag("hero_voice_card"),
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF080C18),
                    border = BorderStroke(1.dp, ext.cyanGlow.copy(alpha = 0.35f)),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                        AsyncImage(
                            model = R.drawable.img_hero_nebula,
                            contentDescription = stringResource(R.string.desc_hero_banner),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xE6060913),
                                            Color(0x99060913),
                                            Color(0x33060913),
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                StatusPill(
                                    label = "${settings.activeProvider.displayName.substringBefore(" ")} • Active",
                                    dotColor = EmeraldSafe,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Namaste, ${settings.userName}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Tap to start live Hindi or English voice conversation",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 2,
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onNavigate("voice") },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF060913)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("hero_talk_button"),
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Talk", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onToggleAvatarStyle)
                                            .testTag("switch_avatar_orb_chip"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Switch presence", tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (settings.avatarStyle == AvatarStyle.ANIME) "Orb" else "Avatar",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            BhavishyaPresence(
                                style = settings.avatarStyle,
                                voiceState = voiceState,
                                emotion = emotion,
                                amplitude = amplitude,
                                size = 112.dp,
                            )
                        }
                    }
                }
            }

            // Quick Command / App Shortcuts Strip
            item {
                SectionHeader(
                    title = "Quick Phone Control",
                    subtitle = "Instant actions & app launchers",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionPill("WhatsApp", Icons.Rounded.ChatBubbleOutline, EmeraldSafe) {
                        onQuickAction("whatsapp")
                    }
                    QuickActionPill("YouTube", Icons.Rounded.PlayArrow, RoseAlert) {
                        onQuickAction("youtube")
                    }
                    QuickActionPill("Instagram", Icons.Rounded.AutoAwesome, CosmicViolet) {
                        onQuickAction("instagram")
                    }
                    QuickActionPill("Paytm", Icons.Rounded.AccountBalanceWallet, ElectricCyan) {
                        onQuickAction("paytm")
                    }
                    QuickActionPill(
                        label = if (torchOn) "Torch ON" else "Torch OFF",
                        icon = Icons.Rounded.FlashlightOn,
                        accent = if (torchOn) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        torchOn = !torchOn
                        onQuickFlashlight(torchOn)
                    }
                    QuickActionPill("Vol +", Icons.Rounded.VolumeUp, AuroraTeal) {
                        onQuickVolumeUp()
                    }
                    QuickActionPill("Dialer", Icons.Rounded.Call, ElectricCyan) {
                        onQuickAction("dial")
                    }
                    QuickActionPill("SMS", Icons.Rounded.Sms, CosmicViolet) {
                        onQuickAction("sms")
                    }
                }
            }

            // Live Intelligence Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniStatCard("Memory", "$memoryCount facts", ext.violetGlow, Modifier.weight(1f)) {
                        onNavigate("chat")
                    }
                    MiniStatCard("Payments", "$paytmCount logs", ext.cyanGlow, Modifier.weight(1f)) {
                        onNavigate("paytm")
                    }
                    MiniStatCard("Alerts", "$notificationCount saved", ext.tealGlow, Modifier.weight(1f)) {
                        onNavigate("notifications")
                    }
                }
            }

            // Super Assistant Modules Grid
            item {
                SectionHeader(
                    title = "Super Assistant Modules",
                    subtitle = "All Bhavishya AI, Nova Flow & Anisha AI tools unified",
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleTile(
                            title = "AI Brain Chat",
                            subtitle = "Gemini, OpenAI, Claude & Memory",
                            icon = Icons.Rounded.ChatBubbleOutline,
                            accent = ElectricCyan,
                            onClick = { onNavigate("chat") },
                            modifier = Modifier.weight(1f).testTag("tile_chat"),
                        )
                        ModuleTile(
                            title = "Live Voice",
                            subtitle = "Natural Hindi/English & Avatar",
                            icon = Icons.Rounded.GraphicEq,
                            accent = AuroraTeal,
                            onClick = { onNavigate("voice") },
                            modifier = Modifier.weight(1f).testTag("tile_voice"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleTile(
                            title = "Auto Song Player",
                            subtitle = "Voice music, MediaSession & lists",
                            icon = Icons.Rounded.MusicNote,
                            accent = CosmicViolet,
                            onClick = { onNavigate("music") },
                            modifier = Modifier.weight(1f).testTag("tile_music"),
                        )
                        ModuleTile(
                            title = "Paytm Detection",
                            subtitle = "Smart UPI logs & fraud check",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accent = EmeraldSafe,
                            onClick = { onNavigate("paytm") },
                            modifier = Modifier.weight(1f).testTag("tile_paytm"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleTile(
                            title = "Browser Assistant",
                            subtitle = "Chrome launch & AI summarize",
                            icon = Icons.Rounded.Language,
                            accent = SolarAmber,
                            onClick = { onNavigate("browser") },
                            modifier = Modifier.weight(1f).testTag("tile_browser"),
                        )
                        ModuleTile(
                            title = "Coding & Files",
                            subtitle = "8 languages + project manager",
                            icon = Icons.Rounded.Code,
                            accent = ElectricCyan,
                            onClick = { onNavigate("coding") },
                            modifier = Modifier.weight(1f).testTag("tile_coding"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleTile(
                            title = "Security Centre",
                            subtitle = "Biometrics, anti-theft & perms",
                            icon = Icons.Rounded.Shield,
                            accent = RoseAlert,
                            onClick = { onNavigate("security") },
                            modifier = Modifier.weight(1f).testTag("tile_security"),
                        )
                        ModuleTile(
                            title = "Notifications",
                            subtitle = "AI digest & smart replies",
                            icon = Icons.Rounded.NotificationsActive,
                            accent = CosmicViolet,
                            onClick = { onNavigate("notifications") },
                            modifier = Modifier.weight(1f).testTag("tile_notifications"),
                        )
                    }
                }
            }

            // Footer CTA: API Settings & Hindi Setup Guide
            item {
                GlassCard(
                    onClick = { onNavigate("settings") },
                    borderColor = ext.violetGlow.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ext.violetGlow.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ext.violetGlow)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "API Vault, Orb Mode & Hindi Guide",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Configure OpenAI/Claude/Nova Flow, Floating Orb & Termux APK steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open settings", tint = ext.violetGlow)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = ext.glassFill,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniStatCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        borderColor = accent.copy(alpha = 0.25f),
        onClick = onClick,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
