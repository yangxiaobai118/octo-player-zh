package app.soulcold.desktop.lyrics

import app.soulcold.design.motionScale
import androidx.compose.foundation.lazy.rememberLazyListState
import app.soulcold.design.scrollbar
import app.soulcold.design.SoulColdDuration
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import app.soulcold.desktop.AppState
import app.soulcold.desktop.ui.windowRect
import app.soulcold.design.GlassField
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.LocalReduceMotion
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.MenuRow
import app.soulcold.design.MenuSeparator
import app.soulcold.design.MenuTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.PopupPadding
import app.soulcold.design.Separator
import app.soulcold.design.Spinner
import app.soulcold.design.TextAction
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.lyrics.Lyrics
import app.soulcold.lyrics.LyricsLook
import app.soulcold.songfix.SongFixWords
import app.soulcold.subsonic.Song
import kotlinx.coroutines.launch
import java.io.IOException

// The lyrics of the song playing, wherever they show (the side panel and
// the full player): flowing word by word when timed, as text when not, or
// a quiet line saying why there are none. The clock is the engine's audio
// clock, with the song's and the output's timing on top of the screen's
// lead, as on the phone.
@Composable
fun LyricsView(app: AppState, modifier: Modifier = Modifier, textColor: Color = SoulColdColors.TextPrimary) {
    val model = app.lyrics
    val shown by model.state.collectAsState()
    val player by app.player.state.collectAsState()
    val settings by app.settings.state.collectAsState()
    val bluetooth by model.bluetooth.collectAsState()
    val song = shown.song
    Crossfade(shown.answer, animationSpec = tween(motionScale().ms(SoulColdDuration.Neutral)), modifier = modifier, label = "lyrics") { answer ->
        when {
            song == null -> Quiet("Play a song to see its lyrics here.", textColor)
            answer == null -> Box(Modifier.fillMaxSize())
            answer is LyricsAnswer.Found -> {
                val lyrics = answer.lyrics
                val screenLead = remember { screenLeadMs(screenRefreshHz()) }
                val device = player.playingOn?.id
                val outputOffset = outputTimingOf(device?.let { settings.lyrics.outputOffsets[it] }, bluetooth).ms + screenLead
                val offset = settings.lyrics.offsets[song.id] ?: 0L
                when {
                    lyrics.instrumental -> Quiet(SoulColdStrings.t("lyrics.instrumental"), textColor)
                    lyrics.synced -> FlowingLyrics(
                        lyrics,
                        playing = player.playing,
                        trackKey = player.current?.key,
                        positionMs = app.player::positionMs,
                        speed = { app.player.state.value.speed },
                        offsetMs = offset,
                        outputOffsetMs = outputOffset,
                        look = LyricsLook(bloomFast = settings.lyrics.bloomFast),
                        calm = LocalReduceMotion.current,
                        onSeek = app.player::seekTo,
                        textColor = textColor,
                    )
                    else -> PlainLyrics(lyrics.lines.map { it.text }, textColor)
                }
            }
            answer == LyricsAnswer.None -> Quiet(SoulColdStrings.t("lyrics.none"), textColor)
            answer == LyricsAnswer.Hidden -> Quiet(SoulColdStrings.t("lyrics.hidden_for_song"), textColor)
            else -> Quiet(SoulColdStrings.t("lyrics.failed_retry_click"), textColor) { model.sources.refresh(song.id) }
        }
    }
}

@Composable
private fun Quiet(text: String, color: Color, onClick: (() -> Unit)? = null) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Txt(
            text,
            SoulColdType.bodySmall,
            color.copy(alpha = 0.9f),
            if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier,
            align = TextAlign.Center,
            maxLines = 3,
        )
    }
}

// Lyrics with no timing, as text to read.
@Composable
private fun PlainLyrics(lines: List<String>, color: Color) {
    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().scrollbar(list), list, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)) {
        items(lines) { line ->
            Txt(line.ifBlank { " " }, SoulColdType.body, color.copy(alpha = 0.9f), Modifier.padding(vertical = 4.dp), maxLines = 6)
        }
    }
}

// The lyrics menu's button: where the lyrics came from, other lyrics to
// choose, the timing, and hiding them for this song or showing them again,
// in glass pop-ups.
@Composable
fun LyricsMenuButton(app: AppState, tint: Color = SoulColdColors.TextPrimary) {
    var anchor by remember { mutableStateOf(IntRect.Zero) }
    val shown by app.lyrics.state.collectAsState()
    val song = shown.song ?: return
    Box(Modifier.onGloballyPositioned { anchor = it.windowRect() }) {
        IconAction(SoulColdIcons.More, "Lyrics options", { openLyricsMenu(app, song, anchor) }, size = 32.dp, iconSize = IconSize.Toolbar, tint = tint)
    }
}

fun openLyricsMenu(app: AppState, song: Song, anchor: IntRect) {
    val model = app.lyrics
    app.popups.showUnder(anchor, width = 300.dp) { close ->
        val scope = rememberCoroutineScope()
        val answer = model.state.value.answer
        MenuTitle("Lyrics")
        Txt(
            when (answer) {
                is LyricsAnswer.Found -> sourceLine(answer.lyrics)
                LyricsAnswer.Hidden -> SoulColdStrings.t("lyrics.hidden_for_song")
                LyricsAnswer.None -> "No lyrics found for this song"
                LyricsAnswer.Failed -> SoulColdStrings.t("lyrics.failed")
                null -> "Looking for lyrics"
            },
            SoulColdType.caption,
            SoulColdColors.TextMuted,
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        )
        MenuSeparator()
        if (answer == LyricsAnswer.Hidden) {
            MenuRow("Show lyrics again", {
                scope.launch { model.sources.show(song) }
                close()
            }, SoulColdIcons.Lyrics)
        } else {
            MenuRow(if (answer is LyricsAnswer.Found) "Choose other lyrics" else "Find lyrics", {
                close()
                showLyricsChooser(app, LyricsSong.of(song))
            }, SoulColdIcons.Search, more = true)
            if (answer is LyricsAnswer.Found && answer.lyrics.synced) {
                MenuRow("Adjust timing", {
                    close()
                    app.popups.showUnder(anchor, width = 320.dp) { TimingControl(app, song) }
                }, SoulColdIcons.History, more = true)
            }
            MenuRow("Hide lyrics for this song", {
                scope.launch { model.sources.hide(song) }
                close()
            }, SoulColdIcons.Close)
        }
    }
}

// Moves the lyrics earlier or later a twentieth of a second a click, while
// they keep playing behind the menu: for this song, and for every song on
// the output playing now.
@Composable
private fun TimingControl(app: AppState, song: Song) {
    val settings by app.settings.state.collectAsState()
    val player by app.player.state.collectAsState()
    val model = app.lyrics
    MenuTitle("Lyrics timing")
    PopupPadding {
        Txt("If the words light up late, click Earlier. If early, click Later.", SoulColdType.caption, SoulColdColors.TextMuted, maxLines = 3)
        TimingRow("This song", "For this song only, on every output.", settings.lyrics.offsets[song.id] ?: 0L, { model.stepSong(song.id, it) }) {
            model.stepSong(song.id, -((settings.lyrics.offsets[song.id] ?: 0L) / TIMING_STEP_MS).toInt())
        }
        val device = player.playingOn
        if (device != null) {
            Separator()
            val bluetooth by model.bluetooth.collectAsState()
            val timing = outputTimingOf(settings.lyrics.outputOffsets[device.id], bluetooth)
            TimingRow(
                device.name,
                outputTimingAbout(bluetooth, timing.automatic),
                timing.ms,
                { model.stepOutput(device.id, it) },
                canReset = !timing.automatic,
                resetLabel = "Use automatic",
            ) { model.resetOutput(device.id) }
        }
    }
}

@Composable
private fun TimingRow(
    title: String,
    about: String,
    offset: Long,
    step: (Int) -> Unit,
    canReset: Boolean = offset != 0L,
    resetLabel: String = "Reset",
    reset: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Txt(title, SoulColdType.label)
        Txt(about, SoulColdType.caption, SoulColdColors.TextMuted, maxLines = 3)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlazeCapsule(null, "Earlier", { step(-1) }, height = 32.dp)
            Txt(signedTiming(offset), SoulColdType.label.copy(fontFeatureSettings = "tnum"), modifier = Modifier.weight(1f), align = TextAlign.Center)
            GlazeCapsule(null, "Later", { step(1) }, height = 32.dp)
        }
        if (canReset) Row { TextAction(resetLabel, reset) }
    }
}

data class LyricsSong(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val duration: Int? = null,
    val song: Song = Song(
        id = id,
        title = title,
        artist = artist.takeIf(String::isNotBlank),
        album = album.takeIf(String::isNotBlank),
        duration = duration ?: 0,
    ),
) {
    companion object {
        fun of(song: Song): LyricsSong = LyricsSong(
            id = song.id,
            title = song.title,
            artist = song.displayArtist ?: song.artist.orEmpty(),
            album = song.album.orEmpty(),
            duration = song.duration,
            song = song,
        )
    }
}

fun showLyricsChooser(app: AppState, target: LyricsSong) {
    app.popups.showCentred(width = 480.dp, scrim = true) { done ->
        LyricsChooser(app, target, done)
    }
}

@Composable
internal fun LyricsChooser(app: AppState, target: LyricsSong, close: () -> Unit) {
    val song = target.song
    val sources = app.lyrics.sources
    val scope = rememberCoroutineScope()
    val onServer = remember { sources.serverDecides() }
    val playingState = app.lyrics.state.value
    val playingShowing = if (playingState.song?.id == target.id) {
        (playingState.answer as? LyricsAnswer.Found)?.lyrics
    } else {
        null
    }
    val showing by produceState<Lyrics?>(playingShowing, target.id, playingShowing) {
        value = playingShowing ?: (sources.answerFor(song) as? LyricsAnswer.Found)?.lyrics
    }
    var query by remember(target.id) { mutableStateOf("") }
    var searched by remember(target.id) { mutableStateOf<Result<List<LyricsOption>>?>(null) }
    var searching by remember(target.id) { mutableStateOf(false) }
    var problem by remember(target.id) { mutableStateOf<String?>(null) }
    val found by produceState<List<LyricsOption>?>(null, target.id) { value = sources.optionsFor(song) }

    MenuTitle("Choose lyrics")
    PopupPadding {
        val subtitle = SongFixWords.songLine(target.title, target.artist)
        if (subtitle.isNotBlank()) Txt(subtitle, SoulColdType.label, SoulColdColors.TextSecondary, maxLines = 2)
        if (onServer) Txt("Lyrics picked from your server show on all your devices and apps.", SoulColdType.caption, SoulColdColors.TextMuted, maxLines = 2)
        if (sources.canSearch()) {
            GlassField(
                query,
                { query = it },
                placeholder = if (onServer) "Search by title, or artist - title" else "Search LRCLIB by title or artist",
                icon = SoulColdIcons.Search,
                onSubmit = {
                    if (query.isNotBlank()) {
                        searching = true
                        scope.launch {
                            searched = try {
                                Result.success(sources.searchFor(song, query))
                            } catch (e: IOException) {
                                Result.failure(e)
                            }
                            searching = false
                        }
                    }
                },
            )
        }
        problem?.let { Txt(it, SoulColdType.caption, SoulColdColors.TextMuted) }
    }
    fun pick(option: LyricsOption) {
        scope.launch {
            try {
                sources.choose(song, option)
                close()
            } catch (e: IOException) {
                problem = "Your server couldn't take that choice. Try again, or pick others."
            }
        }
    }
    val results = searched
    if (searching) Row(Modifier.padding(16.dp)) { Spinner() }
    if (results != null && !searching) {
        MenuTitle("Search results")
        results.fold(
            onSuccess = { list ->
                if (list.isEmpty()) Quietly("Nothing found for that")
                list.forEach { OptionRow(it, showing = false) { pick(it) } }
            },
            onFailure = { Quietly(if (onServer) "Couldn't reach your server" else "Couldn't reach LRCLIB") },
        )
        MenuSeparator()
    }
    MenuTitle("For this song")
    val list = found
    when {
        list == null -> Row(Modifier.padding(16.dp)) { Spinner() }
        list.isEmpty() -> Quietly("No lyrics found for this song")
        else -> list.forEach { option -> OptionRow(option, showing = option.lyrics != null && option.lyrics == showing) { pick(option) } }
    }
}

@Composable
private fun Quietly(text: String) {
    Txt(text, SoulColdType.caption, SoulColdColors.TextMuted, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
}

// One set of lyrics to choose: where it is from, what it is, and its first
// two lines. The one showing now is marked.
@Composable
private fun OptionRow(option: LyricsOption, showing: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .hoverLift(RoundedCornerShape(10.dp), lifted = showing)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt(option.from, SoulColdType.label, modifier = Modifier.weight(1f))
            if (showing) Txt("Showing", SoulColdType.caption, SoulColdColors.AccentWords)
        }
        val about = listOf(option.detail, option.kind.label).filter(String::isNotBlank).joinToString(" · ")
        if (about.isNotEmpty()) Txt(about, SoulColdType.caption, SoulColdColors.TextMuted, maxLines = 2)
        val preview = if (option.kind == LyricsKind.Instrumental) listOf(SoulColdStrings.t("lyrics.instrumental")) else option.preview
        preview.forEach { Txt(it, SoulColdType.caption, SoulColdColors.TextSecondary) }
    }
}
