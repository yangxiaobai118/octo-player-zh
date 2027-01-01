package app.soulcold.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.soulcold.admin.ServerUpdates
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassPopup
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.Spinner
import app.soulcold.design.glassFilm
import app.soulcold.markdown.MarkdownText
import app.soulcold.serverupdate.CONFIRM_TITLE
import app.soulcold.serverupdate.ServerRelease
import app.soulcold.serverupdate.StepState
import app.soulcold.serverupdate.UpdateOutcome
import app.soulcold.serverupdate.UpdatePanel
import app.soulcold.serverupdate.UpdateTrack
import app.soulcold.serverupdate.UpdateWay
import app.soulcold.serverupdate.confirmDetail
import app.soulcold.serverupdate.detail
import app.soulcold.serverupdate.headline
import app.soulcold.serverupdate.lastFailureWords
import app.soulcold.serverupdate.outcomeDetail
import app.soulcold.serverupdate.outcomeTitle
import app.soulcold.serverupdate.panelOf
import app.soulcold.serverupdate.releaseNotes
import app.soulcold.serverupdate.releaseTitle
import app.soulcold.serverupdate.showsDot
import app.soulcold.serverupdate.updatingTitle
import app.soulcold.serverupdate.wayWords
import app.soulcold.ui.common.LocalFeedback
import app.soulcold.ui.common.LocalHaze
import app.soulcold.ui.common.PopupQuestion
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ServerUpdateViewModel @Inject constructor(private val updates: ServerUpdates) : ViewModel() {
    val track: StateFlow<UpdateTrack> = updates.track

    fun refresh() = updates.refresh()

    fun updateNow() = updates.updateNow()

    fun later() = updates.later()

    fun closeOutcome() = updates.closeOutcome()

    suspend fun dashboard(): String? = updates.dashboard()
}

// What the small dot means, for a screen reader.
const val SERVER_UPDATE_MARK = "Server update available"

// Whether Settings' way to the server page carries the small dot.
@Composable
fun rememberServerUpdateDot(vm: ServerUpdateViewModel = hiltViewModel()): Boolean {
    val track by vm.track.collectAsStateWithLifecycle()
    return showsDot(track)
}

private val PanelShape = RoundedCornerShape(20.dp)

// The server's own update, at the top of the server page: shown only when
// a newer SoulCold is out, while an update is under way, or once one started
// here has ended. The page opening asks the server at once.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerUpdateSection(vm: ServerUpdateViewModel = hiltViewModel()) {
    val track by vm.track.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refresh() }
    val panel = panelOf(track)
    if (panel == UpdatePanel.Hidden) return
    var confirming by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun openDashboard() {
        scope.launch {
            val url = vm.dashboard() ?: return@launch
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(SoulColdColors.Accent.copy(alpha = 0.10f), PanelShape)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (panel) {
            UpdatePanel.Hidden -> Unit
            is UpdatePanel.Available -> {
                PanelTitle(headline(panel))
                Text(detail(panel), style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
                wayWords(panel.way)?.let { Text(it, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary) }
                if (panel.way == UpdateWay.HelperOutdated && panel.reinstallCommand.isNotBlank()) Command(panel.reinstallCommand, context)
                panel.lastFailure?.let { Text(lastFailureWords(it), style = SoulColdType.caption, color = SoulColdColors.Error) }
                panel.problem?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.Error) }
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (panel.way == UpdateWay.Now) {
                        AccentButton("Update now", onClick = { confirming = true }, size = ButtonSize.Medium, loading = panel.starting)
                    } else {
                        AccentButton("Open dashboard", onClick = ::openDashboard, size = ButtonSize.Medium)
                    }
                    GlazeButton("What's new", onClick = { reading = true }, size = ButtonSize.Medium)
                    GlazeButton("Later", onClick = vm::later, size = ButtonSize.Medium, enabled = !panel.starting)
                }
                ConfirmPopup(confirming, panel.latest.tag, onConfirm = { confirming = false; vm.updateNow() }, onCancel = { confirming = false })
                NotesPopup(reading, panel.newer) { reading = false }
            }
            is UpdatePanel.Updating -> {
                PanelTitle(updatingTitle(panel.tag))
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    panel.steps.forEach { step -> StepRow(step.words, step.state) }
                }
                Text(
                    "Music from your server stops for a minute or two.",
                    style = SoulColdType.caption,
                    color = SoulColdColors.TextMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            is UpdatePanel.Finished -> {
                val outcome = panel.outcome
                PanelTitle(outcomeTitle(outcome))
                outcomeDetail(outcome)?.let { Text(it, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary) }
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (outcome is UpdateOutcome.Done) {
                        AccentButton("Done", onClick = vm::closeOutcome, size = ButtonSize.Medium)
                    } else {
                        AccentButton("Open dashboard", onClick = ::openDashboard, size = ButtonSize.Medium)
                        GlazeButton("Close", onClick = vm::closeOutcome, size = ButtonSize.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelTitle(text: String) {
    Text(text, style = SoulColdType.body.copy(fontWeight = FontWeight.SemiBold), color = SoulColdColors.TextPrimary, modifier = Modifier.semantics { heading() })
}

// One step of the update: a check once done, a spinner while on it, and a
// faint dot before it.
@Composable
private fun StepRow(words: String, state: StepState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            when (state) {
                StepState.Done -> Icon(painterResource(SoulColdIcons.Check), contentDescription = "Done", tint = SoulColdColors.Accent, modifier = Modifier.size(18.dp))
                StepState.Now -> Spinner(size = 16.dp, color = SoulColdColors.TextPrimary)
                StepState.Waiting -> Box(Modifier.size(6.dp).background(SoulColdColors.TextMuted.copy(alpha = 0.5f), CircleShape))
            }
        }
        Text(
            words,
            style = SoulColdType.bodySmall,
            color = when (state) {
                StepState.Done -> SoulColdColors.TextSecondary
                StepState.Now -> SoulColdColors.TextPrimary
                StepState.Waiting -> SoulColdColors.TextMuted
            },
        )
    }
}

// A command to run on the server, in a fixed-width face, to select or copy.
@Composable
private fun Command(command: String, context: Context) {
    val feedback = LocalFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(glassFilm(0.25f), RoundedCornerShape(10.dp))
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionContainer(Modifier.weight(1f)) {
            Text(command, style = SoulColdType.caption.copy(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp), color = SoulColdColors.TextPrimary)
        }
        GlazeButton("Copy", onClick = {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("SoulCold", command))
            feedback.done("Copied")
        }, size = ButtonSize.Small)
    }
}

@Composable
private fun ConfirmPopup(visible: Boolean, tag: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    GlassPopup(visible = visible, anchor = null, onDismiss = onCancel, backdrop = LocalHaze.current, title = CONFIRM_TITLE) {
        PopupQuestion(CONFIRM_TITLE, confirmDetail(tag), "Update now", onConfirm = onConfirm, onCancel = onCancel)
    }
}

// Every release since the one the server runs, newest first, with its notes.
@Composable
private fun NotesPopup(visible: Boolean, releases: List<ServerRelease>, onDismiss: () -> Unit) {
    GlassPopup(
        visible = visible,
        anchor = null,
        onDismiss = onDismiss,
        backdrop = LocalHaze.current,
        title = "What's new on your server",
        maxWidth = 460.dp,
        heightShare = 0.82f,
    ) {
        val notes = remember(releases) { releaseNotes(releases) }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 28.dp),
        ) {
            Text("What's new on your server", style = SoulColdType.label, color = SoulColdColors.TextSecondary)
            notes.forEachIndexed { index, (release, blocks) ->
                Text(
                    releaseTitle(release),
                    style = SoulColdType.title,
                    color = SoulColdColors.TextPrimary,
                    modifier = Modifier.padding(top = if (index == 0) 2.dp else 30.dp, bottom = 14.dp).semantics { heading() },
                )
                if (blocks.isEmpty()) {
                    Text("No notes for this release.", style = SoulColdType.bodySmall, color = SoulColdColors.TextMuted)
                } else {
                    MarkdownText(blocks)
                }
            }
        }
    }
}
