package com.famo2004.hampardeh.ui.ai

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.AiCatalog
import com.famo2004.hampardeh.data.AiRecommender
import com.famo2004.hampardeh.data.MovieRec
import com.famo2004.hampardeh.data.PosterAssets
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.ui.components.GradientButton
import java.net.URLEncoder
import com.famo2004.hampardeh.ui.components.wmtFieldColors

private val GENRE_FA = mapOf(
    "action" to "اکشن", "adventure" to "ماجراجویی", "animation" to "انیمیشن", "comedy" to "کمدی",
    "crime" to "جنایی", "documentary" to "مستند", "drama" to "درام", "family" to "خانوادگی",
    "fantasy" to "فانتزی", "horror" to "ترسناک", "mystery" to "معمایی", "romance" to "عاشقانه",
    "sci_fi" to "علمی-تخیلی", "thriller" to "هیجان‌انگیز", "war" to "جنگی", "history" to "تاریخی",
    "music" to "موسیقی", "sport" to "ورزشی"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(lang: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val fa = lang == "fa"
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", android.content.Context.MODE_PRIVATE)
    }
    fun loadSet(key: String): Set<String> = (prefs.getString(key, "") ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    var myGenres by remember { mutableStateOf(loadSet("ai_my_genres")) }
    var partnerGenres by remember { mutableStateOf(loadSet("ai_partner_genres")) }
    var likedText by remember { mutableStateOf(prefs.getString("ai_liked_text", "") ?: "") }
    var results by remember { mutableStateOf<List<Pair<MovieRec, Int>>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var detailMovie by remember { mutableStateOf<MovieRec?>(null) }
    var showFilters by remember { mutableStateOf(true) }

    fun copyText(text: String) {
        clipboard.setText(AnnotatedString(text))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, R.string.watch_copied, Toast.LENGTH_SHORT).show()
    }
    fun runRecommend() {
        prefs.edit()
            .putString("ai_my_genres", myGenres.joinToString(","))
            .putString("ai_partner_genres", partnerGenres.joinToString(","))
            .putString("ai_liked_text", likedText)
            .apply()
        val tokens = likedText.lowercase().split(',', '\n').map { it.trim() }.filter { it.length >= 2 }
        val likedIds = AiCatalog.movies.filter { m -> tokens.any { tok -> m.title.lowercase().contains(tok) || tok.contains(m.title.lowercase()) } }.map { it.id }.toSet()
        results = AiRecommender.recommend(myGenres, partnerGenres, likedIds)
        searched = true
        showFilters = false
    }
    BackHandler {
        if (selectionMode) { selectionMode = false; selected = emptySet() } else onBack()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.AI_SCREEN)
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.AI_BACK)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.tab_watch), tint = MaterialTheme.colorScheme.onBackground)
            }
            if (selectionMode) {
                Text(
                    text = stringResource(R.string.selected_count, selected.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    val titles = results.map { it.first }.filter { it.id in selected }.joinToString("\n") { it.title }
                    if (titles.isNotBlank()) copyText(titles)
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.copy_selected))
                }
                TextButton(onClick = { selectionMode = false; selected = emptySet() }) { Text(stringResource(R.string.dlg_cancel)) }
            } else {
                Text(
                    text = stringResource(R.string.home_ai_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (searched) {
                    TextButton(onClick = { showFilters = !showFilters }) {
                        Text(stringResource(if (showFilters) R.string.picker_hide_filters else R.string.picker_show_filters))
                    }
                }
            }
        }
        if (showFilters) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiCatalog.genres.forEach { g ->
                        val isOn = g in myGenres
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                myGenres = if (isOn) myGenres - g else myGenres + g
                            }
                        ) {
                            Text(
                                text = if (fa) GENRE_FA[g] ?: g else g.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiCatalog.genres.forEach { g ->
                        val isOn = g in partnerGenres
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            contentColor = if (isOn) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                partnerGenres = if (isOn) partnerGenres - g else partnerGenres + g
                            }
                        ) {
                            Text(
                                text = (if (fa) GENRE_FA[g] ?: g else g.replace('_', ' ')) + " +",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = likedText,
                        onValueChange = { likedText = it.take(200) },
                        placeholder = { Text(stringResource(R.string.picker_liked_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = wmtFieldColors(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    GradientButton(
                        text = stringResource(R.string.picker_recommend),
                        onClick = { runRecommend() },
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.heightIn(min = 48.dp),
                        height = 48.dp
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        }
        if (searched) {
            if (results.isEmpty()) {
                Text(
                    text = stringResource(R.string.picker_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = results, key = { it.first.id }) { pair ->
                        val movie = pair.first
                        val isSelected = movie.id in selected
                        PickerRow(
                            movie = movie,
                            fa = fa,
                            selected = selectionMode && isSelected,
                            onClick = {
                                if (selectionMode) {
                                    selected = if (isSelected) selected - movie.id else selected + movie.id
                                } else {
                                    detailMovie = movie
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectionMode = true
                                selected = selected + movie.id
                            }
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.picker_hint_short),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
    detailMovie?.let { movie ->
        ModalBottomSheet(onDismissRequest = { detailMovie = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Image(
                        painter = painterResource(PosterAssets.posterRes(movie.id)),
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(88.dp).height(132.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(movie.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "${movie.year} · ${if (movie.type == "series") (if (fa) "سریال" else "Series") else (if (fa) "فیلم" else "Movie")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = movie.genres.joinToString("، ") { if (fa) GENRE_FA[it] ?: it else it.replace('_', ' ') },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (fa) movie.descFa else movie.descEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GradientButton(
                        text = stringResource(R.string.copy_title),
                        onClick = { copyText(movie.title) },
                        icon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                    OutlinedButton(
                        onClick = {
                            val q = URLEncoder.encode(movie.title, "UTF-8")
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.themoviedb.org/search?query=$q"))
                            runCatching { context.startActivity(intent) }.onFailure {
                                Toast.makeText(context, R.string.open_link_failed, Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.open_link), maxLines = 1)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickerRow(movie: MovieRec, fa: Boolean, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(PosterAssets.posterRes(movie.id)),
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(56.dp).height(84.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movie.year} · " + movie.genres.joinToString("، ") { if (fa) GENRE_FA[it] ?: it else it.replace('_', ' ') },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (fa) movie.descFa else movie.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
