package com.famo2004.hampardeh.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.music.MusicScreen
import com.famo2004.hampardeh.ui.video.VideoPlayerScreen
import com.famo2004.hampardeh.ui.watch.WatchConfig

/** Main tabs: Watch rooms, local Video player, Music (solo + shared). Film picker was removed. */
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
    BackHandler(enabled = tab != 0) { onBack() }
    var hideTabsForPlayer by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                1 -> VideoPlayerScreen(
                    onOpenWatch = onOpenWatch,
                    onPlayingChanged = { playing -> hideTabsForPlayer = playing && tab == 1 }
                )
                2 -> MusicScreen(onOpenWatch = onOpenWatch)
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
        }
        if (!(tab == 1 && hideTabsForPlayer)) {
        NavigationBar {
            NavigationBarItem(
                selected = tab == 0,
                onClick = { onTabSelected(0) },
                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_watch), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_WATCH)
            )
            NavigationBarItem(
                selected = tab == 1,
                onClick = { onTabSelected(1) },
                icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
                label = { Text(stringResource(R.string.video_tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_VIDEO)
            )
            NavigationBarItem(
                selected = tab == 2,
                onClick = { onTabSelected(2) },
                icon = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
                label = { Text(stringResource(R.string.music_tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_MUSIC)
            )
        }
        }
    }
}
