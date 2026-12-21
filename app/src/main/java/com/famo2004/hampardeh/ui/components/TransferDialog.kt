package com.famo2004.hampardeh.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.RecentRoom
import com.famo2004.hampardeh.data.RoomHistory
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode

data class TransferTarget(val uri: String, val name: String, val kind: MediaKind)

@Composable
fun TransferDialog(target: TransferTarget, onOpenWatch: (WatchConfig) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val savedName = prefs.getString("display_name", "") ?: ""
    val fallbackName = stringResource(R.string.member_guest)
    var chooseRoom by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    fun displayName() = savedName.trim().ifBlank { fallbackName }
    val recentRooms = remember(target.kind, context) {
        RoomHistory.load(context).filter { it.mediaKind == target.kind.name }.take(6)
    }
    fun openRoom(room: RecentRoom) {
        val base = room.toConfig(displayName())
        val cfg = base.copy(
            localCopyUri = target.uri,
            localCopyName = target.name,
            bothLocal = target.kind != MediaKind.MUSIC
        )
        onDismiss()
        onOpenWatch(cfg)
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.transfer_title), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (recentRooms.isNotEmpty()) {
                    Text(stringResource(R.string.recent_rooms_title), color = Color.White, fontWeight = FontWeight.Bold)
                    recentRooms.forEach { room ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                .clickable { openRoom(room) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (room.roomName.isNotBlank()) room.roomName else RoomCodes.pretty(room.code),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (room.roomName.isNotBlank() && room.code.isNotBlank()) {
                                    Text(
                                        text = RoomCodes.pretty(room.code),
                                        color = Color.White.copy(alpha = 0.75f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(stringResource(R.string.transfer_join), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(stringResource(R.string.transfer_title), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val newCode = RoomCodes.generate()
                            onDismiss()
                            onOpenWatch(
                                WatchConfig(
                                    mode = WatchMode.ONLINE_HOST,
                                    roomCode = newCode,
                                    displayName = displayName(),
                                    bothLocal = target.kind != MediaKind.MUSIC,
                                    mediaKind = target.kind,
                                    localCopyUri = target.uri,
                                    localCopyName = target.name
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.transfer_create), color = Color.White, maxLines = 1) }
                    OutlinedButton(
                        onClick = { chooseRoom = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.transfer_have_room), color = Color.White, maxLines = 1) }
                }
                if (chooseRoom) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(12); error = false },
                        singleLine = true,
                        isError = error,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("ABCD-EFGH", color = Color.Black.copy(alpha = 0.72f)) },
                        colors = wmtFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error) {
                        Text(stringResource(R.string.dlg_code_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    GradientButton(
                        text = stringResource(R.string.transfer_join),
                        onClick = {
                            val norm = RoomCodes.normalize(code)
                            if (!RoomCodes.isValid(norm)) { error = true; return@GradientButton }
                            onDismiss()
                            onOpenWatch(
                                WatchConfig(
                                    mode = WatchMode.ONLINE_GUEST,
                                    roomCode = norm,
                                    displayName = displayName(),
                                    bothLocal = target.kind != MediaKind.MUSIC,
                                    mediaKind = target.kind,
                                    localCopyUri = target.uri,
                                    localCopyName = target.name
                                )
                            )
                        },
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel), color = Color.White) }
        }
    )
}
