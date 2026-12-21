package com.famo2004.hampardeh.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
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
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.transfer_title), color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
