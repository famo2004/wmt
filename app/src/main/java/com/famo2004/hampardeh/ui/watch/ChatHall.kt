package com.famo2004.hampardeh.ui.watch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.screenshare.ScreenShareService
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HallMessageRow(msg: ChatMessage, onCopy: (String) -> Unit) {
    val bubbleColor = if (msg.mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (msg.mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val time = remember(msg.timeMs) {
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(msg.timeMs))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.mine) Alignment.End else Alignment.Start
    ) {
        if (!msg.mine) {
            Text(
                text = msg.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
            )
        }
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .combinedClickable(
                    onClick = { },
                    onLongClick = { onCopy(msg.text) }
                )
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(text = msg.text, color = textColor, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "\u202A$time\u202C",
                    color = textColor.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
internal fun MembersSheetContent(ui: WatchUiState, vm: WatchViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val projection = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val data = res.data
        if (res.resultCode == android.app.Activity.RESULT_OK && data != null) {
            runCatching { ScreenShareService.start(context, res.resultCode, data) }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.voice_people_title, ui.participants.size, 8),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        GradientButton(
            text = stringResource(if (ui.iAmSharingScreen) R.string.share_screen_stop else R.string.share_screen),
            onClick = {
                if (ui.iAmSharingScreen) {
                    ScreenShareService.stop(context)
                } else if (ui.screenShare == null) {
                    val mpm = context.getSystemService(android.media.projection.MediaProjectionManager::class.java)
                    if (mpm != null) runCatching { projection.launch(mpm.createScreenCaptureIntent()) }
                }
            },
            icon = if (ui.iAmSharingScreen) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
            enabled = ui.screenShare == null || ui.iAmSharingScreen,
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp
        )
        ui.participants.forEach { p ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(Icons.Rounded.People, MaterialTheme.colorScheme.primary, size = 32.dp, corner = 10.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
                    Text(
                        text = buildList {
                            if (p.isMaster) add(stringResource(R.string.voice_badge_host))
                            if (p.isMe) add(stringResource(R.string.voice_badge_you))
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
                if (vm.isHost && !p.isMe) {
                    IconButton(onClick = { vm.kickPeer(p.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.kick_member), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.drawer_close))
        }
        Spacer(Modifier.height(18.dp))
    }
}
