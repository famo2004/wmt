package com.famo2004.hampardeh.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.music.MusicScreen
import com.famo2004.hampardeh.ui.theme.glassBorderColor
import com.famo2004.hampardeh.ui.theme.glassFillColor
import com.famo2004.hampardeh.ui.video.VideoPlayerScreen
import com.famo2004.hampardeh.ui.watch.WatchConfig

/** Space occupied by the floating curved bottom navigation bar so screens can pad nicely above it. */
val LocalFloatingNavPadding = compositionLocalOf<Dp> { 0.dp }

/** Main tabs: Watch rooms, local Video player, Music player. */
@Composable
fun MainTabs(
    lang: String,
    tab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSetLang: (String) -> Unit,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit,
    onOpenSupport: () -> Unit,
    themeId: Int = 0,
    onSetTheme: (Int) -> Unit = {}
) {
    var hideTabsForPlayer by remember { mutableStateOf(false) }
    var hideTabsForMusicFull by remember { mutableStateOf(false) }
    val showNav = !((tab == 1 && hideTabsForPlayer) || (tab == 2 && hideTabsForMusicFull))

    // Registered before child screens so child BackHandlers (search, fullscreen player, dialogs) run FIRST.
    BackHandler(enabled = tab != 0) { onBack() }

    val navBottomSpace = if (showNav) 86.dp else 0.dp
    CompositionLocalProvider(LocalFloatingNavPadding provides navBottomSpace) {
        Box(Modifier.fillMaxSize()) {
            when (tab) {
                1 -> VideoPlayerScreen(
                    onOpenWatch = onOpenWatch,
                    onPlayingChanged = { playing -> hideTabsForPlayer = playing }
                )
                2 -> MusicScreen(
                    onOpenWatch = onOpenWatch,
                    onFullscreenChanged = { full -> hideTabsForMusicFull = full }
                )
                else -> HomeScreen(
                    lang = lang,
                    onSetLang = onSetLang,
                    onToggleLang = onToggleLang,
                    onOpenWatch = onOpenWatch,
                    onOpenSupport = onOpenSupport,
                    themeId = themeId,
                    onSetTheme = onSetTheme
                )
            }

            if (showNav) {
                FloatingGlassBottomBar(
                    selectedTab = tab,
                    onSelect = onTabSelected,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(30.dp)
    val themeColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, barShape, ambientColor = themeColor, spotColor = Color.Black.copy(alpha = 0.32f)),
        shape = barShape,
        color = glassFillColor(0.14f),
        border = BorderStroke(1.2.dp, glassBorderColor(0.90f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingTabItem(
                icon = Icons.Rounded.PlayArrow,
                label = stringResource(R.string.tab_watch),
                selected = selectedTab == 0,
                onClick = { onSelect(0) },
                modifier = Modifier.weight(1f).testTag(TestTags.TAB_WATCH)
            )
            FloatingTabItem(
                icon = Icons.Rounded.VideoLibrary,
                label = stringResource(R.string.video_tab),
                selected = selectedTab == 1,
                onClick = { onSelect(1) },
                modifier = Modifier.weight(1f).testTag(TestTags.TAB_VIDEO)
            )
            FloatingTabItem(
                icon = Icons.Rounded.MusicNote,
                label = stringResource(R.string.music_tab),
                selected = selectedTab == 2,
                onClick = { onSelect(2) },
                modifier = Modifier.weight(1f).testTag(TestTags.TAB_MUSIC)
            )
        }
    }
}

@Composable
private fun FloatingTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemShape = RoundedCornerShape(22.dp)
    val themeColor = MaterialTheme.colorScheme.primary
    val activeInk = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
    Column(
        modifier = modifier
            .clip(itemShape)
            .background(if (selected) themeColor else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) themeColor.copy(alpha = 1f) else Color.Transparent,
                shape = itemShape
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = activeInk,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = activeInk,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
