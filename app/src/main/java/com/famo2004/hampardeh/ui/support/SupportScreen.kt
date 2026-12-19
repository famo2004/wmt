package com.famo2004.hampardeh.ui.support

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.WmtApp
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.theme.LiquidBackdrop
import com.famo2004.hampardeh.ui.theme.themeGradient
import org.json.JSONArray
import org.json.JSONObject
import com.famo2004.hampardeh.ui.components.wmtFieldColors

private const val TELEGRAM_ID = "famo2004"

private data class SupportItem(val text: String, val mine: Boolean, val ts: Long)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    val clipboard = LocalClipboardManager.current
    var messages by remember { mutableStateOf(loadSupportMessages(prefs)) }
    var draft by remember { mutableStateOf("") }
    var crash by remember { mutableStateOf(WmtApp.lastCrash(context)) }
    val listState = rememberLazyListState()

    fun toast(resId: Int) {
        Toast.makeText(context, resId, Toast.LENGTH_SHORT).show()
    }

    fun openTelegram(text: String): Boolean {
        val enc = Uri.encode(text)
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$TELEGRAM_ID&text=$enc")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$TELEGRAM_ID?text=$enc"))
        )
        for (intent in intents) {
            try {
                if (activity != null) {
                    activity.startActivity(intent)
                } else {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    fun sendSupport(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val next = (messages + SupportItem(text, true, System.currentTimeMillis())).takeLast(200)
        messages = next
        saveSupportMessages(prefs, next)
        draft = ""
        val opened = openTelegram(text)
        if (opened) {
            toast(R.string.support_telegram_opened)
        } else {
            clipboard.setText(AnnotatedString(text))
            toast(R.string.support_telegram_missing)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    LiquidBackdrop(modifier = Modifier.testTag(TestTags.SUPPORT_SCREEN)) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.SUPPORT_BACK)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.watch_leave))
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(themeGradient()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.support_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.support_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            messages = emptyList()
                            saveSupportMessages(prefs, emptyList())
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.support_clear))
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (crash != null) {
                        item(key = "crash") {
                            CrashCard(
                                log = crash ?: "",
                                onCopy = {
                                    clipboard.setText(AnnotatedString(crash ?: ""))
                                    toast(R.string.support_copied)
                                },
                                onSend = {
                                    val log = crash ?: ""
                                    if (!openTelegram(log)) {
                                        clipboard.setText(AnnotatedString(log))
                                        toast(R.string.support_telegram_missing)
                                    }
                                },
                                onDelete = {
                                    WmtApp.clearCrash(context)
                                    crash = null
                                }
                            )
                        }
                    }
                    item(key = "welcome") {
                        SystemBubble(stringResource(R.string.support_welcome))
                    }
                    itemsIndexed(messages) { _, msg ->
                        SupportBubble(msg)
                    }
                    item(key = "note") {
                        Text(
                            text = stringResource(R.string.support_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }
                }

                // Quick suggestions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        R.string.support_suggestion_1,
                        R.string.support_suggestion_2,
                        R.string.support_suggestion_3,
                        R.string.support_suggestion_4
                    ).forEach { res ->
                        val label = stringResource(res)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { draft = label }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 3000) draft = it },
                        placeholder = { Text(stringResource(R.string.support_input_hint)) },
                        modifier = Modifier.weight(1f).testTag(TestTags.SUPPORT_INPUT),
                        maxLines = 4,
                        colors = wmtFieldColors(),
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendSupport(draft) })
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (draft.isNotBlank()) themeGradient()
                                else Brush.linearGradient(listOf(Color(0xFF9AA3C7), Color(0xFF9AA3C7)))
                            )
                            .clickable(enabled = draft.isNotBlank()) { sendSupport(draft) }
                            .testTag(TestTags.SUPPORT_SEND),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.support_send),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemBubble(text: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(themeGradient()),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SupportBubble(msg: SupportItem) {
    val time = remember(msg.ts) {
        if (msg.ts <= 0L) "" else java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(msg.ts))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (time.isNotEmpty()) {
                    Text(
                        text = "\u202A$time\u202C",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashCard(log: String, onCopy: () -> Unit, onSend: () -> Unit, onDelete: () -> Unit) {
    SoftCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.ErrorOutline, MaterialTheme.colorScheme.error, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.support_crash_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = log.take(600),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 10,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onCopy) { Text(stringResource(R.string.support_copy)) }
                TextButton(onClick = onSend) { Text(stringResource(R.string.support_send_crash)) }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.support_delete_crash)) }
            }
        }
    }
}

private fun loadSupportMessages(prefs: SharedPreferences): List<SupportItem> {
    val raw = prefs.getString("support_messages", null) ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = ArrayList<SupportItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val text = o.optString("t")
            if (text.isNotEmpty()) out.add(SupportItem(text, o.optBoolean("m", true), o.optLong("ts", 0L)))
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveSupportMessages(prefs: SharedPreferences, list: List<SupportItem>) {
    val arr = JSONArray()
    for (m in list) {
        arr.put(JSONObject().put("t", m.text).put("m", m.mine).put("ts", m.ts))
    }
    prefs.edit().putString("support_messages", arr.toString()).apply()
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
